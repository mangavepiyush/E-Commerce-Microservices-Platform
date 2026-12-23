package com.piyushmangave.paymentservice_backend.services;

import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.PaymentGatewayAdapter;
import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.PaymentGatewayStrategy;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final PaymentGatewayStrategy paymentGatewayStrategy;

    public PaymentService(PaymentGatewayStrategy paymentGatewayStrategy) {
        this.paymentGatewayStrategy = paymentGatewayStrategy;
    }


    public String createPaymentLink(String name, Long orderId, String email, Double amount) {
        PaymentGatewayAdapter gateway = paymentGatewayStrategy.getPaymentGateway();
        try {
            return gateway.createPaymentLink(name, orderId, email, amount);
        } catch (Exception e) {
            throw new IllegalStateException("Payment link creation failed", e);
        }
    }
}
