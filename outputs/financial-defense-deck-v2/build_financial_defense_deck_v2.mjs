import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { Presentation, PresentationFile } from "@oai/artifact-tool";

const W = 1280;
const H = 720;

const COLORS = {
  navy: "#0B1220",
  navy2: "#111C2E",
  ink: "#172033",
  slate: "#53657A",
  muted: "#7B8CA0",
  bg: "#F6F8FB",
  white: "#FFFFFF",
  border: "#DCE5EF",
  teal: "#00A896",
  tealSoft: "#DDF7F1",
  gold: "#D6A84F",
  goldSoft: "#FFF3D6",
  cyan: "#36BFFA",
  cyanSoft: "#E0F2FE",
  blue: "#2F66F6",
  blueSoft: "#E8F0FF",
  red: "#E85555",
  redSoft: "#FFE5E5",
  purple: "#7C5CFF",
  purpleSoft: "#EFECFF",
  transparent: "#00000000",
};

const FONT = {
  title: "Microsoft YaHei",
  body: "Microsoft YaHei",
  mono: "Consolas",
};

const __filename = fileURLToPath(import.meta.url);
const DECK_DIR = path.dirname(__filename);
const PROJECT_DIR = path.resolve(DECK_DIR, "..", "..");
const SCRATCH_DIR = path.join(PROJECT_DIR, "tmp", "slides", "financial-defense-deck-v2");
const PREVIEW_DIR = path.join(SCRATCH_DIR, "preview");

const ASSETS = {
  home: path.join(PROJECT_DIR, "home-page-2.png"),
  homeCrop: path.join(SCRATCH_DIR, "reference-images", "home-crop.png"),
  homeOld: path.join(PROJECT_DIR, "home-page.png"),
  login: path.join(PROJECT_DIR, "login-page.png"),
  detail: path.join(PROJECT_DIR, "detail-page.png"),
  compare: path.join(PROJECT_DIR, "compare-page.png"),
};

const SOURCES = [
  "README.md",
  "PROJECT_ANALYSIS.md",
  "src/router/index.js",
  "backend/pom.xml",
  "docker-compose.yml",
  ".github/workflows/ci.yml",
];

async function ensureDirs() {
  await fs.mkdir(DECK_DIR, { recursive: true });
  await fs.mkdir(PREVIEW_DIR, { recursive: true });
}

async function readImageBlob(imagePath) {
  const bytes = await fs.readFile(imagePath);
  return bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength);
}

function line(fill = COLORS.transparent, width = 0) {
  return { style: "solid", fill, width };
}

function addShape(slide, geometry, left, top, width, height, fill, stroke = COLORS.transparent, strokeWidth = 0) {
  return slide.shapes.add({
    geometry,
    position: { left, top, width, height },
    fill,
    line: line(stroke, strokeWidth),
  });
}

function setText(shape, text, opts = {}) {
  shape.text = text;
  shape.text.fontSize = opts.size ?? 18;
  shape.text.bold = Boolean(opts.bold);
  shape.text.color = opts.color ?? COLORS.ink;
  shape.text.typeface = opts.face ?? FONT.body;
  shape.text.alignment = opts.align ?? "left";
  shape.text.verticalAlignment = opts.valign ?? "top";
  shape.text.insets = opts.insets ?? { left: 0, right: 0, top: 0, bottom: 0 };
  if (opts.autoFit) shape.text.autoFit = opts.autoFit;
}

function addText(slide, text, opts = {}) {
  const box = addShape(
    slide,
    opts.geometry ?? "rect",
    opts.left ?? 0,
    opts.top ?? 0,
    opts.width ?? 100,
    opts.height ?? 40,
    opts.fill ?? COLORS.transparent,
    opts.stroke ?? COLORS.transparent,
    opts.strokeWidth ?? 0,
  );
  setText(box, text, opts);
  return box;
}

function addPanel(slide, left, top, width, height, opts = {}) {
  return addShape(
    slide,
    opts.geometry ?? "roundRect",
    left,
    top,
    width,
    height,
    opts.fill ?? COLORS.white,
    opts.stroke ?? COLORS.border,
    opts.strokeWidth ?? 1,
  );
}

function addFooter(slide, pageNo, dark = false) {
  addText(slide, "金融投研助手 v2", {
    left: 60,
    top: 666,
    width: 220,
    height: 20,
    size: 10,
    bold: true,
    color: dark ? "#A8C4DD" : COLORS.muted,
    face: FONT.mono,
  });
  addText(slide, String(pageNo).padStart(2, "0"), {
    left: 1168,
    top: 666,
    width: 52,
    height: 20,
    size: 10,
    bold: true,
    color: dark ? COLORS.teal : COLORS.blue,
    face: FONT.mono,
    align: "right",
  });
}

