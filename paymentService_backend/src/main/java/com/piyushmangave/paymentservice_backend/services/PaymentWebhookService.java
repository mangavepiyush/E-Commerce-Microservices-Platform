package com.piyushmangave.paymentservice_backend.services;

import java.math.BigDecimal;

import com.piyushmangave.paymentservice_backend.models.Payment;
import com.piyushmangave.paymentservice_backend.models.PaymentStatus;
import com.piyushmangave.paymentservice_backend.models.ProcessedWebhookEvent;
import com.piyushmangave.paymentservice_backend.repositories.PaymentRepository;
import com.piyushmangave.paymentservice_backend.repositories.ProcessedWebhookEventRepository;
import com.piyushmangave.paymentservice_backend.security.InternalTokenService;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.Date;


@Service
public class PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final ProcessedWebhookEventRepository processedWebhookEventRepository;
    private final RestTemplate restTemplate;
    private final InternalTokenService internalTokenService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${razorpay.webhook.secret}")
    private String webhookSecret;

    @Value("${payment.gateway.simulation-enabled:false}")
    private boolean simulationEnabled;

    public PaymentWebhookService(
            PaymentRepository paymentRepository,
            ProcessedWebhookEventRepository processedWebhookEventRepository,
            RestTemplate restTemplate,
            InternalTokenService internalTokenService,
            KafkaTemplate<String, String> kafkaTemplate) {
        this.paymentRepository = paymentRepository;
        this.processedWebhookEventRepository = processedWebhookEventRepository;
        this.restTemplate = restTemplate;
        this.internalTokenService = internalTokenService;
        this.kafkaTemplate = kafkaTemplate;
    }

    public boolean verifySignature(String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }

        try {
            return Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (Exception e) {
            System.err.println("Webhook signature verification failed: " + e.getMessage());
            return false;
        }
    }

    @Transactional
    public String processWebhook(String payload, String signature) {
        if (!verifySignature(payload, signature)) {
            throw new IllegalArgumentException("Invalid or missing Razorpay webhook signature");
        }

        final JSONObject event;
        final JSONObject link;
        final String type;
        try {
            event = new JSONObject(payload);
            type = event.getString("event");
            if (!"payment_link.paid".equals(type) && !"payment_link.cancelled".equals(type)
                    && !"payment_link.expired".equals(type)) {
                return "Event ignored";
            }
            link = event.getJSONObject("payload").getJSONObject("payment_link").getJSONObject("entity");
            String id = link.getString("id");
            Payment payment = paymentRepository.findByPaymentLinkId(id)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown payment link"));
            if (!payment.getOrderId().toString().equals(link.getString("reference_id"))
                    || !"INR".equals(link.getString("currency"))
                    || !matchesAmount(payment, link.get("amount"))
                    || ("payment_link.paid".equals(type) && !matchesAmount(payment, link.get("amount_paid")))) {
                throw new IllegalArgumentException("Payment details do not match the order");
            }
            String eventId = event.optString("id", "");
            return applyResult(payment, type, eventId.isBlank() ? type + "_" + id : eventId);
        } catch (org.json.JSONException | NumberFormatException ex) {
            throw new IllegalArgumentException("Malformed payment link event", ex);
        }
    }

    private boolean matchesAmount(Payment payment, Object paise) {
        return payment.getAmount().movePointRight(2).compareTo(new BigDecimal(paise.toString())) == 0;
    }

    @Transactional
    public String simulate(Long orderId, boolean success) {
        if (!simulationEnabled) {
            throw new IllegalStateException("Simulation disabled");
        }
        String id = "sim_plink_" + orderId;
        Payment payment = paymentRepository.findByPaymentLinkId(id)
                .filter(p -> orderId.equals(p.getOrderId()))
                .orElseThrow(() -> new IllegalArgumentException("Unknown simulated payment"));
        String type = success ? "payment_link.paid" : "payment_link.cancelled";
        return applyResult(payment, type, type + "_" + id);
    }

    // Called with the payment row locked. The amount is fixed when the link is created.
    private String applyResult(Payment payment, String eventType, String providerEventId) {
        boolean isSuccess = "payment_link.paid".equals(eventType);
        PaymentStatus target = isSuccess ? PaymentStatus.SUCCESS : PaymentStatus.FAILURE;
        if (payment.getStatus() == target) {
            return "Event already processed";
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalArgumentException("Payment already finalized");
        }
        if (processedWebhookEventRepository.findByProviderEventId(providerEventId).isPresent()) {
            throw new IllegalArgumentException("Event ID already bound to another payment");
        }
        String paymentLinkId = payment.getPaymentLinkId();
        Long orderId = payment.getOrderId();
        ProcessedWebhookEvent webhookEvent = new ProcessedWebhookEvent();
        webhookEvent.setProviderEventId(providerEventId);
        webhookEvent.setEventType(eventType);
        webhookEvent.setPaymentLinkId(paymentLinkId);
        webhookEvent.setOrderId(orderId);
        webhookEvent.setStatus(isSuccess ? "SUCCESS" : "FAILED");
        webhookEvent.setProcessedAt(new Date());
        processedWebhookEventRepository.save(webhookEvent);

        payment.setStatus(target);
        payment.setUpdatedAt(new Date());
        paymentRepository.save(payment);

        // Invoke Order Service via authenticated internal JWT
        String authToken = internalTokenService.generateInternalAdminToken();
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authToken);
        headers.set("X-Payment-Amount-INR", payment.getAmount().toPlainString());
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);

        String orderServiceUrl = "http://orderservice/orders/" + orderId + (isSuccess ? "/payment-success" : "/payment-failed");

        try {
            restTemplate.postForObject(orderServiceUrl, requestEntity, String.class);
        } catch (Exception e) {
            System.err.println("Order Service notification call failed: " + e.getMessage());
            throw new RuntimeException("Failed to update Order Service status: " + e.getMessage(), e);
        }

        // Publish Kafka event
        try {
            String kafkaTopic = isSuccess ? "payment_success" : "payment_failed";
            String kafkaMessage = String.format("{\"orderId\":%d,\"paymentLinkId\":\"%s\",\"status\":\"%s\"}",
                    orderId, paymentLinkId, isSuccess ? "SUCCESS" : "FAILED");
            kafkaTemplate.send(kafkaTopic, kafkaMessage);
        } catch (Exception e) {
            System.err.println("Kafka event publishing failed: " + e.getMessage());
        }

        return "Webhook processed successfully";
    }
}
