package com.ticketflow.payment_service.repository;

import com.ticketflow.payment_service.entity.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {

    List<PaymentAttempt> findByPaymentIdOrderByCreatedAtDesc(Long paymentId);

    Optional<PaymentAttempt> findByProviderEventId(String providerEventId);

    boolean existsByProviderEventId(String providerEventId);
}
