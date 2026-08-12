package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.razorpay;

import com.razorpay.RazorpayClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayConfiguration {

    @Value("${razorpay.api.secret}")
    private String razorpayApiSecret;

    @Value("${razorpay.api.key}")
    private String razorpayApiKey;

    @Bean
    public RazorpayClient getRazorpayClient() {
        try {
            return new RazorpayClient(razorpayApiKey, razorpayApiSecret);
        } catch (Exception e) {
            throw new RuntimeException("Failed to create Razorpay client", e);
        }
    }
}