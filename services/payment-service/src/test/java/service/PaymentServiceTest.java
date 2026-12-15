
package service;

import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.dto.PaymentResponse;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.enums.PaymentStatus;
import com.ticketflow.payment_service.enums.SimulationResult;
import com.ticketflow.payment_service.exception.*;
import com.ticketflow.payment_service.repository.PaymentRepository;
import com.ticketflow.payment_service.service.PaymentService;
import com.ticketflow.payment_service.service.BookingValidationService;
import com.ticketflow.payment_service.kafka.PaymentEvent;

import org.springframework.context.ApplicationEventPublisher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BookingValidationService bookingValidationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    private PaymentRequest request;

    @BeforeEach
    void setUp() {

        request = PaymentRequest.builder()
                .bookingId(1L)
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .idempotencyKey("payment-test-1")
                .simulationResult(SimulationResult.SUCCESS)
                .build();
    }

    // Simuler l'enregistrement en base
    private void mockSave() {

        when(paymentRepository.saveAndFlush(any(Payment.class)))
                .thenAnswer(invocation -> {

                    Payment payment = invocation.getArgument(0);

                    payment.setId(1L);
                    payment.prePersist();

                    return payment;
                });
    }

    // 1. Paiement réussi
    @Test
    void shouldProcessSuccessfulPayment() {

        mockSave();

        PaymentResponse response =
                paymentService.processPayment(request);

        assertEquals(PaymentStatus.SUCCESS,
                response.getStatus());

        assertEquals(1L, response.getBookingId());

        assertEquals(new BigDecimal("250.00"),
                response.getAmount());

        assertNotNull(response.getTransactionReference());

        verify(bookingValidationService, times(1))
                .validateBooking(request);

        verify(paymentRepository, times(1))
                .saveAndFlush(any(Payment.class));

        verify(eventPublisher, times(1))
                .publishEvent(any(PaymentEvent.class));
    }

    // 2. Paiement refusé
    @Test
    void shouldProcessFailedPayment() {

        request.setSimulationResult(SimulationResult.FAILED);

        mockSave();

        PaymentResponse response =
                paymentService.processPayment(request);

        assertEquals(PaymentStatus.FAILED,
                response.getStatus());

        verify(paymentRepository, times(1))
                .saveAndFlush(any(Payment.class));

        verify(eventPublisher, times(1))
                .publishEvent(any(PaymentEvent.class));
    }

    // 3. Paiement en attente
    @Test
    void shouldProcessPendingPayment() {

        request.setSimulationResult(SimulationResult.PENDING);

        mockSave();

        PaymentResponse response =
                paymentService.processPayment(request);

        assertEquals(PaymentStatus.PENDING,
                response.getStatus());

        verify(paymentRepository, times(1))
                .saveAndFlush(any(Payment.class));

        verify(eventPublisher, times(1))
                .publishEvent(any(PaymentEvent.class));
    }

    // 4. Système indisponible
    @Test
    void shouldRejectUnavailablePayment() {

        request.setSimulationResult(
                SimulationResult.UNAVAILABLE);

        assertThrows(
                PaymentUnavailableException.class,
                () -> paymentService.processPayment(request)
        );

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verifyNoInteractions(eventPublisher);
    }

    // 5. Montant négatif
    @Test
    void shouldRejectNegativeAmount() {

        request.setAmount(new BigDecimal("-100.00"));

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.processPayment(request)
        );

        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(eventPublisher);
    }

    // 6. Montant égal à zéro
    @Test
    void shouldRejectZeroAmount() {

        request.setAmount(BigDecimal.ZERO);

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.processPayment(request)
        );

        verifyNoInteractions(paymentRepository);
        verifyNoInteractions(eventPublisher);
    }

    // 7. Idempotence
    @Test
    void shouldReturnExistingPayment() {

        Payment existingPayment = Payment.builder()
                .id(1L)
                .bookingId(1L)
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .idempotencyKey("payment-test-1")
                .status(PaymentStatus.SUCCESS)
                .transactionReference("TX-123")
                .build();

        when(paymentRepository.findByIdempotencyKey(
                "payment-test-1"))
                .thenReturn(Optional.of(existingPayment));

        PaymentResponse response =
                paymentService.processPayment(request);

        assertEquals(1L, response.getId());

        assertEquals("TX-123",
                response.getTransactionReference());

        assertEquals(PaymentStatus.SUCCESS,
                response.getStatus());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verifyNoInteractions(bookingValidationService);
        verifyNoInteractions(eventPublisher);
    }

    // 8. Double paiement
    @Test
    void shouldRejectDuplicatePayment() {

        when(paymentRepository.existsByBookingIdAndStatus(
                1L, PaymentStatus.SUCCESS))
                .thenReturn(true);

        assertThrows(
                DuplicatePaymentException.class,
                () -> paymentService.processPayment(request)
        );

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verifyNoInteractions(eventPublisher);
    }

    // 9. Remboursement réussi
    @Test
    void shouldRefundSuccessfulPayment() {

        Payment payment = Payment.builder()
                .id(1L)
                .bookingId(1L)
                .amount(new BigDecimal("250.00"))
                .currency("MAD")
                .transactionReference("TX-123")
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        when(paymentRepository.saveAndFlush(payment))
                .thenReturn(payment);

        PaymentResponse response =
                paymentService.refundPayment(1L);

        assertEquals(PaymentStatus.REFUNDED,
                response.getStatus());

        verify(paymentRepository, times(1))
                .saveAndFlush(payment);

        verify(eventPublisher, times(1))
                .publishEvent(any(PaymentEvent.class));
    }

    // 10. Remboursement non autorisé
    @Test
    void shouldRejectRefundOfFailedPayment() {

        Payment payment = Payment.builder()
                .id(1L)
                .status(PaymentStatus.FAILED)
                .build();

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        assertThrows(
                InvalidPaymentException.class,
                () -> paymentService.refundPayment(1L)
        );

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verifyNoInteractions(eventPublisher);
    }

    // 11. Paiement introuvable
    @Test
    void shouldThrowExceptionWhenPaymentNotFound() {

        when(paymentRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                PaymentNotFoundException.class,
                () -> paymentService.getPaymentById(99L)
        );

        verifyNoInteractions(eventPublisher);
    }

    // 12. Remboursement répété
    @Test
    void shouldReturnAlreadyRefundedPayment() {

        Payment payment = Payment.builder()
                .id(1L)
                .status(PaymentStatus.REFUNDED)
                .build();

        when(paymentRepository.findById(1L))
                .thenReturn(Optional.of(payment));

        PaymentResponse response =
                paymentService.refundPayment(1L);

        assertEquals(PaymentStatus.REFUNDED,
                response.getStatus());

        verify(paymentRepository, never())
                .saveAndFlush(any(Payment.class));

        verifyNoInteractions(eventPublisher);
    }
}