function addHeader(slide, pageNo, title, subtitle, opts = {}) {
  const dark = Boolean(opts.dark);
  slide.background.fill = dark ? COLORS.navy : COLORS.bg;
  addText(slide, "DEFENSE DECK", {
    left: 60,
    top: 30,
    width: 160,
    height: 20,
    size: 11,
    bold: true,
    color: opts.accent ?? COLORS.teal,
    face: FONT.mono,
  });
  addShape(slide, "rect", 60, 62, 1160, 2, dark ? "#213B58" : "#D9E3EE");
  addText(slide, title, {
    left: 60,
    top: 88,
    width: opts.titleWidth ?? 780,
    height: 52,
    size: 29,
    bold: true,
    color: dark ? COLORS.white : COLORS.ink,
    face: FONT.title,
    autoFit: "shrinkText",
  });
  addText(slide, subtitle, {
    left: 60,
    top: 140,
    width: 910,
    height: 38,
    size: 15,
    color: dark ? "#C6D8EA" : COLORS.slate,
    autoFit: "shrinkText",
  });
  addFooter(slide, pageNo, dark);
}

function addNote(slide, text) {
  slide.speakerNotes.setText(`${text}\n\n资料来源：\n${SOURCES.map((item) => `- ${item}`).join("\n")}`);
}

async function addImage(slide, imagePath, left, top, width, height, fit = "cover", geometry = "roundRect") {
  const image = slide.images.add({
    blob: await readImageBlob(imagePath),
    fit,
    alt: path.basename(imagePath),
  });
  image.position = { left, top, width, height };
  if (geometry) image.geometry = geometry;
  return image;
}

function addChip(slide, text, left, top, width, opts = {}) {
  const fill = opts.fill ?? COLORS.tealSoft;
  const color = opts.color ?? COLORS.teal;
  addPanel(slide, left, top, width, 32, {
    fill,
    stroke: opts.stroke ?? COLORS.transparent,
    strokeWidth: opts.strokeWidth ?? 0,
  });
  addText(slide, text, {
    left,
    top: top + 5,
    width,
    height: 20,
    size: opts.size ?? 12,
    bold: true,
    color,
    align: "center",
    valign: "middle",
    autoFit: "shrinkText",
  });
}

function addInfoCard(slide, left, top, width, height, title, body, accent, opts = {}) {
  const dark = Boolean(opts.dark);
  addPanel(slide, left, top, width, height, {
    fill: dark ? "#132238" : COLORS.white,
    stroke: dark ? "#284460" : COLORS.border,
    strokeWidth: 1,
  });
  addShape(slide, "rect", left, top, 7, height, accent);
  addText(slide, title, {
    left: left + 22,
    top: top + 18,
    width: width - 40,
    height: 24,
    size: opts.titleSize ?? 16,
    bold: true,
    color: dark ? COLORS.white : COLORS.ink,
    autoFit: "shrinkText",
  });
  addText(slide, body, {
    left: left + 22,
    top: top + 52,
    width: width - 40,
    height: height - 66,
    size: opts.bodySize ?? 12,
    color: dark ? "#D5E4F2" : COLORS.slate,
    autoFit: "shrinkText",
  });
}

function addCircleIcon(slide, left, top, label, fill, color = COLORS.white) {
  addShape(slide, "ellipse", left, top, 46, 46, fill);
  addText(slide, label, {
    left,
    top: top + 10,
    width: 46,
    height: 24,
    size: 15,
    bold: true,
    color,
    align: "center",
    valign: "middle",
  });
}

