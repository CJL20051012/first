CREATE TABLE IF NOT EXISTS t_notification (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  type VARCHAR(50) NOT NULL COMMENT 'report_ready/sync_complete/price_alert/system',
  title VARCHAR(200) NOT NULL,
  content TEXT,
  is_read TINYINT(1) DEFAULT 0,
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_unread (user_id, is_read, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
