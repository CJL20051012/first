CREATE TABLE IF NOT EXISTS t_sector_hot (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  sector_name VARCHAR(50) NOT NULL COMMENT '板块名称',
  change_percent DOUBLE COMMENT '涨跌幅(%)',
  turnover_amount DOUBLE COMMENT '成交额(亿)',
  leading_stock VARCHAR(50) COMMENT '领涨股',
  stock_count INT COMMENT '成分股数量',
  trade_date DATE NOT NULL COMMENT '交易日',
  sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_sector_date (sector_name, trade_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
