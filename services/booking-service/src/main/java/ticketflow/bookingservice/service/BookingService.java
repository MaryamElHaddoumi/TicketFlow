package ticketflow.bookingservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import ticketflow.bookingservice.event.BookingEventType;
import ticketflow.bookingservice.exception.*;
import ticketflow.bookingservice.outbox.OutboxEvent;
import ticketflow.bookingservice.outbox.OutboxRepository;
import ticketflow.bookingservice.repository.BookingRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository  bookingRepository;
    private final OutboxRepository   outboxRepository;
    private final EventClient        eventClient;
    private final CustomerClient     customerClient;
    private final PaymentClient      paymentClient;
    private final BookingProperties  bookingProperties;
    private final ObjectMapper       objectMapper;

    public BookingService(BookingRepository bookingRepository,
                          OutboxRepository outboxRepository,
                          EventClient eventClient,
                          CustomerClient customerClient,
                          PaymentClient paymentClient,
                          BookingProperties bookingProperties,
                          ObjectMapper objectMapper) {
        this.bookingRepository = bookingRepository;
        this.outboxRepository  = outboxRepository;
        this.eventClient       = eventClient;
        this.customerClient    = customerClient;
        this.paymentClient     = paymentClient;
        this.bookingProperties = bookingProperties;
        this.objectMapper      = objectMapper;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CRÉATION
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Crée une réservation PENDING_PAYMENT.
     *
     * Règles :
     * - Idempotence : si la clé existe, retourne la réservation existante
     * - Vérifie le client via customer-service
     * - Vérifie l'événement via event-service ; si requireEventData=true,
     *   bloque si price ou availableTickets est absent
     * - Vérifie la disponibilité des places (prévention surréservation)
     * - Calcule le prix total automatiquement
     * - Enregistre un OutboxEvent BookingCreated dans la même transaction
     */
    public BookingResponse createBooking(BookingRequest request) {

        // ── Idempotence ───────────────────────────────────────────────────────
        authorizeCustomer(request.getCustomerId());
        if (!bookingProperties.isEventHolds()) bookingRepository.lockEvent(request.getEventId());
        String idemKey = resolveIdempotencyKey(request);
        var existing = bookingRepository.findByIdempotencyKey(idemKey);
        if (existing.isPresent()) {
            Booking prior = existing.get();
            if (!prior.getCustomerId().equals(request.getCustomerId())
                    || !prior.getEventId().equals(request.getEventId())
                    || !prior.getQuantity().equals(request.getQuantity())) {
                throw new InvalidStatusTransitionException("Idempotency key already used for another request");
            }
            log.info("Idempotence : réservation existante retournée pour clé={}", idemKey);
            return BookingResponse.from(existing.get());
        }

        // ── Validation du client ──────────────────────────────────────────────
        validateCustomer(request.getCustomerId());

        // ── Validation de l'événement ─────────────────────────────────────────
        EventResponse event = validateEvent(request.getEventId());

        // ── Vérification prix et disponibilité ────────────────────────────────
        if (bookingProperties.isRequireEventData()) {
            if (event.getPrice() == null) {
                throw new EventDataUnavailableException(event.getId(), "price");
            }
            if (event.getAvailableTickets() == null) {
                throw new EventDataUnavailableException(event.getId(), "availableTickets");
            }
        }

        // ── Prévention surréservation ─────────────────────────────────────────
        checkAvailability(event, request.getQuantity());

        // ── Calcul du prix total ──────────────────────────────────────────────
        BigDecimal unitPrice  = resolveUnitPrice(event);
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(request.getQuantity()));

        // ── Persistance ───────────────────────────────────────────────────────
        Booking booking = new Booking();
        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setTotalPrice(totalPrice);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setIdempotencyKey(idemKey);
        booking.setExpiresAt(LocalDateTime.now()
                .plusMinutes(bookingProperties.getExpirationMinutes()));

        if (bookingProperties.isEventHolds()) {
            String holdId = UUID.nameUUIDFromBytes(("booking:" + idemKey)
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
            var hold = eventClient.hold(booking.getEventId(),
                    new EventClient.HoldRequest(holdId, booking.getQuantity()));
            if (!"HELD".equals(hold.status()) || !holdId.equals(hold.reservationId())) {
                throw new InvalidStatusTransitionException("Event hold unavailable");
            }
            booking.setEventHoldId(holdId);
            var deadline = LocalDateTime.ofInstant(hold.expiresAt(), java.time.ZoneId.systemDefault());
            if (deadline.isBefore(booking.getExpiresAt())) booking.setExpiresAt(deadline);
        }
        Booking saved = bookingRepository.save(booking);

        // ── Outbox ────────────────────────────────────────────────────────────
        publishOutbox(saved, BookingEventType.BOOKING_CREATED);

        log.info("Réservation créée id={} customerId={} eventId={} total={}",
                saved.getId(), saved.getCustomerId(), saved.getEventId(), saved.getTotalPrice());
        return BookingResponse.from(saved);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LECTURE
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        return bookingRepository.findAll().stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id) {
        Booking booking = findOrThrow(id);
        authorizeCustomer(booking.getCustomerId());
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByCustomer(Long customerId) {
        authorizeCustomer(customerId);
        return bookingRepository.findByCustomerId(customerId)
                .stream().map(BookingResponse::from).toList();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MISE À JOUR
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(noRollbackFor = InvalidStatusTransitionException.class,
            isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public BookingResponse updateBooking(Long id, BookingRequest request) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        authorizeCustomer(booking.getCustomerId());
        expireIfDue(booking);

        assertTransition(booking, BookingStatus.PENDING_PAYMENT);
        if (booking.getEventHoldId() != null) {
            throw new BookingNotModifiableException(id, booking.getStatus());
        }
        authorizeCustomer(request.getCustomerId());
        if (!bookingProperties.isEventHolds()) bookingRepository.lockEvent(request.getEventId());

        validateCustomer(request.getCustomerId());
        EventResponse event = validateEvent(request.getEventId());

        if (bookingProperties.isRequireEventData()) {
            if (event.getPrice() == null)
                throw new EventDataUnavailableException(event.getId(), "price");
            if (event.getAvailableTickets() == null)
                throw new EventDataUnavailableException(event.getId(), "availableTickets");
        }

        int held = event.getId().equals(booking.getEventId()) ? booking.getQuantity() : 0;
        checkAvailability(event, request.getQuantity() - held);

        BigDecimal totalPrice = resolveUnitPrice(event)
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        booking.setCustomerId(request.getCustomerId());
        booking.setEventId(request.getEventId());
        booking.setQuantity(request.getQuantity());
        booking.setTotalPrice(totalPrice);

        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PAIEMENT
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Initie un paiement via payment-service.
     *
     * - SUCCESS  → CONFIRMED + OutboxEvent BookingConfirmed
     * - FAILED   → PAYMENT_FAILED + OutboxEvent PaymentFailed + libération places
     * - PENDING  → reste PENDING_PAYMENT (payment-service indisponible / circuit ouvert)
     */
    @Transactional(noRollbackFor = InvalidStatusTransitionException.class,
            isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public BookingResponse initiatePayment(Long id, String paymentMethod) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        authorizeCustomer(booking.getCustomerId());
        expireIfDue(booking);

        // Vérification transition : seul PENDING_PAYMENT peut payer
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidStatusTransitionException(
                    "Paiement impossible : statut actuel " + booking.getStatus()
                    + ". Seul PENDING_PAYMENT peut déclencher un paiement.");
        }

        // Vérification expiration avant d'appeler payment-service
        PaymentRequest paymentRequest = new PaymentRequest(
                booking.getId(), booking.getCustomerId(), paymentMethod, booking.getTotalPrice(), bookingProperties.getCurrency(),
                "booking-" + booking.getId(), bookingProperties.getSimulationResult());

        PaymentResponse paymentResponse = callPaymentService(paymentRequest);

        if (paymentResponse == null || !id.equals(paymentResponse.getBookingId())
                || paymentResponse.getAmount() == null
                || booking.getTotalPrice().compareTo(paymentResponse.getAmount()) != 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY, "Invalid payment response");
        }
        if ("SUCCESS".equalsIgnoreCase(paymentResponse.getStatus())) {
            transitionTo(booking, BookingStatus.CONFIRMED);
            publishOutbox(booking, BookingEventType.BOOKING_CONFIRMED);
            log.info("Réservation {} CONFIRMÉE après paiement réussi", id);
        } else if ("FAILED".equalsIgnoreCase(paymentResponse.getStatus())) {
            transitionTo(booking, BookingStatus.PAYMENT_FAILED);
            publishOutbox(booking, BookingEventType.PAYMENT_FAILED);
            publishOutbox(booking, BookingEventType.SEATS_RELEASE_REQUESTED);
            log.warn("Réservation {} — paiement ÉCHOUÉ", id);
        } else {
            // PENDING ou fallback circuit-breaker
            log.info("Réservation {} — paiement en attente (statut={})",
                    id, paymentResponse.getStatus());
        }

        return BookingResponse.from(bookingRepository.save(booking));
    }

    /**
     * Confirme directement une réservation (callback webhook payment-service).
     * Exige que le statut soit PENDING_PAYMENT.
     */
    @Transactional(noRollbackFor = InvalidStatusTransitionException.class,
            isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public BookingResponse confirmBooking(Long id) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        authorizeCustomer(booking.getCustomerId());
        expireIfDue(booking);

        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new InvalidStatusTransitionException(id,
                    booking.getStatus(), BookingStatus.CONFIRMED);
        }

        transitionTo(booking, BookingStatus.CONFIRMED);
        publishOutbox(booking, BookingEventType.BOOKING_CONFIRMED);
        log.info("Réservation {} confirmée (callback)", id);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // ANNULATION
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(noRollbackFor = InvalidStatusTransitionException.class,
            isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public BookingResponse cancelBooking(Long id) {

        Booking booking = bookingRepository.findByIdWithLock(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
        authorizeCustomer(booking.getCustomerId());
        expireIfDue(booking);

        if (!booking.getStatus().canTransitionTo(BookingStatus.CANCELLED)) {
            throw new InvalidStatusTransitionException(id,
                    booking.getStatus(), BookingStatus.CANCELLED);
        }

        transitionTo(booking, BookingStatus.CANCELLED);
        publishOutbox(booking, BookingEventType.BOOKING_CANCELLED);
        publishOutbox(booking, BookingEventType.SEATS_RELEASE_REQUESTED);

        log.info("Réservation {} annulée", id);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXPIRATION (scheduler)
    // ─────────────────────────────────────────────────────────────────────────

    public int expireBookings() {

        List<Booking> expired = bookingRepository
                .findByStatusAndExpiresAtBefore(
                        BookingStatus.PENDING_PAYMENT, LocalDateTime.now());

        for (Booking b : expired) {
            transitionTo(b, BookingStatus.EXPIRED);
            bookingRepository.save(b);
            publishOutbox(b, BookingEventType.BOOKING_EXPIRED);
            publishOutbox(b, BookingEventType.SEATS_RELEASE_REQUESTED);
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
    // HELPERS — appels externes
    // ─────────────────────────────────────────────────────────────────────────

    @CircuitBreaker(name = "customer-service")
    public CustomerResponse validateCustomer(Long customerId) {
        // Capture the caller before Feign hands off to the circuit breaker thread.
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt) {
            return customerClient.getAuthenticated(customerId, "Bearer " + jwt.getToken().getTokenValue());
        }
        return customerClient.getById(customerId);
    }

    @CircuitBreaker(name = "event-service")
    public EventResponse validateEvent(Long eventId) {
        return eventClient.getById(eventId);
    }

    @CircuitBreaker(name = "payment-service")
    private PaymentResponse callPaymentService(PaymentRequest request) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        String authorization = auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt
                ? "Bearer " + jwt.getToken().getTokenValue() : null;
        return paymentClient.initiatePayment(request, authorization);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS — règles métier internes
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Applique une transition de statut en vérifiant la machine à états.
     * Lève {@link InvalidStatusTransitionException} si la transition est interdite.
     */
    private void transitionTo(Booking booking, BookingStatus target) {
        if (!booking.getStatus().canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(
                    booking.getId(), booking.getStatus(), target);
        }
        if (booking.getEventHoldId() != null) {
            if (target == BookingStatus.CONFIRMED) {
                var result = eventClient.confirm(booking.getEventId(), booking.getEventHoldId());
                if (!"CONFIRMED".equals(result.status())) {
                    throw new InvalidStatusTransitionException("Event confirmation unavailable");
                }
            } else if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) {
                eventClient.release(booking.getEventId(), booking.getEventHoldId());
            }
        }
        booking.setStatus(target);
    }

    /**
     * Vérifie que le booking est dans le statut attendu (helper rapide).
     */
    private void assertTransition(Booking booking, BookingStatus required) {
        if (booking.getStatus() != required) {
            throw new BookingNotModifiableException(booking.getId(), booking.getStatus());
        }
    }

    private void checkAvailability(EventResponse event, int requested) {
        if (event.getAvailableTickets() != null) {
            int activeSeats = bookingProperties.isEventHolds() ? 0 : bookingRepository.countActiveSeats(event.getId());
            int available   = event.getAvailableTickets() - activeSeats;
            if (requested > available) {
                throw new InsufficientSeatsException(event.getId(), requested, available);
            }
        }
    }

    private BigDecimal resolveUnitPrice(EventResponse event) {
        return event.getPrice() != null ? event.getPrice() : BigDecimal.ZERO;
    }

    private String resolveIdempotencyKey(BookingRequest request) {
        return (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey()
                : UUID.randomUUID().toString();
    }

    private void authorizeCustomer(Long customerId) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken jwt
                && auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                && !customerId.toString().equals(jwt.getToken().getClaimAsString("customerId"))) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
    }

    private void expireIfDue(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) return;
        if (booking.getExpiresAt() != null && !booking.getExpiresAt().isAfter(LocalDateTime.now())) {
            transitionTo(booking, BookingStatus.EXPIRED);
            bookingRepository.save(booking);
            publishOutbox(booking, BookingEventType.BOOKING_EXPIRED);
            publishOutbox(booking, BookingEventType.SEATS_RELEASE_REQUESTED);
            throw new InvalidStatusTransitionException(
                    "La réservation " + booking.getId() + " a expiré. Paiement annulé.");
        }

    }

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new BookingNotFoundException(id));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS — Outbox & Compensation
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Enregistre un OutboxEvent dans la même transaction que la réservation.
     * Garantit l'atomicité entre l'état BDD et le message à publier.
     */
    private void publishOutbox(Booking booking, String eventType) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "bookingId",  booking.getId(),
                    "customerId", booking.getCustomerId(),
                    "eventId",    booking.getEventId(),
                    "quantity",   booking.getQuantity(),
                    "totalPrice", booking.getTotalPrice(),
                    "status",     booking.getStatus().name(),
                    "eventType",  eventType,
                    "timestamp",  LocalDateTime.now().toString()
            ));
            outboxRepository.save(OutboxEvent.of(booking.getId(), eventType, payload));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Outbox serialization failed", e);
        }
    }

}
