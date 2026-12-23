package com.piyushmangave.paymentservice_backend.services;

import java.util.Date;
import com.piyushmangave.paymentservice_backend.models.Payment;
import com.piyushmangave.paymentservice_backend.models.PaymentStatus;
import com.piyushmangave.paymentservice_backend.repositories.PaymentRepository;

import java.math.BigDecimal;

import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.PaymentGatewayAdapter;
import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.PaymentGatewayStrategy;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final PaymentGatewayStrategy paymentGatewayStrategy;

    private final PaymentRepository payments;

    public PaymentService(PaymentGatewayStrategy paymentGatewayStrategy, PaymentRepository payments) {
        this.paymentGatewayStrategy = paymentGatewayStrategy;
        this.payments = payments;
    }

    public String createPaymentLink(String name, Long orderId, String email, BigDecimal amount) {
        if (orderId == null || amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("A valid order and positive INR amount are required");
        }
        BigDecimal expected = amount.setScale(2);
        if (payments.findByOrderId(orderId).isPresent()) {
            throw new IllegalStateException("Order already has a payment");
        }
        PaymentGatewayAdapter.Link link;
        try {
            link = paymentGatewayStrategy.getPaymentGateway().createPaymentLink(name, orderId, email, expected);
        } catch (Exception e) {
            throw new IllegalStateException("Payment link creation failed", e);
        }
        if (link == null || link.id() == null || link.id().isBlank() || link.url() == null || link.url().isBlank()) {
            throw new IllegalStateException("Incomplete payment link");
        }
        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setPaymentLinkId(link.id());
        payment.setAmount(expected);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setCreatedAt(new Date());
        payment.setUpdatedAt(payment.getCreatedAt());
        payments.save(payment);
        return link.url();
    }
}