function addFlowNode(slide, left, top, width, title, body, accent, idx) {
  addPanel(slide, left, top, width, 136, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addCircleIcon(slide, left + 18, top + 18, idx, accent);
  addText(slide, title, {
    left: left + 76,
    top: top + 20,
    width: width - 92,
    height: 22,
    size: 14,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });
  addText(slide, body, {
    left: left + 18,
    top: top + 70,
    width: width - 36,
    height: 50,
    size: 11,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
}

async function addScreenshotCard(slide, left, top, width, height, title, caption, imagePath, fit = "cover") {
  addPanel(slide, left, top, width, height, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, title, {
    left: left + 18,
    top: top + 14,
    width: width - 36,
    height: 22,
    size: 14,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });
  addText(slide, caption, {
    left: left + 18,
    top: top + 38,
    width: width - 36,
    height: 20,
    size: 10,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
  await addImage(slide, imagePath, left + 14, top + 68, width - 28, height - 82, fit, "rect");
}

function addConnector(slide, x1, y1, x2, y2, fill = "#B9C8D9") {
  const w = Math.max(20, x2 - x1);
  addShape(slide, "rightArrow", x1, y1, w, 24, fill);
}

async function slide1(presentation) {
  const slide = presentation.slides.add();
  slide.background.fill = COLORS.navy;
  addShape(slide, "ellipse", 740, -160, 560, 560, "#122D49");
  addShape(slide, "ellipse", 1010, 468, 330, 330, "#0F3A4B");
  addShape(slide, "ellipse", -150, 540, 330, 330, "#132238");
  addShape(slide, "rect", 0, 0, W, H, "#0B1220CC");

  addChip(slide, "项目答辩 / 10 分钟", 70, 72, 150, { fill: COLORS.tealSoft, color: COLORS.teal });
  addText(slide, "金融投研助手 v2", {
    left: 70,
    top: 132,
    width: 560,
    height: 64,
    size: 35,
    bold: true,
    color: COLORS.white,
    face: FONT.title,
  });
  addText(slide, "面向 A 股研究场景的前后端一体化投研平台", {
    left: 72,
    top: 204,
    width: 650,
    height: 34,
    size: 18,
    color: "#D7E7F7",
  });
  addText(slide, "从智能选股、个股研究、双股对比，到报告沉淀、观察池管理与系统状态监控，形成可演示、可部署、可持续迭代的研究闭环。", {
    left: 72,
    top: 270,
    width: 610,
    height: 84,
    size: 16,
    color: "#AFC5DB",
    autoFit: "shrinkText",
  });
  addChip(slide, "Vue 3", 72, 388, 86, { fill: "#102C44", color: COLORS.cyan, stroke: "#214C6F", strokeWidth: 1 });
  addChip(slide, "Spring Boot 3", 172, 388, 132, { fill: "#102C44", color: COLORS.cyan, stroke: "#214C6F", strokeWidth: 1 });
  addChip(slide, "MySQL + Redis", 318, 388, 134, { fill: "#102C44", color: COLORS.cyan, stroke: "#214C6F", strokeWidth: 1 });
  addChip(slide, "Docker Compose", 466, 388, 142, { fill: "#102C44", color: COLORS.cyan, stroke: "#214C6F", strokeWidth: 1 });

  addPanel(slide, 72, 476, 520, 112, { fill: "#111C2E", stroke: "#284460", strokeWidth: 1 });
  addText(slide, "姓名：__________     班级：__________\n指导老师：__________     日期：__________", {
    left: 96,
    top: 508,
    width: 472,
    height: 50,
    size: 15,
    color: "#EAF4FF",
    autoFit: "shrinkText",
  });

  await addImage(slide, ASSETS.homeCrop, 735, 104, 468, 354, "cover", "roundRect");
  addInfoCard(slide, 760, 488, 420, 92, "开场定位", "不是交易系统，而是围绕 A 股研究过程构建的全栈投研工作台。", COLORS.teal, { dark: true, bodySize: 13 });
  addFooter(slide, 1, true);
  addNote(slide, "开场先说明项目定位：本项目不是交易系统，而是服务投研过程的研究链路平台。然后用一句话概括 v2 的核心：它把选股、研究、对比、报告、观察池和系统监控串成闭环。");
}

function slide2(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 2, "项目背景与问题", "传统投研流程分散，数据查询、分析判断、报告沉淀和系统运维缺少统一入口。");
  addInfoCard(slide, 70, 220, 340, 190, "研究入口分散", "选股、详情、对比、报告通常在不同工具完成，切换成本高，现场演示也不连贯。", COLORS.blue);
  addInfoCard(slide, 470, 220, 340, 190, "分析过程难沉淀", "结论、备注、标签和报告无法形成持续追踪，下一轮研究很难复用。", COLORS.teal);
  addInfoCard(slide, 870, 220, 340, 190, "工程深度不足", "普通课程项目常停留在页面展示，缺少数据、缓存、同步、测试和部署链路。", COLORS.gold);
  addPanel(slide, 70, 472, 1140, 126, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "我的设计目标", { left: 98, top: 496, width: 160, height: 26, size: 15, bold: true, color: COLORS.blue, face: FONT.mono });
  addText(slide, "把分散的研究动作整合为一个可运行、可验证、可交付的全栈系统，让答辩既能讲产品价值，也能讲工程实现。", {
    left: 98,
    top: 536,
    width: 980,
    height: 36,
    size: 20,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });
  addNote(slide, "这一页建议讲三件事：第一，投研流程本身是碎片化的；第二，研究结论需要沉淀；第三，课程答辩不应只停在界面，还要有数据和工程支撑。");
}

function slide3(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 3, "项目目标与用户", "围绕个人投资者、分析师和答辩评审，构建从发现标的到输出报告的闭环体验。");
  const users = [
    ["个人投资者", "快速筛选候选股，理解核心财务指标与风险提示。", COLORS.blue],
    ["金融分析师", "通过趋势、对比和报告快照提高研究效率。", COLORS.teal],
    ["投研团队", "沉淀观察池、标签、备注和报告，便于后续追踪。", COLORS.gold],
    ["答辩评委", "从产品、架构、测试和部署多维度评估项目完整性。", COLORS.purple],
  ];
  users.forEach((u, i) => addInfoCard(slide, 70 + (i % 2) * 400, 220 + Math.floor(i / 2) * 164, 350, 132, u[0], u[1], u[2]));
  addPanel(slide, 880, 220, 330, 428, { fill: COLORS.navy2, stroke: "#284460", strokeWidth: 1 });
  addText(slide, "设计目标", { left: 908, top: 248, width: 160, height: 26, size: 17, bold: true, color: COLORS.teal });
  const goals = [["功能闭环", COLORS.tealSoft, COLORS.teal], ["数据可信", COLORS.cyanSoft, COLORS.blue], ["工程可交付", COLORS.goldSoft, COLORS.gold], ["演示可复现", COLORS.purpleSoft, COLORS.purple]];
  goals.forEach((g, i) => addChip(slide, g[0], 908, 304 + i * 74, 244, { fill: g[1], color: g[2], size: 16 }));
  addText(slide, "核心判断标准：不是“能查一只股票”，而是能把研究过程完整跑通。", {
    left: 908,
    top: 604,
    width: 252,
    height: 24,
    size: 12,
    color: "#D5E4F2",
    autoFit: "shrinkText",
  });
  addNote(slide, "这一页把用户和目标讲清楚。后面每个功能模块都服务于这些目标，所以不是简单堆功能，而是围绕研究流程组织系统。");
}

function slide4(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 4, "产品闭环总览", "系统形成“选股 -> 研究 -> 对比 -> 报告 -> 管理 -> 监控”的完整研究闭环。");
  const nodes = [
    ["选股", "行业、ROE、负债率、增长、因子评分", COLORS.blue],
    ["研究", "指标卡片、趋势图、AI 解读、结构化报告", COLORS.teal],
    ["对比", "年度切换、差值计算、雷达图、优劣标记", COLORS.gold],
    ["报告", "生成、保存快照、检索、导出", COLORS.purple],
    ["管理", "观察池、标签、备注、研究状态", COLORS.cyan],
    ["监控", "同步任务、日志、覆盖率、质量告警", COLORS.red],
  ];
  nodes.forEach((n, i) => {
    const x = 70 + i * 190;
    addFlowNode(slide, x, 248, 160, n[0], n[1], n[2], String(i + 1));
    if (i < nodes.length - 1) addConnector(slide, x + 160, 306, x + 185, 306);
  });
  addPanel(slide, 70, 468, 1140, 126, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "闭环价值", { left: 98, top: 492, width: 120, height: 26, size: 15, bold: true, color: COLORS.teal, face: FONT.mono });
  addText(slide, "研究不是一次性查询，而是可以被追踪、比较、保存和监控的持续过程。v2 的核心就是把这个过程产品化。", {
    left: 98,
    top: 532,
    width: 980,
    height: 34,
    size: 19,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });
  addNote(slide, "这是整份 PPT 的核心页。建议从左到右讲一遍闭环，让评委理解为什么这个项目比单页查询工具更完整。");
}

function slide5(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 5, "技术架构总览", "采用前后端分离架构，前端负责交互与可视化，后端负责业务、数据、缓存、权限和同步。", { dark: true, accent: COLORS.cyan });
  const layers = [
    ["浏览器 / 用户", "答辩演示、搜索、筛选、报告管理", COLORS.cyanSoft],
    ["Vue 3 前端", "Vite / Pinia / Element Plus / ECharts", COLORS.blueSoft],
    ["Spring Boot 3 API", "Controller / Service / Mapper / Provider", COLORS.tealSoft],
    ["数据与缓存", "MySQL 8 / Redis 7 / Flyway", COLORS.goldSoft],
    ["外部能力", "AKShare / AI Provider / Template fallback", COLORS.redSoft],
  ];
  layers.forEach((l, i) => {
    addPanel(slide, 90 + i * 26, 222 + i * 76, 610 - i * 52, 54, { fill: l[2], stroke: COLORS.transparent, strokeWidth: 0 });
    addText(slide, l[0], { left: 118 + i * 26, top: 236 + i * 76, width: 190, height: 22, size: 15, bold: true, color: COLORS.ink });
    addText(slide, l[1], { left: 318 + i * 26, top: 238 + i * 76, width: 330 - i * 45, height: 20, size: 11, color: COLORS.slate, autoFit: "shrinkText" });
  });
  addInfoCard(slide, 760, 226, 390, 112, "前端职责", "页面路由、状态管理、图表可视化、用户交互与演示体验。", COLORS.blue, { dark: true });
  addInfoCard(slide, 760, 362, 390, 112, "后端职责", "参数校验、业务编排、数据持久化、缓存降级、同步日志。", COLORS.teal, { dark: true });
  addInfoCard(slide, 760, 498, 390, 112, "交付职责", "Docker Compose 编排、Nginx 静态服务、Actuator 健康检查、GitHub Actions CI。", COLORS.gold, { dark: true });
  addNote(slide, "讲架构时不要只念技术栈。重点讲每层职责：前端解决交互和展示，后端解决业务和数据，部署层保证项目可以复现运行。");
}

async function slide6(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 6, "前端设计与交互实现", "前端以 Vue 3 组件化和 Pinia 状态管理组织复杂投研页面。");
  await addScreenshotCard(slide, 70, 218, 472, 344, "首页与入口", "首页负责搜索入口、平台定位和热门推荐。", ASSETS.homeCrop, "contain");
  addInfoCard(slide, 590, 218, 278, 150, "页面路由", "首页、登录、智能选股、个股详情、对比、搜索、报告中心、用户中心、系统状态。", COLORS.blue);
  addInfoCard(slide, 900, 218, 278, 150, "组件拆分", "StockCard、趋势面板、AI 面板、图表容器、工作区侧栏等。", COLORS.teal);
  addInfoCard(slide, 590, 410, 278, 150, "数据可视化", "ECharts 承载财务趋势图、雷达图和迷你走势图。", COLORS.gold);
  addInfoCard(slide, 900, 410, 278, 150, "构建优化", "Vite 构建、路由懒加载、manualChunks 拆分 Vue、Element、ECharts 和 vendor。", COLORS.purple);
  addNote(slide, "这一页强调前端不是静态页面。它有路由、状态、组件、图表和构建优化，能够承载多页面投研流程。");
}

