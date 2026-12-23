CREATE TABLE productservice.subcategory
(
    id         BIGINT AUTO_INCREMENT NOT NULL,
    created_at datetime              NULL,
    updated_at datetime              NULL,
    is_deleted BIT(1)                NULL,
    surname    VARCHAR(255)          NULL,
    CONSTRAINT pk_subcategory PRIMARY KEY (id)
);
