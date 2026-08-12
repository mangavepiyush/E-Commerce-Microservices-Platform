CREATE TABLE IF NOT EXISTS inventory_reservation_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    operation_type VARCHAR(50) NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME NOT NULL,
    CONSTRAINT uk_order_product_op UNIQUE (order_id, product_id, operation_type)
);
