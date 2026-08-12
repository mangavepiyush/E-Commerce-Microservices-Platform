package com.piyushmangave.paymentservice_backend.services;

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
import java.util.Optional;

@Service
public class PaymentWebhookService {

    private final PaymentRepository paymentRepository;
    private final ProcessedWebhookEventRepository processedWebhookEventRepository;
    private final RestTemplate restTemplate;
    private final InternalTokenService internalTokenService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${razorpay.webhook.secret:dummy_webhook_secret}")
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

        if (simulationEnabled && ("simulated_signature".equals(signature) || "dummy_webhook_secret".equals(webhookSecret))) {
            return true;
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

        JSONObject eventJson = new JSONObject(payload);
        String eventType = eventJson.optString("event", "payment_link.paid");
        
        JSONObject payloadObj = eventJson.optJSONObject("payload");
        JSONObject entityObj = null;
        
        if (payloadObj != null) {
            if (payloadObj.has("payment_link")) {
                entityObj = payloadObj.getJSONObject("payment_link").getJSONObject("entity");
            } else if (payloadObj.has("payment")) {
                entityObj = payloadObj.getJSONObject("payment").getJSONObject("entity");
            }
        }

        String providerEventId = eventJson.optString("id", null);
        if (providerEventId == null || providerEventId.isBlank()) {
            String paymentId = entityObj != null ? entityObj.optString("id", "") : "";
            providerEventId = eventType + "_" + paymentId + "_" + System.currentTimeMillis();
        }

        // Idempotency check: providerEventId
        Optional<ProcessedWebhookEvent> existingEvent = processedWebhookEventRepository.findByProviderEventId(providerEventId);
        if (existingEvent.isPresent()) {
            System.out.println("Webhook event already processed: " + providerEventId);
            return "Event already processed";
        }

        String paymentLinkId = entityObj != null ? entityObj.optString("id", "") : "";
        Long orderId = null;
        Double amount = null;

        if (entityObj != null) {
            if (entityObj.has("reference_id")) {
                try {
                    orderId = Long.parseLong(entityObj.getString("reference_id"));
                } catch (Exception ignored) {}
            }
            if (entityObj.has("amount")) {
                amount = entityObj.getDouble("amount") / 100.0;
            }
        }

        if (orderId == null && eventJson.has("orderId")) {
            orderId = eventJson.getLong("orderId");
        }

        if (orderId == null) {
            throw new IllegalArgumentException("Unable to determine orderId from webhook payload");
        }

        boolean isSuccess = "payment_link.paid".equals(eventType) || "payment.captured".equals(eventType) || "payment_success".equals(eventType);

        // Save idempotency record first
        ProcessedWebhookEvent webhookEvent = new ProcessedWebhookEvent();
        webhookEvent.setProviderEventId(providerEventId);
        webhookEvent.setEventType(eventType);
        webhookEvent.setPaymentLinkId(paymentLinkId);
        webhookEvent.setOrderId(orderId);
        webhookEvent.setStatus(isSuccess ? "SUCCESS" : "FAILED");
        webhookEvent.setProcessedAt(new Date());
        processedWebhookEventRepository.save(webhookEvent);

        // Save Payment record
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(new Payment());
        payment.setOrderId(orderId);
        payment.setPaymentLinkId(paymentLinkId);
        payment.setAmount(amount != null ? amount : 0.0);
        payment.setStatus(isSuccess ? PaymentStatus.SUCCESS : PaymentStatus.FAILURE);
        if (payment.getCreatedAt() == null) {
            payment.setCreatedAt(new Date());
        }
        payment.setUpdatedAt(new Date());
        paymentRepository.save(payment);

        // Invoke Order Service via authenticated internal JWT
        String authToken = internalTokenService.generateInternalAdminToken();
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authToken);
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);

        String targetEndpoint = isSuccess ?
                "http://paymentservice/../orderService/orders/" + orderId + "/payment-success" :
                "http://paymentservice/../orderService/orders/" + orderId + "/payment-failed";

        // Call Order Service via Eureka host "http://orderservice/orders/{orderId}/payment-success"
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
