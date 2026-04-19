INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'report_ready',
  '宁德时代 2024 年研报已归档',
  '结合你 4 月 18 日的“动力电池 海外交付”检索，系统已生成最新摘要，重点覆盖储能订单兑现、海外客户交付节奏与碳酸锂价格回落。',
  0,
  '2026-04-18 11:30:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'report_ready'
      AND n.title = '宁德时代 2024 年研报已归档'
      AND n.create_time = '2026-04-18 11:30:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'sync_complete',
  '自选股行情同步完成',
  '贵州茅台、平安银行、宁德时代的最新行情与估值字段已更新，可在首页和个人中心继续查看。',
  0,
  '2026-04-18 10:42:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'sync_complete'
      AND n.title = '自选股行情同步完成'
      AND n.create_time = '2026-04-18 10:42:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'system',
  '林景妍补充了平安银行零售修复备注',
  '林景妍新增了零售风险成本、息差企稳与财富管理修复三条跟踪线索，适合直接并入你的银行板块周报。',
  0,
  '2026-04-18 09:56:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'system'
      AND n.title = '林景妍补充了平安银行零售修复备注'
      AND n.create_time = '2026-04-18 09:56:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'price_alert',
  '贵州茅台接近你的跟踪价位区间',
  '盘中价格回落至 1407 元附近，已接近你最近一次草稿里记录的渠道反馈观察区间。',
  0,
  '2026-04-17 19:18:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'price_alert'
      AND n.title = '贵州茅台接近你的跟踪价位区间'
      AND n.create_time = '2026-04-17 19:18:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'system',
  '周宸分享了白酒渠道跟踪摘要',
  '周宸上传了关于批价、经销商库存与直营节奏的渠道跟踪要点，已同步到你的协作提醒列表。',
  1,
  '2026-04-17 17:25:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'system'
      AND n.title = '周宸分享了白酒渠道跟踪摘要'
      AND n.create_time = '2026-04-17 17:25:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'report_ready',
  '平安银行季度跟踪卡片已更新',
  '你保存的平安银行跟踪卡片已补充资本回报、零售风险与息差修复三项提示，可直接进入研报中心查看。',
  1,
  '2026-04-17 14:05:00'
FROM t_user u
WHERE u.username = '123123'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'report_ready'
      AND n.title = '平安银行季度跟踪卡片已更新'
      AND n.create_time = '2026-04-17 14:05:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'system',
  '123123 查看了你分享的平安银行跟踪框架',
  '你在协作区共享的银行板块跟踪框架被 123123 打开，重点关注了零售修复与财富管理收入改善部分。',
  0,
  '2026-04-18 11:10:00'
FROM t_user u
WHERE u.username = 'lin.jingyan'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'system'
      AND n.title = '123123 查看了你分享的平安银行跟踪框架'
      AND n.create_time = '2026-04-18 11:10:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'report_ready',
  '平安银行 2024 年研究快照已保存',
  '系统已保存你的银行板块研究快照，当前摘要已整合资产质量、息差与资本回报三条主线。',
  0,
  '2026-04-18 10:20:00'
FROM t_user u
WHERE u.username = 'lin.jingyan'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'report_ready'
      AND n.title = '平安银行 2024 年研究快照已保存'
      AND n.create_time = '2026-04-18 10:20:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'sync_complete',
  '银行板块重点公司财务数据已同步',
  '平安银行、招商银行、宁波银行等重点标的的最新财务字段已经回填，你可以继续补充估值与资产质量判断。',
  1,
  '2026-04-17 20:05:00'
FROM t_user u
WHERE u.username = 'lin.jingyan'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'sync_complete'
      AND n.title = '银行板块重点公司财务数据已同步'
      AND n.create_time = '2026-04-17 20:05:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'price_alert',
  '招商银行估值回到关注区间',
  '盘后估值重新回到你上周记录的观察区间，适合跟进零售修复兑现速度与分红预期变化。',
  0,
  '2026-04-17 16:30:00'
FROM t_user u
WHERE u.username = 'lin.jingyan'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'price_alert'
      AND n.title = '招商银行估值回到关注区间'
      AND n.create_time = '2026-04-17 16:30:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'system',
  '123123 查看了你分享的茅台渠道纪要',
  '协作区记录显示，123123 打开了你分享的茅台渠道跟踪纪要，并重点查看了批价与经销商库存段落。',
  0,
  '2026-04-18 11:05:00'
FROM t_user u
WHERE u.username = 'zhou.chen'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'system'
      AND n.title = '123123 查看了你分享的茅台渠道纪要'
      AND n.create_time = '2026-04-18 11:05:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'report_ready',
  '贵州茅台 2024 年研究快照已保存',
  '最新快照已收录直营节奏、批价稳定性与系列酒放量三项判断，可继续补充渠道库存验证。',
  0,
  '2026-04-18 09:40:00'
FROM t_user u
WHERE u.username = 'zhou.chen'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'report_ready'
      AND n.title = '贵州茅台 2024 年研究快照已保存'
      AND n.create_time = '2026-04-18 09:40:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'sync_complete',
  '消费板块重点公司行情同步完成',
  '贵州茅台、五粮液、山西汾酒的最新行情与估值字段已同步，消费板块观察面板可继续使用。',
  1,
  '2026-04-17 21:15:00'
FROM t_user u
WHERE u.username = 'zhou.chen'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'sync_complete'
      AND n.title = '消费板块重点公司行情同步完成'
      AND n.create_time = '2026-04-17 21:15:00'
  );

INSERT INTO t_notification (user_id, type, title, content, is_read, create_time)
SELECT
  u.id,
  'price_alert',
  '五粮液盘中波动触发提醒',
  '五粮液盘中波动达到你设置的观察阈值，建议结合节前动销与渠道反馈继续跟进。',
  0,
  '2026-04-17 15:12:00'
FROM t_user u
WHERE u.username = 'zhou.chen'
  AND NOT EXISTS (
    SELECT 1
    FROM t_notification n
    WHERE n.user_id = u.id
      AND n.type = 'price_alert'
      AND n.title = '五粮液盘中波动触发提醒'
      AND n.create_time = '2026-04-17 15:12:00'
  );
