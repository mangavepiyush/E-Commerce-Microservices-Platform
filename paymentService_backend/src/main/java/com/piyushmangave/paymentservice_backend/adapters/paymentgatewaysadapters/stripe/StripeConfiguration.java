//package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.stripe;
//
//import com.stripe.Stripe;
//import com.stripe.StripeClient;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//
//@Configuration
//public class StripeConfiguration {
//    @Value("null")
//    private String stripeApiKey;
//
//    @Bean
//    public StripeClient getStripeClient() {
//        Stripe.apiKey = stripeApiKey;
//        return new StripeClient(stripeApiKey);
//    }
//
//}
