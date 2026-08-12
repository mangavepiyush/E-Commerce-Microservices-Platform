package com.piyushmangave.paymentservice_backend.repositories;

import com.piyushmangave.paymentservice_backend.models.ProcessedWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProcessedWebhookEventRepository extends JpaRepository<ProcessedWebhookEvent, Long> {
    Optional<ProcessedWebhookEvent> findByProviderEventId(String providerEventId);
}
