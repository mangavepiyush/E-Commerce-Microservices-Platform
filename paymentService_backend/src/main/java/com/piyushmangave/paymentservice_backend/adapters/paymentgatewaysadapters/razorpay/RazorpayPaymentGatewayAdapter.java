package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.razorpay;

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

    @Value("${razorpay.api.key:dummyKey}")
    private String razorpayApiKey;

    public RazorpayPaymentGatewayAdapter(RazorpayClient razorpayClient) {
        this.razorpayClient = razorpayClient;
    }
    @Override
    public String createPaymentLink(String name, Long price, String email, Double amount) throws RazorpayException {
        try {
            JSONObject paymentLinkRequest = new JSONObject();
            paymentLinkRequest.put("amount", (long)(amount * 100)); // Razorpay expects amount in paise
            paymentLinkRequest.put("currency","INR");
            paymentLinkRequest.put("accept_partial",true);
            paymentLinkRequest.put("first_min_partial_amount",100);
            paymentLinkRequest.put("expire_by", (System.currentTimeMillis() / 1000) + 900); // 15 minutes in seconds
            paymentLinkRequest.put("reference_id", price.toString());
            paymentLinkRequest.put("description","Payment for Order #" + price);

            JSONObject customer = new JSONObject();
            customer.put("name", name);
            customer.put("contact", "+919876543210");
            customer.put("email", email);
            paymentLinkRequest.put("customer",customer);

            JSONObject notify = new JSONObject();
            notify.put("sms",true);
            notify.put("email",true);
            paymentLinkRequest.put("reminder_enable",true);

            JSONObject notes = new JSONObject();
            notes.put("policy_name","Order Payment");

            paymentLinkRequest.put("notes",notes);
            paymentLinkRequest.put("callback_url","https://scaler.com/");
            paymentLinkRequest.put("callback_method","get");

            PaymentLink payment = razorpayClient.paymentLink.create(paymentLinkRequest);

            return payment.get("short_url");
        } catch (RazorpayException e) {
            if (simulationEnabled || (razorpayApiKey != null && razorpayApiKey.contains("dummy"))) {
                System.out.println("Razorpay API call exception (simulation mode active): " + e.getMessage());
                return "https://rzp.io/i/simulated_ord_" + price;
            }
            throw e;
        }
    }
}
