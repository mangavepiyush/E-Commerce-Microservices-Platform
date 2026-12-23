ALTER TABLE orders MODIFY total_amount DECIMAL(19,2) NULL;
ALTER TABLE order_item MODIFY price_at_purchase DECIMAL(19,2) NULL;
