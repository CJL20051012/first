INSERT INTO t_user (username, password, nickname, create_time, update_time, role)
VALUES ('123123', '$2a$10$84bw/OQCwr9BwXluJn.VYOBgB6uicPP1gcQPHfwDXL50ww0EwDtU6', '123123', NOW(), NOW(), 'USER')
ON DUPLICATE KEY UPDATE
  password = VALUES(password),
  nickname = VALUES(nickname),
  update_time = NOW(),
  role = 'USER';

INSERT INTO t_user (username, password, nickname, create_time, update_time, role)
VALUES ('lin.jingyan', '$2a$10$5Rai4pMGE84ASD1Prd8fMuqU8dw1u72yMSi/VOVRGJcwl8lJW.0k.', '林景妍', NOW(), NOW(), 'USER')
ON DUPLICATE KEY UPDATE
  password = VALUES(password),
  nickname = VALUES(nickname),
  update_time = NOW(),
  role = 'USER';

INSERT INTO t_user (username, password, nickname, create_time, update_time, role)
VALUES ('zhou.chen', '$2a$10$5Rai4pMGE84ASD1Prd8fMuqU8dw1u72yMSi/VOVRGJcwl8lJW.0k.', '周宸', NOW(), NOW(), 'USER')
ON DUPLICATE KEY UPDATE
  password = VALUES(password),
  nickname = VALUES(nickname),
  update_time = NOW(),
  role = 'USER';

INSERT INTO t_favorite (user_id, stock_code, stock_name, create_time)
SELECT u.id, '600519', '贵州茅台', '2026-04-10 09:20:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_favorite f WHERE f.user_id = u.id AND f.stock_code = '600519'
  );

INSERT INTO t_favorite (user_id, stock_code, stock_name, create_time)
SELECT u.id, '000001', '平安银行', '2026-04-11 10:10:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_favorite f WHERE f.user_id = u.id AND f.stock_code = '000001'
  );

INSERT INTO t_favorite (user_id, stock_code, stock_name, create_time)
SELECT u.id, '300750', '宁德时代', '2026-04-12 08:40:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_favorite f WHERE f.user_id = u.id AND f.stock_code = '300750'
  );

INSERT INTO t_search_history (user_id, keyword, stock_code, stock_name, create_time)
SELECT u.id, '贵州茅台 渠道反馈', '600519', '贵州茅台', '2026-04-17 09:15:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_search_history h
    WHERE h.user_id = u.id
      AND h.keyword = '贵州茅台 渠道反馈'
      AND h.stock_code = '600519'
  );

INSERT INTO t_search_history (user_id, keyword, stock_code, stock_name, create_time)
SELECT u.id, '平安银行 息差修复', '000001', '平安银行', '2026-04-17 11:30:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_search_history h
    WHERE h.user_id = u.id
      AND h.keyword = '平安银行 息差修复'
      AND h.stock_code = '000001'
  );

INSERT INTO t_search_history (user_id, keyword, stock_code, stock_name, create_time)
SELECT u.id, '动力电池 海外交付', '300750', '宁德时代', '2026-04-18 10:05:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_search_history h
    WHERE h.user_id = u.id
      AND h.keyword = '动力电池 海外交付'
      AND h.stock_code = '300750'
  );

INSERT INTO t_research_draft (user_id, title, stock_code, content, source, status, create_time, update_time)
SELECT
  u.id,
  '白酒渠道反馈跟踪纪要',
  '600519',
  '整理批价变化、终端动销、经销商回款节奏与直营放量情况，补充渠道库存和节日备货反馈。',
  'manual',
  'draft',
  '2026-04-15 09:20:00',
  '2026-04-17 18:40:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_research_draft d WHERE d.user_id = u.id AND d.title = '白酒渠道反馈跟踪纪要'
  );

INSERT INTO t_research_draft (user_id, title, stock_code, content, source, status, create_time, update_time)
SELECT
  u.id,
  '银行资产质量周观察',
  '000001',
  '核对零售不良生成、对公投放节奏、拨备覆盖水平与资本回报，补充息差与财富管理修复线索。',
  'manual',
  'draft',
  '2026-04-16 10:15:00',
  '2026-04-18 09:45:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_research_draft d WHERE d.user_id = u.id AND d.title = '银行资产质量周观察'
  );

