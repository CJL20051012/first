CREATE TABLE IF NOT EXISTS t_market_index (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(20) NOT NULL COMMENT '指数代码',
  name VARCHAR(50) NOT NULL COMMENT '指数名称',
  point DOUBLE COMMENT '最新点位',
  change_amount DOUBLE COMMENT '涨跌额',
  change_percent DOUBLE COMMENT '涨跌幅(%)',
  volume DOUBLE COMMENT '成交量',
  amount DOUBLE COMMENT '成交额',
  update_time DATETIME COMMENT '数据更新时间',
  sync_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '同步时间',
  UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
