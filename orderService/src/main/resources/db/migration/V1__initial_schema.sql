CREATE TABLE orders
(
    id                     BIGINT AUTO_INCREMENT NOT NULL,
    created_at             datetime NULL,
    updated_at             datetime NULL,
    is_deleted             BIT(1) NULL,
    user_id                BIGINT NOT NULL,
    user_email             VARCHAR(255) NULL,
    order_status           VARCHAR(255) NULL,
    total_amount           DOUBLE NULL,
    payment_link           VARCHAR(1000) NULL,
    shipping_full_name     VARCHAR(255) NULL,
    shipping_phone_number  VARCHAR(255) NULL,
    shipping_address_line1 VARCHAR(255) NULL,
    shipping_address_line2 VARCHAR(255) NULL,
    shipping_city          VARCHAR(255) NULL,
    shipping_state         VARCHAR(255) NULL,
    shipping_postal_code   VARCHAR(255) NULL,
    shipping_country       VARCHAR(255) NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id)
);

CREATE TABLE order_item
(
    id                BIGINT AUTO_INCREMENT NOT NULL,
    created_at        datetime NULL,
    updated_at        datetime NULL,
    is_deleted        BIT(1) NULL,
    product_id        BIGINT NOT NULL,
    product_name      VARCHAR(255) NULL,
    price_at_purchase DOUBLE NULL,
    quantity          INT NOT NULL,
    order_id          BIGINT NULL,
    CONSTRAINT pk_order_item PRIMARY KEY (id)
);

ALTER TABLE order_item
    ADD CONSTRAINT FK_ORDER_ITEM_ON_ORDER FOREIGN KEY (order_id) REFERENCES orders (id);