function slide7(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 7, "后端业务与数据设计", "后端围绕股票、财报、行情、报告、用户行为和同步日志建立业务数据模型。");
  const tables = [
    ["t_stock_basic", "股票基础信息", COLORS.blue],
    ["t_financial_report", "年度财报指标", COLORS.teal],
    ["t_quote_snapshot", "行情快照", COLORS.gold],
    ["t_favorite", "观察池基础记录", COLORS.purple],
    ["t_research_note", "标签、备注、研究状态", COLORS.cyan],
    ["t_report_snapshot", "研究报告快照", COLORS.red],
    ["t_sync_job_log", "同步任务日志", COLORS.teal],
  ];
  tables.forEach((t, i) => {
    const x = 70 + (i % 3) * 270;
    const y = 218 + Math.floor(i / 3) * 96;
    addPanel(slide, x, y, 238, 70, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
    addShape(slide, "rect", x, y, 6, 70, t[2]);
    addText(slide, t[0], { left: x + 18, top: y + 16, width: 202, height: 20, size: 13, bold: true, color: COLORS.ink, face: FONT.mono, autoFit: "shrinkText" });
    addText(slide, t[1], { left: x + 18, top: y + 42, width: 202, height: 18, size: 11, color: COLORS.slate, autoFit: "shrinkText" });
  });
  addPanel(slide, 878, 218, 330, 352, { fill: COLORS.navy2, stroke: "#284460", strokeWidth: 1 });
  ["Controller 参数校验", "Service 业务逻辑", "Mapper 数据访问", "Provider 外部数据和 AI"].forEach((item, i) => {
    addFlowNode(slide, 916, 248 + i * 76, 254, item, i === 0 ? "路由与请求验证" : i === 1 ? "聚合业务规则" : i === 2 ? "MyBatis Plus 持久化" : "AKShare / AI fallback", [COLORS.blue, COLORS.teal, COLORS.gold, COLORS.cyan][i], String(i + 1));
  });
  addNote(slide, "这一页证明项目有真实业务模型。建议先讲核心数据表，再讲 Controller、Service、Mapper、Provider 的分层职责。");
}

