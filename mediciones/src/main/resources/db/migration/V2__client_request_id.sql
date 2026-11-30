ALTER TABLE mediciones
    ADD COLUMN IF NOT EXISTS client_request_id VARCHAR(36) NULL;

ALTER TABLE mediciones
    ADD UNIQUE KEY IF NOT EXISTS uk_mediciones_client_request_id (client_request_id);
