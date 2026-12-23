package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.razorpay;

import java.math.BigDecimal;

import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.PaymentGatewayAdapter;
import com.razorpay.PaymentLink;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RazorpayPaymentGatewayAdapter implements PaymentGatewayAdapter {

    private final RazorpayClient razorpayClient;

    @Value("${payment.gateway.simulation-enabled:false}")
    private boolean simulationEnabled;

    public RazorpayPaymentGatewayAdapter(RazorpayClient razorpayClient) {
        this.razorpayClient = razorpayClient;
    }
    @Override
    public Link createPaymentLink(String name, Long orderId, String email, BigDecimal amount) throws RazorpayException {
        if (simulationEnabled) {
            return new Link("sim_plink_" + orderId, "https://example.invalid/simulated/orders/" + orderId);
        }
        JSONObject request = new JSONObject();
        request.put("amount", amount.movePointRight(2).longValueExact());
        request.put("currency", "INR");
        request.put("accept_partial", false);
        request.put("expire_by", (System.currentTimeMillis() / 1000) + 900);
        request.put("reference_id", orderId.toString());
        request.put("description", "Payment for Order #" + orderId);
        request.put("customer", new JSONObject().put("name", name).put("email", email));
        PaymentLink payment = razorpayClient.paymentLink.create(request);
        return new Link(payment.get("id"), payment.get("short_url"));
    }
}