function slide8(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 8, "核心功能一：智能选股与搜索", "智能选股页是研究链路的起点，帮助用户从大量 A 股标的中筛出候选池。");
  addPanel(slide, 70, 220, 540, 318, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "筛选条件", { left: 102, top: 248, width: 140, height: 24, size: 16, bold: true, color: COLORS.blue });
  const filters = ["行业", "ROE", "资产负债率", "营收同比", "净利同比", "因子评分", "关键词", "排序字段"];
  filters.forEach((f, i) => addChip(slide, f, 102 + (i % 4) * 116, 304 + Math.floor(i / 4) * 64, 92, { fill: [COLORS.blueSoft, COLORS.tealSoft, COLORS.goldSoft, COLORS.cyanSoft][i % 4], color: [COLORS.blue, COLORS.teal, COLORS.gold, COLORS.cyan][i % 4] }));
  addText(slide, "对应接口：GET /api/stock/screener", { left: 102, top: 468, width: 430, height: 24, size: 16, bold: true, color: COLORS.ink, face: FONT.mono, autoFit: "shrinkText" });
  addInfoCard(slide, 668, 220, 250, 150, "组合筛选", "支持多维度条件叠加，形成研究候选池。", COLORS.blue);
  addInfoCard(slide, 948, 220, 250, 150, "统一分页", "查询结果以统一分页结构返回，便于列表复用。", COLORS.teal);
  addInfoCard(slide, 668, 406, 250, 150, "质量提示", "因子评分和数据缺失提示，减少误读风险。", COLORS.gold);
  addInfoCard(slide, 948, 406, 250, 150, "后续承接", "点击候选标的进入个股研究工作台。", COLORS.purple);
  addNote(slide, "讲智能选股时强调它是研究链路的起点，不是最终投资建议。它的价值是帮用户从大量标的中形成候选池。");
}

