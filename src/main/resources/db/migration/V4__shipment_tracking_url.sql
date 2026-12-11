ALTER TABLE shipments
    ADD COLUMN tracking_url VARCHAR(512) NULL AFTER tracking_number;
