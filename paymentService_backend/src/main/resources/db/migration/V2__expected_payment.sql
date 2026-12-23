ALTER TABLE payments MODIFY amount DECIMAL(19,2) NULL,
    ADD CONSTRAINT uk_payment_order UNIQUE (order_id);