async function slide9(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 9, "核心功能二：个股研究工作台", "个股详情页把基础信息、财务指标、趋势图、AI 解读和报告生成集中在一个工作台。");
  await addImage(slide, ASSETS.detail, 70, 210, 710, 398, "cover", "roundRect");
  const tags = [
    ["指标卡片", "营收、净利润、ROE、负债率、毛利率", COLORS.blue],
    ["趋势图", "可切换营收、利润、ROE、负债率", COLORS.teal],
    ["AI 解读", "外部 Provider + 模板 fallback", COLORS.gold],
    ["报告生成", "结构化报告并保存快照", COLORS.purple],
  ];
  tags.forEach((t, i) => addInfoCard(slide, 824, 218 + i * 96, 340, 76, t[0], t[1], t[2], { bodySize: 11 }));
  addNote(slide, "这是现场演示最重要的页面。建议讲它如何承接智能选股：先看基础指标，再看趋势，再看 AI 解读，最后形成报告。");
}

async function slide10(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 10, "核心功能三：对比分析与报告中心", "系统不仅能研究单股，还支持横向比较和结论沉淀。");
  await addScreenshotCard(slide, 70, 220, 520, 342, "财务对比", "双股对比、年度切换、指标差值、雷达图和 AI 三段式结论。", ASSETS.compare, "cover");
  addPanel(slide, 642, 220, 538, 342, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "研究报告中心", { left: 674, top: 250, width: 220, height: 28, size: 18, bold: true, color: COLORS.ink });
  const reportItems = [
    ["生成报告", "按股票代码和年度生成结构化报告。", COLORS.blue],
    ["保存快照", "报告结论进入 t_report_snapshot。", COLORS.teal],
    ["检索分页", "按代码、名称和摘要内容检索。", COLORS.gold],
    ["导出交付", "Markdown 与打印友好 HTML。", COLORS.purple],
  ];
  reportItems.forEach((r, i) => addInfoCard(slide, 674 + (i % 2) * 240, 312 + Math.floor(i / 2) * 110, 210, 86, r[0], r[1], r[2], { bodySize: 10 }));
  addNote(slide, "这一页重点讲结论沉淀。对比分析让研究有横向参照，报告中心让研究结果能保存、检索和导出。");
}

