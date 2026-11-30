package com.ticketflow.payment_service.service;

import com.ticketflow.payment_service.dto.PaymentRequest;
import com.ticketflow.payment_service.dto.PaymentResponse;
import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.enums.PaymentStatus;
import com.ticketflow.payment_service.enums.SimulationResult;
import com.ticketflow.payment_service.exception.*;
import com.ticketflow.payment_service.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;

    // Effectuer un paiement
    public PaymentResponse processPayment(
            PaymentRequest request) {

        // Vérifier le montant
        if (request.getAmount() == null
                || request.getAmount().signum() <= 0) {

            throw new InvalidPaymentException(
                    "Payment amount must be positive");
        }

        // Vérifier l'idempotence
        var existingPayment =
                paymentRepository.findByIdempotencyKey(
                        request.getIdempotencyKey());

        if (existingPayment.isPresent()) {

            Payment existing = existingPayment.get();

            if (!existing.getBookingId()
                    .equals(request.getBookingId())
                    || existing.getAmount()
                    .compareTo(request.getAmount()) != 0
                    || !existing.getCurrency()
                    .equals(request.getCurrency())) {

                throw new DuplicatePaymentException(
                        "Idempotency key already used "
                                + "with different payment details");
            }

            return mapToResponse(existing);
        }

        // Éviter un deuxième paiement réussi
        if (paymentRepository.existsByBookingIdAndStatus(
                request.getBookingId(),
                PaymentStatus.SUCCESS)) {

            throw new DuplicatePaymentException(
                    "This booking has already been paid");
        }

        // Éviter un paiement pendant une transaction en attente
        if (paymentRepository.existsByBookingIdAndStatus(
                request.getBookingId(),
                PaymentStatus.PENDING)) {

            throw new DuplicatePaymentException(
                    "A payment is already pending");
        }

        // Simuler une indisponibilité
        if (request.getSimulationResult()
                == SimulationResult.UNAVAILABLE) {

            throw new PaymentUnavailableException(
                    "Payment system is temporarily unavailable");
        }

        if (request.getSimulationResult() == null) {
            throw new InvalidPaymentException(
                    "Simulation result is required");
        }

        // Déterminer le statut du paiement
        PaymentStatus status =
                switch (request.getSimulationResult()) {

                    case SUCCESS -> PaymentStatus.SUCCESS;
                    case FAILED -> PaymentStatus.FAILED;
                    case PENDING -> PaymentStatus.PENDING;

                    case UNAVAILABLE ->
                            throw new PaymentUnavailableException(
                                    "Payment system unavailable");
                };

        // Créer le paiement
        Payment payment = Payment.builder()
                .bookingId(request.getBookingId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .idempotencyKey(request.getIdempotencyKey())
                .status(status)
                .build();

        Payment savedPayment =
                paymentRepository.save(payment);

        return mapToResponse(savedPayment);
    }

    // Consulter un paiement par ID
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found: " + id));

        return mapToResponse(payment);
    }

    // Afficher l'historique
    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {

        return paymentRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Rechercher par réservation
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByBookingId(
            Long bookingId) {

        return paymentRepository.findByBookingId(bookingId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Rembourser un paiement
    public PaymentResponse refundPayment(Long id) {

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found: " + id));

        // Un remboursement répété retourne le même résultat
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            return mapToResponse(payment);
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {

            throw new InvalidPaymentException(
                    "Only successful payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);

        return mapToResponse(
                paymentRepository.saveAndFlush(payment));
    }

    // Conversion Entity vers DTO
    private PaymentResponse mapToResponse(Payment payment) {

        return PaymentResponse.builder()
                .id(payment.getId())
                .bookingId(payment.getBookingId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .transactionReference(
                        payment.getTransactionReference())
                .status(payment.getStatus())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
