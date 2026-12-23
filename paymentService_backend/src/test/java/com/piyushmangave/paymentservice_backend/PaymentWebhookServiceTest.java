package com.piyushmangave.paymentservice_backend;

import java.math.BigDecimal;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpEntity;

import com.piyushmangave.paymentservice_backend.models.Payment;
import com.piyushmangave.paymentservice_backend.models.PaymentStatus;
import com.piyushmangave.paymentservice_backend.models.ProcessedWebhookEvent;
import com.piyushmangave.paymentservice_backend.repositories.PaymentRepository;
import com.piyushmangave.paymentservice_backend.repositories.ProcessedWebhookEventRepository;
import com.piyushmangave.paymentservice_backend.security.InternalTokenService;
import com.piyushmangave.paymentservice_backend.services.PaymentWebhookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentWebhookServiceTest {

    private PaymentRepository paymentRepository;
    private ProcessedWebhookEventRepository processedWebhookEventRepository;
    private RestTemplate restTemplate;
    private InternalTokenService internalTokenService;
    private KafkaTemplate<String, String> kafkaTemplate;
    private PaymentWebhookService paymentWebhookService;

    @BeforeEach
    void setUp() {
        paymentRepository = mock(PaymentRepository.class);
        processedWebhookEventRepository = mock(ProcessedWebhookEventRepository.class);
        restTemplate = mock(RestTemplate.class);
        internalTokenService = mock(InternalTokenService.class);
        kafkaTemplate = mock(KafkaTemplate.class);

        paymentWebhookService = new PaymentWebhookService(
                paymentRepository,
                processedWebhookEventRepository,
                restTemplate,
                internalTokenService,
                kafkaTemplate
        );

        ReflectionTestUtils.setField(paymentWebhookService, "simulationEnabled", true);
        ReflectionTestUtils.setField(paymentWebhookService, "webhookSecret", "dummy_webhook_secret");
        when(internalTokenService.generateInternalAdminToken()).thenReturn("Bearer dummy_token");
    }

    private Payment pending() {
        Payment payment = new Payment();
        payment.setOrderId(99L);
        payment.setPaymentLinkId("sim_plink_99");
        payment.setAmount(new BigDecimal("39.98"));
        payment.setStatus(PaymentStatus.PENDING);
        when(paymentRepository.findByPaymentLinkId("sim_plink_99")).thenReturn(Optional.of(payment));
        return payment;
    }

    private String event(String currency, int amount, int paid) {
        return """
                {"event":"payment_link.paid","payload":{"payment_link":{"entity":{
                  "id":"sim_plink_99","reference_id":"99","currency":"%s","amount":%d,"amount_paid":%d
                }}}}
                """.formatted(currency, amount, paid);
    }

    private String deliver(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("dummy_webhook_secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        return paymentWebhookService.processWebhook(payload, signature);
    }

    @Test
    void simulationIsSeparateFromThePublicWebhook() {
        assertFalse(paymentWebhookService.verifySignature("{}", "simulated_signature"));
    }

    @Test
    void missingSignatureIsRejected() {
        assertFalse(paymentWebhookService.verifySignature("{}", null));
        assertFalse(paymentWebhookService.verifySignature("{}", ""));
    }

    @Test
    void signedPaymentUsesExpectedAmountAndStableEventId() throws Exception {
        Payment payment = pending();
        assertEquals("Webhook processed successfully", deliver(event("INR", 3998, 3998)));
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        ArgumentCaptor<ProcessedWebhookEvent> record = ArgumentCaptor.forClass(ProcessedWebhookEvent.class);
        verify(processedWebhookEventRepository).save(record.capture());
        assertEquals("payment_link.paid_sim_plink_99", record.getValue().getProviderEventId());
        verify(restTemplate).postForObject(eq("http://orderservice/orders/99/payment-success"),
                argThat(o -> o instanceof HttpEntity<?> e && "39.98".equals(e.getHeaders().getFirst("X-Payment-Amount-INR"))),
                eq(String.class));
        assertEquals("Event already processed", deliver(event("INR", 3998, 3998)));
        verify(kafkaTemplate, times(1)).send(eq("payment_success"), anyString());
    }

    @Test
    void rejectWrongCurrencyAmountReferenceAndPartialPayment() {
        Payment payment = pending();
        assertThrows(IllegalArgumentException.class, () -> deliver(event("USD", 3998, 3998)));
        assertThrows(IllegalArgumentException.class, () -> deliver(event("INR", 30000000, 30000000)));
        assertThrows(IllegalArgumentException.class, () -> deliver(event("INR", 3998, 3997)));
        assertThrows(IllegalArgumentException.class, () -> deliver(event("INR", 3998, 3998)
                .replace("\"99\"", "\"98\"")));
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        verifyNoInteractions(restTemplate, kafkaTemplate, processedWebhookEventRepository);
    }

    @Test
    void simulationPreservesOrderAmountAndCannotReverseFailure() {
        Payment payment = pending();
        assertEquals("Webhook processed successfully", paymentWebhookService.simulate(99L, false));
        assertEquals(PaymentStatus.FAILURE, payment.getStatus());
        assertEquals(new BigDecimal("39.98"), payment.getAmount());
        assertEquals("Event already processed", paymentWebhookService.simulate(99L, false));
        assertThrows(IllegalArgumentException.class, () -> paymentWebhookService.simulate(99L, true));
        verify(paymentRepository, times(1)).save(payment);
    }

    @Test
    void unrecognizedEventsDoNotFailOrders() throws Exception {
        assertEquals("Event ignored", deliver("{\"event\":\"payment_link.partially_paid\"}"));
        assertThrows(IllegalArgumentException.class, () -> deliver("{}"));
        verifyNoInteractions(paymentRepository, restTemplate, kafkaTemplate);
    }

    @Test
    void testProcessWebhook_InvalidSignature_ThrowsException() {
        ReflectionTestUtils.setField(paymentWebhookService, "simulationEnabled", false);
        ReflectionTestUtils.setField(paymentWebhookService, "webhookSecret", "real_secret");

        String payload = "{\"event\":\"payment_link.paid\",\"id\":\"evt_bad_sig\",\"orderId\":99}";

        assertThrows(IllegalArgumentException.class, () ->
                paymentWebhookService.processWebhook(payload, "invalid_signature")
        );
    }
}
