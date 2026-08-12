package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters;

public interface PaymentGatewayAdapter {

    String createPaymentLink(String name, Long price, String email, Double amount) throws Exception;
}
