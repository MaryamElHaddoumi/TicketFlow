package ticketflow.bookingservice;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import ticketflow.bookingservice.client.CustomerClient;
import ticketflow.bookingservice.client.EventClient;
import ticketflow.bookingservice.client.PaymentClient;
import ticketflow.bookingservice.repository.BookingRepository;
import ticketflow.bookingservice.service.BookingService;

import ticketflow.bookingservice.dto.*;
import ticketflow.bookingservice.entity.BookingStatus;
import ticketflow.bookingservice.exception.InsufficientSeatsException;
import java.math.BigDecimal;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Vérifie que le contexte Spring démarre correctement avec H2 et les mocks Feign.
 */
@SpringBootTest
@ActiveProfiles("test")
class BookingServiceApplicationTests {

    @MockitoBean EventClient    eventClient;
    @MockitoBean CustomerClient customerClient;
    @MockitoBean PaymentClient  paymentClient;

    @Autowired ApplicationContext context;
    @Autowired BookingService     bookingService;
    @Autowired BookingRepository  bookingRepository;

    @Test
    @DisplayName("Contexte Spring démarre correctement")
    void contextLoads() {
        assertThat(context).isNotNull();
    }

    @Test
    @DisplayName("BookingService est présent dans le contexte")
    void bookingServiceBeanPresent() {
        assertThat(bookingService).isNotNull();
    }

    @Test
    @DisplayName("BookingRepository est présent dans le contexte")
    void bookingRepositoryBeanPresent() {
        assertThat(bookingRepository).isNotNull();
        // Vérifie que la table a été créée (Hibernate create-drop en profil test)
        assertThat(bookingRepository.count()).isGreaterThanOrEqualTo(0);
    }

    @Test
    @DisplayName("Security et Kafka sont désactivés (exclus via autoconfigure)")
    void security_and_kafka_disabled() {
        // Si Security était activée, Spring Boot aurait créé un bean SecurityFilterChain
        // Avec nos exclusions, ce bean n'est pas présent
        assertThat(context.containsBean("securityFilterChain")).isFalse();
        // KafkaAdmin ne serait présent que si kafka auto-config était activée
        assertThat(context.containsBean("kafkaAdmin")).isFalse();
    }

    @Test
    @org.springframework.test.context.jdbc.Sql(statements = "CREATE TABLE IF NOT EXISTS booking_event_lock(event_id BIGINT PRIMARY KEY)")
    void bookingJourney() {
        EventResponse event = new EventResponse(42L);
        event.setPrice(new BigDecimal("50.00"));
        event.setAvailableTickets(2);
        when(eventClient.getById(42L)).thenReturn(event);
        BookingRequest request = new BookingRequest();
        request.setCustomerId(9L);
        request.setEventId(42L);
        request.setQuantity(2);
        request.setIdempotencyKey("journey");
        var created = bookingService.createBooking(request);
        Long id = created.getId();
        assertThat(bookingService.createBooking(request).getId()).isEqualTo(id);
        assertThat(bookingService.updateBooking(id, request).getQuantity()).isEqualTo(2);
        request.setIdempotencyKey("second");
        org.junit.jupiter.api.Assertions.assertThrows(InsufficientSeatsException.class,
                () -> bookingService.createBooking(request));
        bookingService.cancelBooking(id);
        var next = bookingService.createBooking(request);
        PaymentResponse paid = new PaymentResponse();
        paid.setBookingId(next.getId());
        paid.setAmount(next.getTotalPrice());
        paid.setStatus("SUCCESS");
        when(paymentClient.initiatePayment(any(), any())).thenReturn(paid);
        bookingService.initiatePayment(next.getId(), "CARD");
        assertThat(bookingService.getBookingById(next.getId()).getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }
}
