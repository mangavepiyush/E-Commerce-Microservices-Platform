CREATE TABLE inventory
(
    id                 BIGINT AUTO_INCREMENT NOT NULL,
    created_at         datetime NULL,
    updated_at         datetime NULL,
    is_deleted         BIT(1) NULL,
    product_id         BIGINT NOT NULL,
    available_quantity INT NOT NULL,
    reserved_quantity  INT NOT NULL,
    CONSTRAINT pk_inventory PRIMARY KEY (id)
);

ALTER TABLE inventory
    ADD CONSTRAINT uc_inventory_product_id UNIQUE (product_id);
