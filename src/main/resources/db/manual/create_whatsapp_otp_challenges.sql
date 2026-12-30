CREATE TABLE IF NOT EXISTS whatsapp_otp_challenges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    telephone VARCHAR(32) NOT NULL,
    purpose VARCHAR(32) NOT NULL,
    code_hash VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    last_sent_at DATETIME(6) NOT NULL,
    window_started_at DATETIME(6) NOT NULL,
    send_count INT NOT NULL,
    failed_attempts INT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_whatsapp_otp_phone_purpose UNIQUE (telephone, purpose),
    INDEX idx_whatsapp_otp_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
