package service;

import com.ticketflow.payment_service.audit.AuditLogger;
import com.ticketflow.payment_service.config.PaymentProperties;
import com.ticketflow.payment_service.dto.*;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.entity.PaymentAttempt;
import com.ticketflow.payment_service.enums.PaymentStatus;
import com.ticketflow.payment_service.enums.SimulationResult;
import com.ticketflow.payment_service.exception.*;
import com.ticketflow.payment_service.kafka.PaymentEvent;
import com.ticketflow.payment_service.provider.PaymentProvider;
import com.ticketflow.payment_service.provider.PaymentProviderRegistry;
import com.ticketflow.payment_service.provider.SimulatedPaymentProvider;
import com.ticketflow.payment_service.repository.PaymentAttemptRepository;
import com.ticketflow.payment_service.repository.PaymentRepository;
import com.ticketflow.payment_service.security.WebhookSignatureVerifier;
import com.ticketflow.payment_service.service.BookingValidationService;
import com.ticketflow.payment_service.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentAttemptRepository paymentAttemptRepository;

    @Mock
    private BookingValidationService bookingValidationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentProperties properties;
    private WebhookSignatureVerifier signatureVerifier;
    private PaymentService paymentService;
    private PaymentRequest request;

    @BeforeEach
    void setUp() {
        properties = new PaymentProperties();
        properties.getSimulation().setEnabled(true);
        signatureVerifier = new WebhookSignatureVerifier("test-secret", 300);
        PaymentProvider simulated = new SimulatedPaymentProvider(signatureVerifier);
        PaymentProviderRegistry registry = new PaymentProviderRegistry(List.of(simulated));

        paymentService = new PaymentService(
                paymentRepository,
                paymentAttemptRepository,
                bookingValidationService,
                registry,
                properties,
                new AuditLogger(),
                eventPublisher
        );

        request = PaymentRequest.builder()
                .bookingId(1L)
                .userId(42L)
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .idempotencyKey("payment-test-1")
                .simulationResult(SimulationResult.SUCCESS)
                .build();
    }

    private void mockSave() {
        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment payment = invocation.getArgument(0);
                    if (payment.getId() == null) {
                        payment.setId(1L);
                    }
                    payment.prePersist();
                    return payment;
                });
    }

    @Test
    void shouldProcessSuccessfulPaymentAndPublishEnrichedEvent() {
        mockSave();

        PaymentResponse response = paymentService.processPayment(request, "user1");

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals(1L, response.getBookingId());
        assertEquals(42L, response.getUserId());
        assertEquals(new BigDecimal("250.00"), response.getAmount());
        assertEquals("SIMULATED", response.getProvider());
        assertNotNull(response.getTransactionReference());
        assertNotNull(response.getExternalReference());

        verify(bookingValidationService).validateBooking(request);
        verify(paymentAttemptRepository).save(any(PaymentAttempt.class));

        ArgumentCaptor<PaymentEvent> eventCaptor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        PaymentEvent event = eventCaptor.getValue();
        assertEquals("PAYMENT_SUCCEEDED", event.getEventType());
        assertEquals("1.0", event.getSchemaVersion());
        assertEquals(42L, event.getUserId());
        assertEquals("1", event.getAggregateId());
        assertNotNull(event.getCorrelationId());
    }

    @Test
    void shouldProcessFailedPayment() {
        request.setSimulationResult(SimulationResult.FAILED);
        mockSave();

        PaymentResponse response = paymentService.processPayment(request);

        assertEquals(PaymentStatus.FAILED, response.getStatus());
        assertNotNull(response.getFailureReason());
        verify(eventPublisher).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldProcessPendingPayment() {
        request.setSimulationResult(SimulationResult.PENDING);
        mockSave();

        PaymentResponse response = paymentService.processPayment(request);

        assertEquals(PaymentStatus.PENDING, response.getStatus());
        verify(eventPublisher).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldProcessCancelledPayment() {
        request.setSimulationResult(SimulationResult.CANCELLED);
        mockSave();

        PaymentResponse response = paymentService.processPayment(request);

        assertEquals(PaymentStatus.CANCELLED, response.getStatus());
        verify(eventPublisher).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldRejectUnavailablePayment() {
        request.setSimulationResult(SimulationResult.UNAVAILABLE);

        assertThrows(PaymentUnavailableException.class,
                () -> paymentService.processPayment(request));

        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldRejectNegativeAndZeroAmounts() {
        request.setAmount(new BigDecimal("-100.00"));
        assertThrows(InvalidPaymentException.class, () -> paymentService.processPayment(request));

        request.setAmount(BigDecimal.ZERO);
        assertThrows(InvalidPaymentException.class, () -> paymentService.processPayment(request));

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void shouldReturnExistingPaymentForMatchingIdempotencyKey() {
        Payment existingPayment = Payment.builder()
                .id(1L)
                .bookingId(1L)
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .idempotencyKey("payment-test-1")
                .status(PaymentStatus.SUCCESS)
                .transactionReference("TX-123")
                .build();

        when(paymentRepository.findByIdempotencyKey("payment-test-1"))
                .thenReturn(Optional.of(existingPayment));

        PaymentResponse response = paymentService.processPayment(request);

        assertEquals(1L, response.getId());
        assertEquals("TX-123", response.getTransactionReference());
        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldRejectIdempotencyKeyWithDifferentAmount() {
        Payment existingPayment = Payment.builder()
                .id(1L)
                .bookingId(1L)
                .amount(new BigDecimal("999.00"))
                .currency("MAD")
                .idempotencyKey("payment-test-1")
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentRepository.findByIdempotencyKey("payment-test-1"))
                .thenReturn(Optional.of(existingPayment));

        assertThrows(DuplicatePaymentException.class,
                () -> paymentService.processPayment(request));
    }

    @Test
    void shouldRejectDuplicateSuccessfulPayment() {
        when(paymentRepository.existsByBookingIdAndStatus(1L, PaymentStatus.SUCCESS))
                .thenReturn(true);

        assertThrows(DuplicatePaymentException.class,
                () -> paymentService.processPayment(request));
    }

    @Test
    void shouldSimulatePendingPaymentWhenEnabled() {
        Payment pending = Payment.builder()
                .id(5L)
                .bookingId(2L)
                .userId(42L)
                .amount(new BigDecimal("100.00"))
                .currency("MAD")
                .provider("SIMULATED")
                .status(PaymentStatus.PENDING)
                .build();

        when(paymentRepository.findById(5L)).thenReturn(Optional.of(pending));
        when(paymentRepository.saveAndFlush(pending)).thenReturn(pending);

        PaymentResponse response = paymentService.simulatePayment(
                5L,
                SimulatePaymentRequest.builder().result(SimulationResult.SUCCESS).build(),
                "user1");

        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        verify(paymentAttemptRepository).save(any(PaymentAttempt.class));
        verify(eventPublisher).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldRejectSimulationWhenDisabledInProduction() {
        properties.getSimulation().setEnabled(false);

        assertThrows(SimulationDisabledException.class, () ->
                paymentService.simulatePayment(
                        5L,
                        SimulatePaymentRequest.builder().result(SimulationResult.SUCCESS).build(),
                        "user1"));

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void shouldCancelPendingPayment() {
        Payment pending = Payment.builder()
                .id(7L)
                .bookingId(3L)
                .provider("SIMULATED")
                .status(PaymentStatus.PENDING)
                .build();

        when(paymentRepository.findById(7L)).thenReturn(Optional.of(pending));
        when(paymentRepository.saveAndFlush(pending)).thenReturn(pending);

        PaymentResponse response = paymentService.cancelPayment(7L, "Customer changed mind", "user1");

        assertEquals(PaymentStatus.CANCELLED, response.getStatus());
        assertEquals("Customer changed mind", response.getFailureReason());
        verify(eventPublisher).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldProcessValidSignedWebhookCallbackAndIgnoreDuplicate() {
        Payment pending = Payment.builder()
                .id(9L)
                .bookingId(4L)
                .userId(42L)
                .provider("SIMULATED")
                .transactionReference("TX-WH-1")
                .status(PaymentStatus.PENDING)
                .build();

        String raw = "{\"eventId\":\"evt-1\",\"transactionReference\":\"TX-WH-1\",\"status\":\"SUCCESS\"}";
        String ts = String.valueOf(Instant.now().getEpochSecond());
        String sig = "sha256=" + signatureVerifier.computeSignature(ts, raw);

        PaymentWebhookRequest payload = PaymentWebhookRequest.builder()
                .eventId("evt-1")
                .transactionReference("TX-WH-1")
                .externalReference("EXT-99")
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentAttemptRepository.existsByProviderEventId("evt-1")).thenReturn(false);
        when(paymentRepository.findByTransactionReference("TX-WH-1")).thenReturn(Optional.of(pending));
        when(paymentRepository.saveAndFlush(pending)).thenReturn(pending);

        PaymentResponse response = paymentService.handleWebhook("SIMULATED", raw, ts, sig, payload);
        assertEquals(PaymentStatus.SUCCESS, response.getStatus());
        assertEquals("EXT-99", response.getExternalReference());
        verify(eventPublisher, times(1)).publishEvent(any(PaymentEvent.class));

        // Second delivery with same eventId must be idempotent
        when(paymentAttemptRepository.existsByProviderEventId("evt-1")).thenReturn(true);
        PaymentResponse dupResponse = paymentService.handleWebhook("SIMULATED", raw, ts, sig, payload);
        assertEquals(PaymentStatus.SUCCESS, dupResponse.getStatus());
        verify(eventPublisher, times(1)).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldRejectWebhookWithInvalidSignature() {
        PaymentWebhookRequest payload = PaymentWebhookRequest.builder()
                .eventId("evt-bad")
                .transactionReference("TX-1")
                .status(PaymentStatus.SUCCESS)
                .build();

        assertThrows(InvalidWebhookSignatureException.class, () ->
                paymentService.handleWebhook("SIMULATED", "{}", "123", "invalid", payload));

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void shouldRefundSuccessfulPaymentAndReturnIdempotently() {
        Payment payment = Payment.builder()
                .id(1L)
                .bookingId(1L)
                .provider("SIMULATED")
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .transactionReference("TX-123")
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentRepository.saveAndFlush(payment)).thenReturn(payment);

        PaymentResponse response = paymentService.refundPayment(1L, "Event cancelled", "admin1");
        assertEquals(PaymentStatus.REFUNDED, response.getStatus());
        assertEquals("Event cancelled", response.getRefundReason());
        assertNotNull(response.getRefundReference());
        verify(eventPublisher, times(1)).publishEvent(any(PaymentEvent.class));

        // Idempotent repeat
        PaymentResponse second = paymentService.refundPayment(1L, "Event cancelled", "admin1");
        assertEquals(PaymentStatus.REFUNDED, second.getStatus());
        verify(eventPublisher, times(1)).publishEvent(any(PaymentEvent.class));
    }

    @Test
    void shouldRejectRefundOfFailedPayment() {
        Payment payment = Payment.builder()
                .id(1L)
                .status(PaymentStatus.FAILED)
                .build();

        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        assertThrows(InvalidPaymentException.class, () -> paymentService.refundPayment(1L));
        verify(paymentRepository, never()).saveAndFlush(any(Payment.class));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldThrowExceptionWhenPaymentNotFound() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.getPaymentById(99L));
    }
}
