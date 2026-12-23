package com.piyushmangave.paymentservice_backend;

import java.math.BigDecimal;

import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.razorpay.RazorpayPaymentGatewayAdapter;
import com.razorpay.RazorpayClient;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PaymentSimulationTest {
    @Test
    void simulatedLinkDoesNotCallProvider() throws Exception {
        RazorpayClient client = mock(RazorpayClient.class);
        var adapter = new RazorpayPaymentGatewayAdapter(client);
        ReflectionTestUtils.setField(adapter, "simulationEnabled", true);
        assertEquals("https://example.invalid/simulated/orders/123",
                adapter.createPaymentLink("Test", 123L, "test@example.com", new BigDecimal("19.99")).url());
        verifyNoInteractions(client);
    }
}
