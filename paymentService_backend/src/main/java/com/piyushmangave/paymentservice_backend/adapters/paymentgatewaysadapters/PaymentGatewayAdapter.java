package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters;

import java.math.BigDecimal;

public interface PaymentGatewayAdapter {

    record Link(String id, String url) {}

    Link createPaymentLink(String name, Long orderId, String email, BigDecimal amount) throws Exception;
}
