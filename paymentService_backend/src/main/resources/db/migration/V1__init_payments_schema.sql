CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    payment_link_id VARCHAR(255),
    payment_id VARCHAR(255),
    amount DOUBLE,
    status VARCHAR(50) NOT NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_order_id (order_id),
    INDEX idx_payment_link_id (payment_link_id)
);

CREATE TABLE IF NOT EXISTS processed_webhook_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    provider_event_id VARCHAR(255) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    payment_link_id VARCHAR(255),
    order_id BIGINT,
    status VARCHAR(50) NOT NULL,
    processed_at DATETIME NOT NULL,
    CONSTRAINT uk_provider_event_id UNIQUE (provider_event_id)
);
