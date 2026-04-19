CREATE TABLE IF NOT EXISTS t_research_draft (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  stock_code VARCHAR(20),
  content TEXT,
  source VARCHAR(50) DEFAULT 'manual',
  status VARCHAR(20) DEFAULT 'draft' COMMENT 'draft/published',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
