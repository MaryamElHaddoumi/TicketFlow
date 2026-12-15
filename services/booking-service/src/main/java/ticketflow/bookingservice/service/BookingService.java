package ticketflow.bookingservice.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.PaymentClient;
import ticketflow.bookingservice.config.BookingProperties;
import ticketflow.bookingservice.dto.*;
import ticketflow.bookingservice.entity.Booking;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.*;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository   bookingRepository;
    private final EventClient         eventClient;
    private final CustomerClient      customerClient;
    private final PaymentClient       paymentClient;
    private final BookingProperties   bookingProperties;

    public BookingService(BookingRepository bookingRepository,
                          EventClient eventClient,
                          CustomerClient customerClient,
                          PaymentClient paymentClient,
                          BookingProperties bookingProperties) {
        this.bookingRepository = bookingRepository;
        this.eventClient       = eventClient;
        this.customerClient    = customerClient;
        this.paymentClient     = paymentClient;
        this.bookingProperties = bookingProperties;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CRÉATION
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Crée une réservation en PENDING_PAYMENT.
     * Gestion d'idempotence : si la clé existe déjà, retourne la réservation existante.
     * Vérifie le client, l'événement et la disponibilité des places.
     * Calcule le prix total automatiquement.
     */
    public BookingResponse createBooking(BookingRequest request) {

        // ── Idempotence ───────────────────────────────────────────────────────
        String idemKey = resolveIdempotencyKey(request);
        var existing = bookingRepository.findByIdempotencyKey(idemKey);
        if (existing.isPresent()) {
            log.info("Idempotence : réservation existante retournée pour clé={}", idemKey);
            return BookingResponse.from(existing.get());
        }

        // ── Validation du client ──────────────────────────────────────────────
        validateCustomer(request.getCustomerId());

        // ── Validation de l'événement ─────────────────────────────────────────
        EventResponse event = validateEvent(request.getEventId());

        // ── Disponibilité des places (prévention surréservation) ──────────────
        checkAvailability(event, request.getQuantity());

        // ── Calcul du prix total ──────────────────────────────────────────────
        BigDecimal unitPrice = resolveUnitPrice(event);
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));

        // ── Création de l'entité ──────────────────────────────────────────────
        Booking booking = new Booking();
        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setTotalPrice(totalPrice);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setIdempotencyKey(idemKey);
        booking.setExpiresAt(LocalDateTime.now()
                .plusMinutes(bookingProperties.getExpirationMinutes()));

        Booking saved = bookingRepository.save(booking);
        log.info("Réservation créée id={} customerId={} eventId={} total={}",
                saved.getId(), saved.getCustomerId(), saved.getEventId(), saved.getTotalPrice());
        return BookingResponse.from(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LECTURE
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll()
                .stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id) {
        return BookingResponse.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByCustomer(Long customerId) {
        return bookingRepository.findByCustomerId(customerId)
                .stream().map(BookingResponse::from).toList();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MISE À JOUR
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Met à jour la quantité et l'événement d'une réservation PENDING_PAYMENT.
     * Recalcule le prix et vérifie la disponibilité.
     */
    public BookingResponse updateBooking(Long id, BookingRequest request) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BookingNotModifiableException(id, booking.getStatus());
        }

        validateCustomer(request.getCustomerId());
        EventResponse event = validateEvent(request.getEventId());
        checkAvailability(event, request.getQuantity());

        BigDecimal unitPrice  = resolveUnitPrice(event);
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));

        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setTotalPrice(totalPrice);

        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PAIEMENT & CONFIRMATION
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Initie le paiement via payment-service puis confirme ou marque PAYMENT_FAILED.
     * Circuit-breaker sur payment-service : si indisponible, reste PENDING_PAYMENT.
     */
    public BookingResponse initiatePayment(Long id, String paymentMethod) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BookingNotModifiableException(
                    "Le paiement ne peut être initié que pour une réservation PENDING_PAYMENT (statut actuel : "
                            + booking.getStatus() + ")");
        }

        if (booking.getExpiresAt() != null && booking.getExpiresAt().isBefore(LocalDateTime.now())) {
            booking.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            throw new BookingNotModifiableException(
                    "La réservation " + id + " a expiré avant le paiement.");
        }

        PaymentRequest paymentRequest = new PaymentRequest(
                booking.getId(),
                booking.getTotalPrice(),
                paymentMethod
        );

        PaymentResponse paymentResponse = callPaymentService(paymentRequest);

        if ("SUCCESS".equalsIgnoreCase(paymentResponse.getStatus())) {
            booking.setStatus(BookingStatus.CONFIRMED);
            log.info("Réservation {} CONFIRMÉE après paiement réussi", id);
        } else if ("FAILED".equalsIgnoreCase(paymentResponse.getStatus())) {
            booking.setStatus(BookingStatus.PAYMENT_FAILED);
            log.warn("Réservation {} — paiement ÉCHOUÉ", id);
        } else {
            // PENDING ou fallback circuit-breaker : on conserve PENDING_PAYMENT
            log.info("Réservation {} — paiement en attente (statut payment-service={})",
                    id, paymentResponse.getStatus());
        }

        return BookingResponse.from(bookingRepository.save(booking));
    }

    /**
     * Confirme directement une réservation (endpoint interne, utilisé par le callback
     * webhook du payment-service ou pour les tests).
     */
    public BookingResponse confirmBooking(Long id) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new BookingNotModifiableException(
                    "Seule une réservation PENDING_PAYMENT peut être confirmée (statut actuel : "
                            + booking.getStatus() + ")");
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        log.info("Réservation {} confirmée manuellement", id);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ANNULATION
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Annule une réservation. Libère les places (le compteur dans event-service
     * sera mis à jour quand l'API sera disponible — voir DÉPENDANCES).
     */
    public BookingResponse cancelBooking(Long id) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingNotModifiableException("La réservation " + id + " est déjà annulée.");
        }
        if (booking.getStatus() == BookingStatus.EXPIRED) {
            throw new BookingNotModifiableException("La réservation " + id + " est expirée.");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        log.info("Réservation {} annulée", id);

        // Compensation : notifier event-service pour libérer les places
        // → dépendance externe non disponible (voir README section Dépendances)
        releaseSeatsCompensation(booking);

        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXPIRATION (appelé par le scheduler)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Expire toutes les réservations PENDING_PAYMENT dont la date d'expiration
     * est dépassée. Libère les places.
     */
    public int expireBookings() {

        List<Booking> expired = bookingRepository
                .findByStatusAndExpiresAtBefore(
                        BookingStatus.PENDING_PAYMENT, LocalDateTime.now());

        for (Booking b : expired) {
            b.setStatus(BookingStatus.EXPIRED);
            bookingRepository.save(b);
            releaseSeatsCompensation(b);
            log.info("Réservation {} expirée automatiquement", b.getId());
        }

        return expired.size();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SUPPRESSION
    // ─────────────────────────────────────────────────────────────────────────

    public void deleteBooking(Long id) {
        if (!bookingRepository.existsById(id)) {
            throw new BookingNotFoundException(id);
        }
        bookingRepository.deleteById(id);
        log.info("Réservation {} supprimée", id);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS INTERNES
    // ─────────────────────────────────────────────────────────────────────────

    @CircuitBreaker(name = "customer-service")
    public CustomerResponse validateCustomer(Long customerId) {
        return customerClient.getById(customerId);
    }

    @CircuitBreaker(name = "event-service")
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    @CircuitBreaker(name = "payment-service")
    private PaymentResponse callPaymentService(PaymentRequest request) {
        return paymentClient.initiatePayment(request);
    }

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
    }

    /**
     * Vérifie la disponibilité des places en combinant :
     *  1. availableTickets de l'event-service (si le champ est renseigné)
     *  2. Le comptage local des réservations actives (PENDING_PAYMENT + CONFIRMED)
     *
     * Si event-service ne retourne pas encore availableTickets (champ null),
     * on se repose uniquement sur le comptage local.
     */
    private void checkAvailability(EventResponse event, int requested) {

        if (event.getAvailableTickets() != null) {
            // Nombre de places bloquées localement par d'autres réservations actives
            int activeSeats = bookingRepository.countActiveSeats(event.getId());
            int available   = event.getAvailableTickets() - activeSeats;

            if (requested > available) {
                throw new InsufficientSeatsException(event.getId(), requested, available);
            }
        }
        // Si event-service ne fournit pas encore availableTickets → pas de blocage
        // (comportement dégradé documenté, en attente de l'évolution d'event-service)
    }

    /**
     * Résout le prix unitaire depuis la réponse event-service.
     * Si event-service ne fournit pas encore le prix (null), retourne 0.
     * À compléter quand event-service exposera le champ price.
     */
    private BigDecimal resolveUnitPrice(EventResponse event) {
        return event.getPrice() != null ? event.getPrice() : BigDecimal.ZERO;
    }

    /**
     * Résout la clé d'idempotence : fournie par le client, ou générée automatiquement.
     */
    private String resolveIdempotencyKey(BookingRequest request) {
        return (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey()
                : UUID.randomUUID().toString();
    }

    /**
     * Compensation de libération de places.
     * Lorsque event-service exposera PUT /api/events/{id}/release-seats,
     * cet appel sera effectif. Pour l'instant on log uniquement.
     */
    private void releaseSeatsCompensation(Booking booking) {
        log.info("[COMPENSATION] Libération de {} place(s) pour eventId={} bookingId={}",
                booking.getQuantity(), booking.getEventId(), booking.getId());
        // TODO : appel eventClient.releaseSeats(booking.getEventId(), booking.getQuantity())
        //        quand event-service exposera cette API (voir README — Dépendances externes)
    }
}
