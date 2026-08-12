package com.piyushmangave.paymentservice_backend.controllers;

import com.piyushmangave.paymentservice_backend.services.PaymentWebhookService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/razorpay/simulate")
@ConditionalOnProperty(name = "payment.gateway.simulation-enabled", havingValue = "true")
public class RazorpaySimulationController {

    private final PaymentWebhookService paymentWebhookService;

    public RazorpaySimulationController(PaymentWebhookService paymentWebhookService) {
        this.paymentWebhookService = paymentWebhookService;
    }

    @PostMapping("/success/{orderId}")
    public ResponseEntity<String> simulateSuccess(@PathVariable("orderId") Long orderId) {
        String eventId = "sim_evt_success_" + orderId + "_" + System.currentTimeMillis();
        String payload = String.format(
                "{\"event\":\"payment_link.paid\",\"id\":\"%s\",\"orderId\":%d,\"payload\":{\"payment_link\":{\"entity\":{\"id\":\"sim_plink_%d\",\"reference_id\":\"%d\",\"amount\":30000000}}}}",
                eventId, orderId, orderId, orderId
        );

        String result = paymentWebhookService.processWebhook(payload, "simulated_signature");
        return ResponseEntity.ok(result);
    }

    @PostMapping("/failure/{orderId}")
    public ResponseEntity<String> simulateFailure(@PathVariable("orderId") Long orderId) {
        String eventId = "sim_evt_failed_" + orderId + "_" + System.currentTimeMillis();
        String payload = String.format(
                "{\"event\":\"payment_link.cancelled\",\"id\":\"%s\",\"orderId\":%d,\"payload\":{\"payment_link\":{\"entity\":{\"id\":\"sim_plink_%d\",\"reference_id\":\"%d\",\"amount\":30000000}}}}",
                eventId, orderId, orderId, orderId
        );

        String result = paymentWebhookService.processWebhook(payload, "simulated_signature");
        return ResponseEntity.ok(result);
    }
}