INSERT INTO t_research_draft (user_id, title, stock_code, content, source, status, create_time, update_time)
SELECT
  u.id,
  '动力电池产业链景气度草稿',
  '300750',
  '跟踪储能订单、海外客户交付、产能利用率与碳酸锂价格变化，补充利润率弹性与竞争格局判断。',
  'manual',
  'draft',
  '2026-04-17 08:50:00',
  '2026-04-18 11:10:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_research_draft d WHERE d.user_id = u.id AND d.title = '动力电池产业链景气度草稿'
  );

INSERT INTO t_report_snapshot (
  user_id,
  stock_code,
  stock_name,
  year,
  summary,
  company_profile,
  financial_highlights,
  growth_analysis,
  cashflow_analysis,
  risk_signals,
  ai_conclusion,
  report_markdown,
  create_time,
  update_time
)
SELECT
  u.id,
  '000001',
  '平安银行',
  2024,
  '2024 年平安银行实现归母净利润约 445 亿元，息差承压但对公投放和资产质量保持韧性，建议继续跟踪零售修复与资本回报。',
  '平安银行仍以零售与对公双轮驱动为主线，2024 年在风险出清和资产结构调整之间维持了较强经营韧性。',
  '净利润保持行业前列，核心看点集中在零售业务修复节奏、拨备水平和对公贷款投放质量。',
  '增长端从规模扩张转向质量改善，盈利弹性更多取决于息差企稳与零售风险成本回落。',
  '经营现金流总体稳健，资本补充压力可控，但需要持续观察零售条线恢复后的利润兑现质量。',
  '主要风险来自息差继续下行、零售资产质量修复慢于预期以及财富管理收入波动。',
  '平安银行更适合作为银行板块中的稳健跟踪标的，建议结合估值、资产质量和分红能力持续观察。',
  '# 平安银行（000001）2024 年研究报告

## 摘要
2024 年平安银行实现归母净利润约 445 亿元，息差承压但对公投放和资产质量保持韧性。

## 关注点
- 零售风险成本回落节奏
- 息差企稳情况
- 资本回报与分红能力',
  '2026-04-18 09:30:00',
  '2026-04-18 09:30:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '000001' AND r.year = 2024
  );

INSERT INTO t_report_snapshot (
  user_id,
  stock_code,
  stock_name,
  year,
  summary,
  company_profile,
  financial_highlights,
  growth_analysis,
  cashflow_analysis,
  risk_signals,
  ai_conclusion,
  report_markdown,
  create_time,
  update_time
)
SELECT
  u.id,
  '600519',
  '贵州茅台',
  2024,
  '2024 年贵州茅台营收约 1741 亿元、归母净利润约 1196 亿元，直营渠道与系列酒增长延续，高端白酒景气仍具韧性。',
  '贵州茅台仍是高端白酒定价锚，直营、系列酒与文旅延展共同支撑品牌溢价与现金流质量。',
  '收入和利润继续保持高质量增长，渠道结构优化与系列酒放量是 2024 年的主要观察点。',
  '增长驱动从单纯提价转向直营占比提升、系列酒放量和品牌场景扩容，成长确定性依旧较强。',
  '经营现金流充沛，回款质量优异，现金储备和分红能力持续领先消费行业核心资产。',
  '主要风险来自高端消费复苏节奏、批价波动以及渠道库存调整带来的阶段性扰动。',
  '贵州茅台仍是消费板块中确定性最高的核心资产之一，建议继续围绕渠道、批价与直营节奏跟踪。',
  '# 贵州茅台（600519）2024 年研究报告

## 摘要
2024 年贵州茅台营收约 1741 亿元、归母净利润约 1196 亿元，直营渠道与系列酒增长延续。

## 关注点
- 批价与渠道库存
- 系列酒放量节奏
- 直营结构变化',
  '2026-04-17 20:15:00',
  '2026-04-17 20:15:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '600519' AND r.year = 2024
  );

