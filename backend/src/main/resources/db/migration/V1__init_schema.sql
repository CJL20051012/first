CREATE TABLE IF NOT EXISTS t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    password VARCHAR(100) NOT NULL,
    nickname VARCHAR(100),
    avatar VARCHAR(255),
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    CONSTRAINT uk_user_username UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS t_favorite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    stock_code VARCHAR(20) NOT NULL,
    stock_name VARCHAR(100) NOT NULL,
    create_time TIMESTAMP NOT NULL,
    CONSTRAINT uk_favorite_user_stock UNIQUE (user_id, stock_code)
);

CREATE TABLE IF NOT EXISTS t_search_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    keyword VARCHAR(100) NOT NULL,
    stock_code VARCHAR(20),
    stock_name VARCHAR(100),
    create_time TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS t_stock_basic (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ts_code VARCHAR(16) NOT NULL,
    code VARCHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    company_full_name VARCHAR(200),
    area VARCHAR(50),
    city VARCHAR(50),
    industry VARCHAR(100),
    market VARCHAR(50),
    exchange VARCHAR(20),
    listing_date VARCHAR(10),
    website VARCHAR(255),
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_stock_basic_ts_code UNIQUE (ts_code),
    CONSTRAINT uk_stock_basic_code UNIQUE (code)
);

CREATE TABLE IF NOT EXISTS t_financial_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ts_code VARCHAR(16) NOT NULL,
    code VARCHAR(6) NOT NULL,
    year INT NOT NULL,
    report_date DATE NOT NULL,
    announcement_date DATE,
    revenue DOUBLE,
    net_profit DOUBLE,
    gross_margin DOUBLE,
    roe DOUBLE,
    debt_ratio DOUBLE,
    operating_cash_flow DOUBLE,
    yoy_revenue DOUBLE,
    yoy_net_profit DOUBLE,
    sync_time TIMESTAMP NOT NULL,
    CONSTRAINT uk_financial_report_code_year UNIQUE (code, year)
);

CREATE TABLE IF NOT EXISTS t_quote_snapshot (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ts_code VARCHAR(16) NOT NULL,
    code VARCHAR(6) NOT NULL,
    trade_date DATE NOT NULL,
    close_price DOUBLE,
    change_percent DOUBLE,
    pe DOUBLE,
    pb DOUBLE,
    market_value DOUBLE,
    sync_time TIMESTAMP NOT NULL,
    CONSTRAINT uk_quote_snapshot_code_trade_date UNIQUE (code, trade_date)
);

CREATE INDEX idx_favorite_user_id ON t_favorite (user_id);
CREATE INDEX idx_search_history_user_id ON t_search_history (user_id);
CREATE INDEX idx_stock_basic_name ON t_stock_basic (name);
CREATE INDEX idx_financial_report_code ON t_financial_report (code);
CREATE INDEX idx_quote_snapshot_code ON t_quote_snapshot (code);
