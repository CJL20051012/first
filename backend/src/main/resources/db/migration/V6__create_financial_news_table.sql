CREATE TABLE IF NOT EXISTS t_financial_news (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(500) NOT NULL COMMENT '快讯标题',
  content TEXT COMMENT '快讯正文',
  source VARCHAR(100) COMMENT '来源',
  publish_time DATETIME COMMENT '发布时间',
  url VARCHAR(500) COMMENT '原文链接',
  sync_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '同步时间',
  INDEX idx_publish_time (publish_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
