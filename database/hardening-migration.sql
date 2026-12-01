-- Run once against an EXISTING ecommerce_db. Back up the database first.
USE ecommerce_db;

ALTER TABLE products ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE orders
    ADD COLUMN payment_method ENUM('COD','ONLINE') NOT NULL DEFAULT 'COD',
    ADD COLUMN payment_status ENUM('PENDING','PAID','FAILED','VOID','REFUNDED') NOT NULL DEFAULT 'PENDING';

CREATE TABLE IF NOT EXISTS payments (
    id INT PRIMARY KEY AUTO_INCREMENT,
    order_id INT NOT NULL UNIQUE,
    method ENUM('COD','ONLINE') NOT NULL,
    status ENUM('PENDING','PAID','FAILED','VOID','REFUNDED') NOT NULL DEFAULT 'PENDING',
    amount DECIMAL(10,2) NOT NULL,
    provider_reference VARCHAR(190) NULL,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS order_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id INT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    detail VARCHAR(500),
    actor VARCHAR(150) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_events_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE INDEX idx_orders_status_date ON orders(status, created_at);
CREATE INDEX idx_order_events_order_date ON order_events(order_id, created_at);
