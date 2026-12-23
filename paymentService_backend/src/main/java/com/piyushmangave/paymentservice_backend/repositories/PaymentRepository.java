package com.piyushmangave.paymentservice_backend.repositories;

import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.piyushmangave.paymentservice_backend.models.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(Long orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findByPaymentLinkId(String paymentLinkId);
}