INSERT INTO t_report_snapshot (
  user_id,
  stock_code,
  stock_name,
  year,
  summary,
  company_profile,
  financial_highlights,
  growth_analysis,
  cashflow_analysis,
  risk_signals,
  ai_conclusion,
  report_markdown,
  create_time,
  update_time
)
SELECT
  u.id,
  '300750',
  '宁德时代',
  2024,
  '2024 年宁德时代营收约 3620 亿元、归母净利润约 507 亿元，储能与海外客户拓展保持领先，关注产能利用率与原材料周期。',
  '宁德时代在动力电池与储能电池两条主线上保持领先，海外交付和技术平台迭代构成长期竞争壁垒。',
  '利润率韧性、海外交付节奏和储能业务放量是 2024 年财报最值得跟踪的三条主线。',
  '成长性取决于海外市场渗透、储能订单兑现和新技术平台商业化效率，行业龙头地位依旧稳固。',
  '现金流表现优于多数制造业龙头，但仍需结合资本开支与原材料价格周期判断利润弹性。',
  '主要风险来自海外贸易政策变化、行业价格竞争加剧以及原材料价格波动。',
  '宁德时代更适合作为新能源主线中的核心配置标的，建议持续跟踪储能放量与海外盈利能力。',
  '# 宁德时代（300750）2024 年研究报告

## 摘要
2024 年宁德时代营收约 3620 亿元、归母净利润约 507 亿元，储能与海外客户拓展保持领先。

## 关注点
- 储能订单兑现
- 海外交付与盈利能力
- 原材料价格周期',
  '2026-04-16 18:20:00',
  '2026-04-16 18:20:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '300750' AND r.year = 2024
  );

INSERT INTO t_report_snapshot (
  user_id,
  stock_code,
  stock_name,
  year,
  summary,
  company_profile,
  financial_highlights,
  growth_analysis,
  cashflow_analysis,
  risk_signals,
  ai_conclusion,
  report_markdown,
  create_time,
  update_time
)
SELECT
  u.id,
  '000001',
  '平安银行',
  2024,
  '研究员林景妍持续跟踪平安银行零售修复、资产质量与资本回报，认为估值修复需要等待息差企稳与财富管理收入改善。',
  '林景妍覆盖银行板块，重点跟踪息差、零售风险和资本回报之间的再平衡。',
  '当前最核心的验证点是零售风险处置结束后的盈利弹性。',
  '银行板块整体估值不高，但修复仍需时间。',
  '现金流与资本约束相对平稳。',
  '风险点仍在于息差和零售条线恢复速度。',
  '适合继续做季度型跟踪。',
  '# 平安银行外部研究员快照',
  '2026-04-14 11:00:00',
  '2026-04-14 11:00:00'
FROM t_user u
WHERE u.username = 'lin.jingyan'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '000001' AND r.year = 2024
  );

INSERT INTO t_report_snapshot (
  user_id,
  stock_code,
  stock_name,
  year,
  summary,
  company_profile,
  financial_highlights,
  growth_analysis,
  cashflow_analysis,
  risk_signals,
  ai_conclusion,
  report_markdown,
  create_time,
  update_time
)
SELECT
  u.id,
  '600519',
  '贵州茅台',
  2024,
  '研究员周宸重点跟踪批价、渠道库存和直营放量，认为茅台仍具备消费龙头中的盈利确定性优势。',
  '周宸覆盖消费板块，长期跟踪高端白酒与渠道结构变化。',
  '直营结构优化和系列酒增长构成双支撑。',
  '品牌溢价与现金流优势依旧显著。',
  '现金流稳定，回款质量优秀。',
  '风险来自批价和消费复苏波动。',
  '适合做高确定性消费资产跟踪。',
  '# 贵州茅台外部研究员快照',
  '2026-04-13 15:20:00',
  '2026-04-13 15:20:00'
FROM t_user u
WHERE u.username = 'zhou.chen'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '600519' AND r.year = 2024
  );
