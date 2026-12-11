CREATE TABLE IF NOT EXISTS store_tax_settings (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    gst_percentage DECIMAL(5, 2) NOT NULL DEFAULT 5.00,
    gst_label VARCHAR(100) NOT NULL DEFAULT 'GST',
    apply_to_all_products BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by VARCHAR(255) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO store_tax_settings (id, enabled, gst_percentage, gst_label, apply_to_all_products, updated_by)
VALUES (1, TRUE, 5.00, 'GST', TRUE, 'SYSTEM')
ON DUPLICATE KEY UPDATE id = id;
