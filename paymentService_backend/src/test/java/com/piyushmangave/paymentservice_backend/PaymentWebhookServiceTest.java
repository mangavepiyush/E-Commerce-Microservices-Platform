package com.piyushmangave.paymentservice_backend;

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

    @Test
    void testVerifySignature_ValidSimulatedSignature() {
        assertTrue(paymentWebhookService.verifySignature("{}", "simulated_signature"));
    }

    @Test
    void testVerifySignature_MissingSignature_ReturnsFalse() {
        assertFalse(paymentWebhookService.verifySignature("{}", null));
        assertFalse(paymentWebhookService.verifySignature("{}", ""));
    }

    @Test
    void testProcessWebhook_SuccessPayment_FirstTime() {
        String payload = "{\"event\":\"payment_link.paid\",\"id\":\"evt_123\",\"orderId\":99,\"payload\":{\"payment_link\":{\"entity\":{\"id\":\"plink_123\",\"reference_id\":\"99\",\"amount\":15000000}}}}";

        when(processedWebhookEventRepository.findByProviderEventId("evt_123")).thenReturn(Optional.empty());
        when(paymentRepository.findByOrderId(99L)).thenReturn(Optional.empty());

        String result = paymentWebhookService.processWebhook(payload, "simulated_signature");

        assertEquals("Webhook processed successfully", result);

        ArgumentCaptor<ProcessedWebhookEvent> eventCaptor = ArgumentCaptor.forClass(ProcessedWebhookEvent.class);
        verify(processedWebhookEventRepository).save(eventCaptor.capture());
        assertEquals("evt_123", eventCaptor.getValue().getProviderEventId());
        assertEquals("SUCCESS", eventCaptor.getValue().getStatus());

        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        assertEquals(99L, paymentCaptor.getValue().getOrderId());
        assertEquals(PaymentStatus.SUCCESS, paymentCaptor.getValue().getStatus());

        verify(restTemplate).postForObject(eq("http://orderservice/orders/99/payment-success"), any(), eq(String.class));
        verify(kafkaTemplate).send(eq("payment_success"), anyString());
    }

    @Test
    void testProcessWebhook_DuplicateEvent_ReturnsAlreadyProcessedIdempotently() {
        String payload = "{\"event\":\"payment_link.paid\",\"id\":\"evt_duplicate\",\"orderId\":99}";
        ProcessedWebhookEvent existing = new ProcessedWebhookEvent();
        existing.setProviderEventId("evt_duplicate");

        when(processedWebhookEventRepository.findByProviderEventId("evt_duplicate")).thenReturn(Optional.of(existing));

        String result = paymentWebhookService.processWebhook(payload, "simulated_signature");

        assertEquals("Event already processed", result);
        verify(paymentRepository, never()).save(any());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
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
