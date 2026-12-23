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
        return ResponseEntity.ok(paymentWebhookService.simulate(orderId, true));
    }

    @PostMapping("/failure/{orderId}")
    public ResponseEntity<String> simulateFailure(@PathVariable("orderId") Long orderId) {
        return ResponseEntity.ok(paymentWebhookService.simulate(orderId, false));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> invalidPayment(IllegalArgumentException e) {
        return ResponseEntity.status(409).body(e.getMessage());
    }
}