function slide11(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 11, "用户中心与系统状态", "项目不仅做业务功能，也考虑长期使用中的个人研究空间与系统运维可见性。");
  addPanel(slide, 70, 218, 520, 374, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "研究空间", { left: 102, top: 250, width: 140, height: 28, size: 18, bold: true, color: COLORS.blue });
  ["观察池管理", "标签与备注", "研究状态", "搜索历史", "报告快照"].forEach((item, i) => addChip(slide, item, 102 + (i % 2) * 178, 318 + Math.floor(i / 2) * 74, 142, { fill: i % 2 === 0 ? COLORS.blueSoft : COLORS.tealSoft, color: i % 2 === 0 ? COLORS.blue : COLORS.teal }));
  addPanel(slide, 660, 218, 520, 374, { fill: COLORS.navy2, stroke: "#284460", strokeWidth: 1 });
  addText(slide, "系统状态页", { left: 692, top: 250, width: 160, height: 28, size: 18, bold: true, color: COLORS.teal });
  const stats = ["warmup 状态", "股票基础信息同步", "行情同步", "财报同步", "最近日志", "覆盖率与质量告警"];
  stats.forEach((item, i) => addChip(slide, item, 692 + (i % 2) * 200, 318 + Math.floor(i / 2) * 74, 166, { fill: "#102C44", color: "#D7E7F7", stroke: "#284460", strokeWidth: 1 }));
  addText(slide, "管理员入口：/admin/system", { left: 692, top: 548, width: 260, height: 22, size: 14, bold: true, color: COLORS.gold, face: FONT.mono });
  addNote(slide, "这一页是区别普通课程项目的亮点。用户中心体现长期使用，系统状态页体现可运维性和真实运行意识。");
}

function slide12(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 12, "工程化与可靠性设计", "项目从开发、测试、构建到部署都有完整工程链路。", { dark: true, accent: COLORS.teal });
  const items = [
    ["测试体系", "Vitest、Vue Test Utils、fast-check、JUnit 5、Controller 集成测试、Jacoco。", COLORS.blue],
    ["CI 自动验证", "GitHub Actions 固定执行前端单测、构建、后端测试和 Compose 配置验证。", COLORS.teal],
    ["缓存降级", "Redis 缓存股票基础信息、财报和行情，失败时回退数据库或模板分析。", COLORS.gold],
    ["数据迁移", "Flyway 管理表结构、演示数据和数据库版本演进。", COLORS.purple],
    ["安全控制", "JWT 认证、BCrypt 密码加密、管理员权限和 CORS 配置。", COLORS.red],
    ["健康检查", "Actuator 与系统状态页展示服务、同步任务和数据质量。", COLORS.cyan],
  ];
  items.forEach((it, i) => addInfoCard(slide, 70 + (i % 3) * 382, 226 + Math.floor(i / 3) * 178, 340, 138, it[0], it[1], it[2], { dark: true, bodySize: 12 }));
  addText(slide, "答辩表达重点：这些能力共同证明项目不是只追求页面效果，而是具备交付意识。", { left: 70, top: 612, width: 980, height: 26, size: 14, color: "#C6D8EA", autoFit: "shrinkText" });
  addNote(slide, "这页建议重点展开缓存降级、CI 和 Flyway。它们能证明项目不是临时 Demo，而是按可交付系统来设计的。");
}

function slide13(presentation) {
  const slide = presentation.slides.add();
  addHeader(slide, 13, "部署方案与现场演示路径", "系统支持本地开发和 Docker Compose 部署，适合答辩现场快速复现。");
  addPanel(slide, 70, 218, 500, 384, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "Docker Compose 拓扑", { left: 102, top: 246, width: 230, height: 28, size: 17, bold: true, color: COLORS.ink });
  const services = [
    ["frontend / Nginx", "8088", COLORS.blue],
    ["backend / Spring Boot", "8080", COLORS.teal],
    ["mysql / MySQL 8", "3306", COLORS.gold],
    ["redis / Redis 7", "6379", COLORS.purple],
  ];
  services.forEach((s, i) => {
    addPanel(slide, 102, 300 + i * 62, 396, 44, { fill: i % 2 === 0 ? COLORS.blueSoft : COLORS.tealSoft, stroke: COLORS.transparent, strokeWidth: 0 });
    addText(slide, s[0], { left: 124, top: 312 + i * 62, width: 260, height: 18, size: 13, bold: true, color: COLORS.ink });
    addText(slide, s[1], { left: 422, top: 312 + i * 62, width: 52, height: 18, size: 12, bold: true, color: s[2], face: FONT.mono, align: "right" });
  });
  addPanel(slide, 620, 218, 560, 384, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "现场演示顺序", { left: 652, top: 246, width: 220, height: 28, size: 17, bold: true, color: COLORS.ink });
  ["首页定位", "智能选股", "个股详情", "双股对比", "保存并检索报告", "系统状态页"].forEach((step, i) => {
    addCircleIcon(slide, 652, 296 + i * 46, String(i + 1), [COLORS.blue, COLORS.teal, COLORS.gold, COLORS.purple, COLORS.cyan, COLORS.red][i]);
    addText(slide, step, { left: 716, top: 306 + i * 46, width: 300, height: 20, size: 14, bold: true, color: COLORS.ink });
  });
  addText(slide, "常用地址：localhost:8088 / actuator/health / doc.html", { left: 652, top: 566, width: 460, height: 22, size: 13, color: COLORS.slate, face: FONT.mono, autoFit: "shrinkText" });
  addNote(slide, "这页可以作为你切到浏览器演示前的过渡页。按右侧顺序演示，既覆盖核心业务，也能展示系统可运维性。");
}

