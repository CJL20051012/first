INSERT INTO t_research_draft (user_id, title, stock_code, content, source, status, create_time, update_time)
SELECT
  u.id,
  '医疗器械海外渠道跟踪',
  '300760',
  '跟踪海外订单恢复、汇率扰动、渠道库存与新品注册节奏，补充利润率修复和估值弹性判断。',
  'manual',
  'draft',
  '2026-04-17 14:20:00',
  '2026-04-18 07:40:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_research_draft d WHERE d.user_id = u.id AND d.title = '医疗器械海外渠道跟踪'
  );

INSERT INTO t_research_draft (user_id, title, stock_code, content, source, status, create_time, update_time)
SELECT
  u.id,
  '黄金与铜价联动研究提纲',
  '601899',
  '梳理金铜价格弹性、矿山产量释放、成本曲线变化与资本开支节奏，验证景气上行对盈利的传导。',
  'manual',
  'draft',
  '2026-04-16 18:10:00',
  '2026-04-17 21:15:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_research_draft d WHERE d.user_id = u.id AND d.title = '黄金与铜价联动研究提纲'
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
  '002594',
  '比亚迪',
  2024,
  '2024 年比亚迪在整车与动力电池双主线继续兑现增长，出口放量与高端车型占比提升改善盈利质量。',
  '比亚迪兼具整车制造、三电系统与品牌升级能力，是新能源车产业链中少数同时具备规模和产品节奏优势的龙头。',
  '重点关注出口占比提升、高端车型盈利能力与电池业务协同带来的利润率改善。',
  '后续成长驱动来自海外市场突破、智能化配置渗透以及新品周期带来的结构性放量。',
  '经营现金流表现稳健，但仍需结合资本开支与库存周转观察利润兑现质量。',
  '主要风险来自行业价格竞争持续、海外政策扰动以及新车型爬坡不及预期。',
  '适合作为新能源整车主线中的核心跟踪标的，建议继续跟踪出口、品牌升级与盈利弹性。',
  '# 比亚迪（002594）2024 年度研究报告
## 摘要
2024 年比亚迪在整车与动力电池双主线继续兑现增长。
## 关注点
- 出口增长节奏
- 高端车型盈利能力
- 电池业务协同释放',
  '2026-04-18 13:20:00',
  '2026-04-18 13:20:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '002594' AND r.year = 2024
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
  '688981',
  '中芯国际',
  2024,
  '2024 年中芯国际成熟制程景气修复，国产替代与产能利用率提升成为利润率回升的核心动力。',
  '中芯国际是国内先进制造与成熟制程并行布局的重要晶圆代工平台，具备产业链卡位价值。',
  '重点观察 8 英寸与 12 英寸产能利用率、ASP 变化以及新一轮资本开支强度。',
  '增长驱动来自国产替代深化、结构性需求回暖以及新客户导入后订单稳定性提升。',
  '现金流总体可控，但重资产投入周期要求持续跟踪资本开支回收效率。',
  '主要风险来自行业周期波动、价格竞争与地缘政策限制。',
  '中芯国际更适合作为半导体制造主线中的中期配置标的，建议跟踪利用率与订单结构改善。',
  '# 中芯国际（688981）2024 年度研究报告
## 摘要
成熟制程景气修复，国产替代与利用率提升构成核心逻辑。
## 关注点
- 利用率恢复
- ASP 稳定性
- 资本开支节奏',
  '2026-04-18 11:40:00',
  '2026-04-18 11:40:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '688981' AND r.year = 2024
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
  '601899',
  '紫金矿业',
  2024,
  '2024 年紫金矿业受益于金铜价格上行与重点项目放量，盈利弹性与现金流质量同步提升。',
  '紫金矿业拥有金铜双主线资源布局，矿山投产与成本控制能力决定其中期盈利上限。',
  '核心看点在于金铜价格联动、新增矿山达产速度以及资本开支向经营现金流的转化效率。',
  '成长性更多来自资源项目释放与全球金属景气回暖，具备顺周期和资源重估双重属性。',
  '经营现金流改善明显，但仍需关注商品价格波动对利润兑现的扰动。',
  '主要风险来自金铜价格回调、海外项目进度与汇率波动。',
  '适合作为资源股主线中的景气跟踪标的，建议围绕金铜价格和项目投产节奏持续验证。',
  '# 紫金矿业（601899）2024 年度研究报告
## 摘要
金铜价格与项目放量共同推动盈利修复。
## 关注点
- 金铜价格联动
- 项目投产节奏
- 现金流兑现质量',
  '2026-04-17 22:10:00',
  '2026-04-17 22:10:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1 FROM t_report_snapshot r WHERE r.user_id = u.id AND r.stock_code = '601899' AND r.year = 2024
  );
