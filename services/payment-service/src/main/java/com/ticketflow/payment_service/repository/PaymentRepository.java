package com.ticketflow.payment_service.repository;

import com.ticketflow.payment_service.entity.Payment;
import com.ticketflow.payment_service.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByTransactionReference(String transactionReference);

    Optional<Payment> findByExternalReference(String externalReference);

    List<Payment> findByBookingId(Long bookingId);

    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Payment> findByStatus(PaymentStatus status);

    boolean existsByBookingIdAndStatus(Long bookingId, PaymentStatus status);

    List<Payment> findAllByOrderByCreatedAtDesc();
}