function slide14(presentation) {
  const slide = presentation.slides.add();
  slide.background.fill = COLORS.navy;
  addShape(slide, "ellipse", 780, -120, 520, 520, "#122D49");
  addShape(slide, "ellipse", -120, 520, 330, 330, "#132238");
  addText(slide, "总结、边界与展望", { left: 70, top: 88, width: 560, height: 54, size: 34, bold: true, color: COLORS.white });
  addText(slide, "金融投研助手 v2 完成了从产品闭环到工程交付的全栈实践。", { left: 72, top: 152, width: 760, height: 28, size: 17, color: "#D7E7F7" });
  addInfoCard(slide, 70, 238, 340, 174, "产品完整", "覆盖选股、研究、对比、报告、观察池和系统监控。", COLORS.blue, { dark: true });
  addInfoCard(slide, 470, 238, 340, 174, "技术完整", "Vue 3 + Spring Boot 3 + MySQL + Redis + Docker Compose。", COLORS.teal, { dark: true });
  addInfoCard(slide, 870, 238, 340, 174, "工程完整", "测试、CI、Flyway、缓存降级、健康检查和可配置 AI Provider。", COLORS.gold, { dark: true });
  addPanel(slide, 70, 462, 548, 110, { fill: "#111C2E", stroke: "#284460", strokeWidth: 1 });
  addText(slide, "当前边界", { left: 98, top: 488, width: 140, height: 24, size: 15, bold: true, color: COLORS.gold });
  addText(slide, "聚焦 A 股 6 位代码；真实模式依赖 AKShare；外部 AI 模型需要配置 Key。", { left: 98, top: 524, width: 480, height: 24, size: 13, color: "#D7E7F7", autoFit: "shrinkText" });
  addPanel(slide, 662, 462, 548, 110, { fill: "#111C2E", stroke: "#284460", strokeWidth: 1 });
  addText(slide, "后续扩展", { left: 690, top: 488, width: 140, height: 24, size: 15, bold: true, color: COLORS.teal });
  addText(slide, "估值模型、行业对比、因子库扩展、实时行情推送、投资组合和协作功能。", { left: 690, top: 524, width: 480, height: 24, size: 13, color: "#D7E7F7", autoFit: "shrinkText" });
  addText(slide, "感谢聆听，欢迎提问", { left: 70, top: 624, width: 360, height: 32, size: 24, bold: true, color: COLORS.white });
  addFooter(slide, 14, true);
  addNote(slide, "最后用三句话收束：产品完整、技术完整、工程完整。然后主动说明边界和扩展方向，表示项目有清晰的迭代空间。");
}

async function createDeck() {
  await ensureDirs();
  const presentation = Presentation.create({ slideSize: { width: W, height: H } });
  await slide1(presentation);
  slide2(presentation);
  slide3(presentation);
  slide4(presentation);
  slide5(presentation);
  await slide6(presentation);
  slide7(presentation);
  slide8(presentation);
  await slide9(presentation);
  await slide10(presentation);
  slide11(presentation);
  slide12(presentation);
  slide13(presentation);
  slide14(presentation);
  return presentation;
}

async function saveBlobToFile(blob, filePath) {
  const bytes = new Uint8Array(await blob.arrayBuffer());
  await fs.writeFile(filePath, bytes);
}

async function exportDeck(presentation) {
  for (let index = 0; index < presentation.slides.items.length; index += 1) {
    const slide = presentation.slides.items[index];
    const preview = await presentation.export({ slide, format: "png", scale: 1 });
    await saveBlobToFile(preview, path.join(PREVIEW_DIR, `slide-${String(index + 1).padStart(2, "0")}.png`));
  }
  const pptx = await PresentationFile.exportPptx(presentation);
  const pptxPath = path.join(DECK_DIR, "output.pptx");
  await pptx.save(pptxPath);
  return pptxPath;
}

const deck = await createDeck();
const pptxPath = await exportDeck(deck);
console.log(pptxPath);
