CREATE TABLE audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    table_id VARCHAR(255) NOT NULL,
    table_name VARCHAR(255) NOT NULL,
    old_field_value LONGTEXT NULL,
    new_field_value LONGTEXT NULL,
    changed_by VARCHAR(255) NOT NULL DEFAULT 'system',
    action VARCHAR(255) NOT NULL,
    created_at BIGINT NOT NULL,
    CONSTRAINT PK_audit_log PRIMARY KEY (id),
    KEY idx_audit_log_created_at (created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE orders (
    id VARCHAR(36) NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    status INT NOT NULL,
    version BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    created_at BIGINT NOT NULL,
    CONSTRAINT PK_orders PRIMARY KEY (id),
    KEY idx_orders_customer_name_created_at (customer_name, created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id VARCHAR(36) NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    created_at BIGINT NOT NULL,
    CONSTRAINT PK_order_items PRIMARY KEY (id),
    CONSTRAINT FK_order_items_orders FOREIGN KEY (order_id) REFERENCES orders (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE invoices (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id VARCHAR(36) NOT NULL,
    invoice_number VARCHAR(50) NOT NULL,
    status INT NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    issued_at BIGINT NOT NULL,
    CONSTRAINT PK_invoices PRIMARY KEY (id),
    CONSTRAINT UK_invoices_order_id UNIQUE (order_id),
    CONSTRAINT UK_invoices_invoice_number UNIQUE (invoice_number),
    CONSTRAINT FK_invoices_orders FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE outbox (
    id BIGINT NOT NULL AUTO_INCREMENT,
    event_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    aggregate_id VARCHAR(36) NOT NULL,
    payload JSON NOT NULL,
    metadata JSON NOT NULL,
    correlation_id VARCHAR(255) NOT NULL,
    published_at BIGINT NULL,
    created_at BIGINT NOT NULL,
    CONSTRAINT PK_outbox PRIMARY KEY (id),
    UNIQUE KEY uk_outbox_event_id (event_id),
    KEY idx_outbox_unpublished (published_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE inbox (
    id BIGINT NOT NULL AUTO_INCREMENT,
    consumer VARCHAR(255) NOT NULL,
    event_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    status INT NOT NULL DEFAULT 1
        COMMENT '1=PENDING; 2=PROCESSED; 3=RETRY_WAIT; 4=QUARANTINED',
    payload JSON NOT NULL,
    metadata JSON NOT NULL,
    error TEXT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    completed_at BIGINT NULL,
    next_retry_at BIGINT NULL,
    quarantined_at BIGINT NULL,
    created_at BIGINT NOT NULL,
    CONSTRAINT PK_inbox PRIMARY KEY (id),
    UNIQUE KEY uk_inbox_consumer (event_id, consumer),
    KEY idx_inbox_relay (status, next_retry_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

