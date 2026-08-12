package com.piyushmangave.paymentservice_backend.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(name = "processed_webhook_events")
@Getter
@Setter
public class ProcessedWebhookEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider_event_id", nullable = false, unique = true)
    private String providerEventId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "payment_link_id")
    private String paymentLinkId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(nullable = false)
    private String status;

    @Column(name = "processed_at", nullable = false)
    private Date processedAt;
}
