CREATE TABLE IF NOT EXISTS t_research_note (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    stock_code VARCHAR(20) NOT NULL,
    tags VARCHAR(255),
    note TEXT,
    research_status VARCHAR(50) DEFAULT 'watching',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_research_note_user_stock UNIQUE (user_id, stock_code)
);

CREATE TABLE IF NOT EXISTS t_report_snapshot (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    stock_code VARCHAR(20) NOT NULL,
    stock_name VARCHAR(100) NOT NULL,
    year INT NOT NULL,
    summary TEXT,
    company_profile TEXT,
    financial_highlights TEXT,
    growth_analysis TEXT,
    cashflow_analysis TEXT,
    risk_signals TEXT,
    ai_conclusion TEXT,
    report_markdown LONGTEXT,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS t_sync_job_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_name VARCHAR(100) NOT NULL,
    state VARCHAR(30) NOT NULL,
    summary VARCHAR(255),
    error_message VARCHAR(500),
    started_at TIMESTAMP,
    finished_at TIMESTAMP,
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_research_note_user_id ON t_research_note (user_id);
CREATE INDEX idx_report_snapshot_user_id ON t_report_snapshot (user_id);
CREATE INDEX idx_report_snapshot_stock_code ON t_report_snapshot (stock_code);
CREATE INDEX idx_sync_job_log_task_name ON t_sync_job_log (task_name);
CREATE INDEX idx_sync_job_log_create_time ON t_sync_job_log (create_time);
