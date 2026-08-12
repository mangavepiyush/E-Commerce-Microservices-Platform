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
        // 1. Get the order details from the order service
        // restTemplate.getForObject("http://orderservice.naman.dev/orders/{orderId}", Order.class, orderId);
        /// price = order.getPrice();
        Long price = 123L;

        // 2. Get a payment gateway based upon a `strategy`
        PaymentGatewayAdapter paymentGatewayAdapter = paymentGatewayStrategy.getPaymentGateway();


        String url = "";

        // 3. Call the payment gateway to create a payment link
        try {
            url = paymentGatewayAdapter.createPaymentLink(name,orderId,email,amount);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 4. Return the payment link
        return url;
    }
}
