import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { Presentation, PresentationFile } from "@oai/artifact-tool";

const W = 1280;
const H = 720;

const COLORS = {
  navy: "#07111E",
  navySoft: "#0E2138",
  ink: "#122033",
  slate: "#41556B",
  border: "#D7E0EA",
  bg: "#F4F7FA",
  white: "#FFFFFF",
  teal: "#10B981",
  cyan: "#38BDF8",
  blue: "#3468F6",
  gold: "#F59E0B",
  coral: "#F97316",
  rose: "#EF4444",
  mint: "#DFF7EE",
  sky: "#DFF2FF",
  amber: "#FFF3D6",
  lavender: "#EEF2FF",
  shadow: "#08111F14",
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
const OUT_DIR = DECK_DIR;
const SCRATCH_DIR = path.join(PROJECT_DIR, "tmp", "slides", "financial-defense-deck");
const PREVIEW_DIR = path.join(SCRATCH_DIR, "preview");
const REF_DIR = path.join(SCRATCH_DIR, "reference-images");

const REF = {
  home: path.join(REF_DIR, "home-showcase.png"),
  homeCrop: path.join(REF_DIR, "home-showcase-crop.png"),
  detail: path.join(REF_DIR, "detail-workbench.png"),
  login: path.join(REF_DIR, "login-screen.png"),
};

const SOURCES = [
  "README.md",
  "docs/demo-outline.md",
  "docs/architecture.md",
  "docs/deployment.md",
  "docs/delivery-scope.md",
  "src/router/index.js",
];

async function ensureDirs() {
  await fs.mkdir(OUT_DIR, { recursive: true });
  await fs.mkdir(SCRATCH_DIR, { recursive: true });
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

function applyText(box, text, options = {}) {
  box.text = text;
  box.text.fontSize = options.size ?? 20;
  box.text.bold = Boolean(options.bold);
  box.text.color = options.color ?? COLORS.ink;
  box.text.typeface = options.face ?? FONT.body;
  box.text.alignment = options.align ?? "left";
  box.text.verticalAlignment = options.valign ?? "top";
  box.text.insets = options.insets ?? { left: 0, right: 0, top: 0, bottom: 0 };
  if (options.autoFit) {
    box.text.autoFit = options.autoFit;
  }
}

function addText(slide, text, options = {}) {
  const box = addShape(
    slide,
    options.geometry ?? "rect",
    options.left ?? 0,
    options.top ?? 0,
    options.width ?? 100,
    options.height ?? 30,
    options.fill ?? COLORS.transparent,
    options.stroke ?? COLORS.transparent,
    options.strokeWidth ?? 0,
  );
  applyText(box, text, options);
  return box;
}

function addPanel(slide, left, top, width, height, options = {}) {
  return addShape(
    slide,
    options.geometry ?? "roundRect",
    left,
    top,
    width,
    height,
    options.fill ?? COLORS.white,
    options.stroke ?? COLORS.border,
    options.strokeWidth ?? 1,
  );
}

function addChip(slide, text, left, top, width, fill, textColor, border = COLORS.transparent) {
  addPanel(slide, left, top, width, 34, {
    geometry: "roundRect",
    fill,
    stroke: border,
    strokeWidth: border === COLORS.transparent ? 0 : 1,
  });
  addText(slide, text, {
    left,
    top: top + 4,
    width,
    height: 24,
    size: 13,
    bold: true,
    color: textColor,
    face: FONT.body,
    align: "center",
    valign: "middle",
  });
}

function addContentHeader(slide, pageNo, title, subtitle, accent = COLORS.blue, dark = false) {
  const base = dark ? COLORS.white : COLORS.ink;
  const muted = dark ? "#DBEAFE" : COLORS.slate;
  slide.background.fill = dark ? COLORS.navy : COLORS.bg;
  addText(slide, "金融投研助手 v2", {
    left: 60,
    top: 28,
    width: 240,
    height: 22,
    size: 12,
    bold: true,
    color: accent,
    face: FONT.mono,
  });
  addText(slide, `0${pageNo}`, {
    left: 1160,
    top: 26,
    width: 60,
    height: 24,
    size: 13,
    bold: true,
    color: accent,
    face: FONT.mono,
    align: "right",
  });
  addShape(slide, "rect", 60, 60, 1160, 2, dark ? "#1E3657" : "#D6E1EE");
  addText(slide, title, {
    left: 60,
    top: 88,
    width: 760,
    height: 56,
    size: 28,
    bold: true,
    color: base,
    face: FONT.title,
  });
  addText(slide, subtitle, {
    left: 60,
    top: 140,
    width: 860,
    height: 44,
    size: 15,
    color: muted,
    face: FONT.body,
    autoFit: "shrinkText",
  });
}

function addNote(slide, text) {
  slide.speakerNotes.setText(`${text}\n\n资料来源：\n${SOURCES.map((item) => `- ${item}`).join("\n")}`);
}

async function addImage(slide, imagePath, left, top, width, height, fit = "contain", geometry = "roundRect") {
  const image = slide.images.add({
    blob: await readImageBlob(imagePath),
    fit,
    alt: path.basename(imagePath),
  });
  image.position = { left, top, width, height };
  if (geometry) {
    image.geometry = geometry;
  }
  return image;
}

async function addScreenshotCard(slide, config) {
  const { title, caption, imagePath, left, top, width, height, fit = "contain" } = config;
  addPanel(slide, left, top, width, height, {
    fill: COLORS.white,
    stroke: COLORS.border,
    strokeWidth: 1,
  });
  addText(slide, title, {
    left: left + 18,
    top: top + 14,
    width: width - 36,
    height: 24,
    size: 14,
    bold: true,
    color: COLORS.ink,
  });
  addText(slide, caption, {
    left: left + 18,
    top: top + 38,
    width: width - 36,
    height: 22,
    size: 11,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
  await addImage(slide, imagePath, left + 14, top + 70, width - 28, height - 84, fit, "rect");
}

function addInfoCard(slide, left, top, width, height, title, body, accent, dark = false) {
  addPanel(slide, left, top, width, height, {
    fill: dark ? "#10243A" : COLORS.white,
    stroke: dark ? "#24415F" : COLORS.border,
    strokeWidth: 1,
  });
  addShape(slide, "rect", left, top, 7, height, accent);
  addText(slide, title, {
    left: left + 20,
    top: top + 18,
    width: width - 36,
    height: 24,
    size: 16,
    bold: true,
    color: dark ? COLORS.white : COLORS.ink,
  });
  addText(slide, body, {
    left: left + 20,
    top: top + 52,
    width: width - 34,
    height: height - 68,
    size: 13,
    color: dark ? "#D7E7F7" : COLORS.slate,
    autoFit: "shrinkText",
    insets: { left: 0, right: 0, top: 0, bottom: 0 },
  });
}

function addModuleCard(slide, left, top, width, height, title, body, accentFill) {
  addPanel(slide, left, top, width, height, {
    fill: COLORS.white,
    stroke: COLORS.border,
    strokeWidth: 1,
  });
  addPanel(slide, left + 18, top + 18, 54, 30, {
    geometry: "roundRect",
    fill: accentFill,
    stroke: COLORS.transparent,
    strokeWidth: 0,
  });
  addText(slide, title, {
    left: left + 18,
    top: top + 56,
    width: width - 36,
    height: 24,
    size: 16,
    bold: true,
    color: COLORS.ink,
  });
  addText(slide, body, {
    left: left + 18,
    top: top + 88,
    width: width - 36,
    height: height - 106,
    size: 12,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
}

function addStage(slide, left, top, width, height, title, body, accent) {
  addPanel(slide, left, top, width, height, {
    fill: COLORS.white,
    stroke: COLORS.border,
    strokeWidth: 1,
  });
  addShape(slide, "ellipse", left + 18, top + 18, 18, 18, accent);
  addText(slide, title, {
    left: left + 50,
    top: top + 14,
    width: width - 68,
    height: 24,
    size: 14,
    bold: true,
    color: COLORS.ink,
  });
  addText(slide, body, {
    left: left + 18,
    top: top + 48,
    width: width - 36,
    height: height - 60,
    size: 11,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
}

function addTimelineStep(slide, idx, left, top, width, title, body, accent) {
  addShape(slide, "ellipse", left, top + 6, 28, 28, accent);
  addText(slide, String(idx), {
    left,
    top: top + 9,
    width: 28,
    height: 20,
    size: 11,
    bold: true,
    color: COLORS.white,
    align: "center",
    valign: "middle",
  });
  addText(slide, title, {
    left: left + 44,
    top,
    width: 260,
    height: 22,
    size: 14,
    bold: true,
    color: COLORS.ink,
  });
  addText(slide, body, {
    left: left + 44,
    top: top + 24,
    width,
    height: 34,
    size: 11,
    color: COLORS.slate,
    autoFit: "shrinkText",
  });
}

async function slide1(presentation) {
  const slide = presentation.slides.add();
  slide.background.fill = COLORS.navy;

  addShape(slide, "ellipse", 780, -120, 520, 520, "#143053");
  addShape(slide, "ellipse", 1020, 500, 280, 280, "#0D3550");
  addShape(slide, "ellipse", -120, 520, 300, 300, "#0F2544");

  addChip(slide, "项目展示 / 示例 / 答辩", 70, 72, 176, COLORS.mint, COLORS.teal);
  addText(slide, "金融投研助手 v2", {
    left: 70,
    top: 128,
    width: 520,
    height: 60,
    size: 30,
    bold: true,
    color: COLORS.white,
    face: FONT.title,
  });
  addText(slide, "面向 A 股研究场景的前后端一体化投研平台", {
    left: 70,
    top: 194,
    width: 520,
    height: 32,
    size: 18,
    color: "#D2E5F9",
    face: FONT.body,
  });
  addText(slide, "从智能选股、个股研究、双股对比，到研究报告沉淀与系统状态监控，形成完整研究闭环。", {
    left: 70,
    top: 250,
    width: 550,
    height: 74,
    size: 15,
    color: "#AEC9E8",
    autoFit: "shrinkText",
  });

  addChip(slide, "真实数据链路", 70, 354, 128, COLORS.sky, COLORS.blue);
  addChip(slide, "AI 分析与 fallback", 210, 354, 156, COLORS.lavender, COLORS.blue);
  addChip(slide, "Docker 可部署", 378, 354, 128, COLORS.amber, COLORS.coral);

  addPanel(slide, 70, 418, 560, 178, {
    fill: "#0F1C2E",
    stroke: "#1B3653",
    strokeWidth: 1,
  });
  addText(slide, "答辩关键词", {
    left: 94,
    top: 440,
    width: 120,
    height: 24,
    size: 13,
    bold: true,
    color: COLORS.cyan,
    face: FONT.mono,
  });
  addText(
    slide,
    "1. 产品闭环：选股 -> 研究 -> 报告 -> 观察池 -> 系统监控\n2. 工程闭环：测试、构建、迁移、缓存降级、CI、烟测\n3. 交付闭环：本地开发、Docker 部署、管理员状态页、示例页面",
    {
      left: 94,
      top: 476,
      width: 500,
      height: 92,
      size: 14,
      color: "#EAF4FF",
      autoFit: "shrinkText",
    },
  );

  addPanel(slide, 708, 86, 504, 560, {
    fill: "#0D1828",
    stroke: "#26405B",
    strokeWidth: 1,
  });
  await addImage(slide, REF.home, 724, 102, 472, 438, "contain", "rect");
  addInfoCard(
    slide,
    744,
    548,
    448,
    76,
    "首页示例",
    "展示产品入口、搜索入口与热门推荐，适合答辩开场快速说明系统面向的真实使用场景。",
    COLORS.teal,
    true,
  );

  addNote(
    slide,
    "开场先说明项目定位：这不是交易系统，而是投研工作流平台。重点强调 v2 的闭环能力和可交付能力，再顺势带入后面的架构与页面展示。",
  );
}

function slide2(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 2, "项目定位与要解决的问题", "答辩时先说“为什么做”，再说“做成了什么”。");

  addInfoCard(slide, 60, 220, 360, 176, "痛点 01：信息分散", "股票筛选、财报查看、研究记录通常散落在多个工具里，切换成本高，分析过程难沉淀。", COLORS.blue);
  addInfoCard(slide, 460, 220, 360, 176, "痛点 02：研究链路割裂", "从发现标的到形成结论，经常停留在单页查询，缺少对比、报告、观察池和系统状态联动。", COLORS.teal);
  addInfoCard(slide, 860, 220, 360, 176, "痛点 03：课程项目常止于 UI", "很多作品只能演示界面，缺少真实数据、接口分页、缓存策略、部署脚本与验收路径。", COLORS.coral);

  addPanel(slide, 60, 436, 1160, 196, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "项目目标", {
    left: 84,
    top: 460,
    width: 120,
    height: 24,
    size: 14,
    bold: true,
    color: COLORS.blue,
    face: FONT.mono,
  });
  addText(
    slide,
    "围绕 A 股研究场景，完成“搜索/选股 -> 个股研究 -> 双股对比 -> 报告生成 -> 观察池沉淀 -> 系统状态监控”的完整闭环，并让前后端、数据库、缓存、部署与测试共同支撑答辩演示。",
    {
      left: 84,
      top: 500,
      width: 732,
      height: 88,
      size: 18,
      bold: true,
      color: COLORS.ink,
      autoFit: "shrinkText",
    },
  );
  addInfoCard(slide, 856, 458, 164, 144, "版本升级", "从可运行 v1 升级为更完整的 v2。", COLORS.gold);
  addInfoCard(slide, 1036, 458, 164, 144, "答辩价值", "同时回答产品、工程与交付三个维度。", COLORS.teal);

  addNote(
    slide,
    "这一页建议用三句话讲：第一，现有投研流程碎片化；第二，课程项目容易停在界面层；第三，本项目的目标是把产品闭环和工程闭环一起补上。",
  );
}

function slide3(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 3, "产品闭环：从发现标的到沉淀结论", "v2 的重点不是单一页面，而是完整研究链路。");

  const stages = [
    ["搜索 / 首页", "从首页进入，支持搜索入口与热门股票推荐。"],
    ["智能选股", "按行业、ROE、资产负债率、增长指标等组合筛选。"],
    ["个股研究", "查看指标卡、趋势图、AI 解读和结构化研究内容。"],
    ["双股对比", "切换年度，对比指标差值并给出 AI 三段式结论。"],
    ["研究报告", "生成、保存快照、检索，并导出 Markdown/HTML。"],
    ["观察池 / 系统状态", "沉淀收藏、备注、历史记录，同时查看同步任务与质量告警。"],
  ];
  const accents = [COLORS.blue, COLORS.teal, COLORS.gold, COLORS.coral, COLORS.cyan, "#7C3AED"];

  stages.forEach((item, index) => {
    addStage(slide, 60 + index * 192, 250, 172, 168, item[0], item[1], accents[index]);
    if (index < stages.length - 1) {
      addShape(slide, "rightArrow", 226 + index * 192, 314, 22, 20, "#C7D6E6");
    }
  });

  addPanel(slide, 60, 470, 1160, 150, {
    fill: COLORS.white,
    stroke: COLORS.border,
    strokeWidth: 1,
  });
  addText(slide, "闭环结论", {
    left: 86,
    top: 494,
    width: 100,
    height: 24,
    size: 14,
    bold: true,
    color: COLORS.blue,
    face: FONT.mono,
  });
  addText(
    slide,
    "项目已不再是“单页看财报”的演示稿，而是覆盖发现、分析、比较、沉淀、监控和交付的课程级投研系统。",
    {
      left: 86,
      top: 532,
      width: 740,
      height: 54,
      size: 20,
      bold: true,
      color: COLORS.ink,
      autoFit: "shrinkText",
    },
  );
  addInfoCard(slide, 872, 492, 152, 104, "页面覆盖", "Home / Screener / Detail / Compare / Reports / User / System", COLORS.teal);
  addInfoCard(slide, 1040, 492, 152, 104, "业务亮点", "真实数据、AI fallback、快照导出、同步日志", COLORS.gold);

  addNote(
    slide,
    "建议把这一页当作产品总览，用流程图带评委快速建立整体认知，然后告诉他们后面会从架构、功能和演示路线三个角度展开。",
  );
}

function slide4(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 4, "系统架构：前后端一体化 + 数据同步链路", "架构说明既要讲模块，也要讲关键设计取舍。", COLORS.cyan, true);

  addPanel(slide, 60, 208, 620, 438, {
    fill: "#0F1B2C",
    stroke: "#26405B",
    strokeWidth: 1,
  });
  const layers = [
    ["用户 / 答辩评委", 92, 246, 556, 56, "#DFF2FF", COLORS.navy],
    ["Vue 3 + Vite + Pinia 前端", 120, 324, 500, 64, "#E8F1FF", COLORS.ink],
    ["Spring Boot 3 API", 150, 418, 440, 64, "#DFF7EE", COLORS.ink],
    ["MySQL 8 + Redis 7", 180, 512, 380, 60, "#FFF3D6", COLORS.ink],
    ["AKShare 数据源 / 同步任务日志", 206, 596, 328, 52, "#FFE9D8", COLORS.ink],
  ];
  layers.forEach((item, index) => {
    addPanel(slide, item[1], item[2], item[3], item[4], {
      fill: item[5],
      stroke: COLORS.transparent,
      strokeWidth: 0,
    });
    addText(slide, item[0], {
      left: item[1] + 20,
      top: item[2] + 16,
      width: item[3] - 40,
      height: 26,
      size: index === 0 ? 16 : 18,
      bold: true,
      color: item[6],
      align: "center",
      valign: "middle",
      autoFit: "shrinkText",
    });
    if (index < layers.length - 1) {
      addShape(slide, "downArrow", 354, item[2] + item[4] + 8, 32, 26, "#31577C");
    }
  });

  addInfoCard(slide, 724, 220, 496, 92, "设计点 01", "后端作为收藏、历史与系统状态的真实来源，前端只负责展示和交互。", COLORS.blue, true);
  addInfoCard(slide, 724, 332, 496, 92, "设计点 02", "Redis 作为缓存层，失效时接口能够降级回源，保证核心查询可用。", COLORS.teal, true);
  addInfoCard(slide, 724, 444, 496, 92, "设计点 03", "真实模式下，财务趋势缺失时按需触发 AKShare 拉取并落库。", COLORS.gold, true);
  addInfoCard(slide, 724, 556, 496, 92, "设计点 04", "AI Provider 提供模板 fallback，外部模型可通过配置接入，失败不阻断主流程。", COLORS.coral, true);

  addNote(
    slide,
    "这里重点讲四个关键词：前后端分工、缓存降级、按需补齐、AI fallback。这样评委会更容易理解这个项目不是简单地把 API 接上去，而是考虑了真实运行场景。",
  );
}

function slide5(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 5, "核心功能矩阵", "这页适合把功能点讲全，后面再用页面示例做补充。");

  const cards = [
    ["智能选股", "支持行业、ROE、资产负债率、营收同比、净利同比、综合因子评分与排序组合筛选。", COLORS.sky],
    ["个股研究工作台", "提供指标卡片、趋势图切换、AI 解读、结构化研究报告与数据质量提示。", COLORS.mint],
    ["双股对比分析", "支持年度切换、核心指标差值、优劣标记和 AI 三段式结论。", COLORS.amber],
    ["研究报告中心", "生成报告、保存快照、按代码/名称/摘要检索，并导出 Markdown/HTML。", COLORS.lavender],
    ["用户中心 / 观察池", "沉淀收藏、备注、标签与研究状态，并显示分页历史与报告快照。", "#FDECEC"],
    ["系统状态页", "展示 warmup、股票基础信息、行情、财报同步任务、最近日志和质量告警。", "#E7F3FF"],
  ];

  cards.forEach((item, index) => {
    const col = index % 3;
    const row = Math.floor(index / 3);
    addModuleCard(slide, 60 + col * 390, 220 + row * 190, 360, 166, item[0], item[1], item[2]);
  });

  addText(slide, "这些能力分别对应仓库中的 ScreenerView、DetailView、CompareView、ReportCenterView、UserCenterView、SystemStatusView 等页面。", {
    left: 60,
    top: 620,
    width: 1160,
    height: 30,
    size: 13,
    color: COLORS.slate,
    face: FONT.body,
    autoFit: "shrinkText",
  });

  addNote(
    slide,
    "讲功能时不要逐字念。建议按“发现标的、深入研究、形成结论、沉淀结果、查看系统状态”这条逻辑线来串起来。",
  );
}

async function slide6(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 6, "界面示例：从首页入口到研究工作台", "用真实页面截图支撑答辩，不只讲文档。");

  await addScreenshotCard(slide, {
    title: "首页入口",
    caption: "关键词搜索 + 热门推荐，适合做演示开场。",
    imagePath: REF.homeCrop,
    left: 60,
    top: 212,
    width: 420,
    height: 212,
    fit: "cover",
  });
  await addScreenshotCard(slide, {
    title: "登录页",
    caption: "支持登录 / 注册切换，衔接收藏、历史与管理员状态页。",
    imagePath: REF.login,
    left: 60,
    top: 446,
    width: 420,
    height: 212,
    fit: "cover",
  });
  await addScreenshotCard(slide, {
    title: "个股研究工作台",
    caption: "年度切换、趋势图、关键指标、AI 解读、数据明细都在同一页完成。",
    imagePath: REF.detail,
    left: 520,
    top: 212,
    width: 700,
    height: 446,
    fit: "cover",
  });

  addNote(
    slide,
    "这一页建议边指截图边讲：首页解决入口问题，登录页承接用户体系，详情页体现研究深度。截图越具体，评委越容易相信这是已经做出来的项目。",
  );
}

function slide7(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 7, "现场演示顺序", "按照仓库中的答辩提纲组织演示，节奏会更清晰。");

  addPanel(slide, 60, 212, 520, 452, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "推荐的答辩演示路径", {
    left: 84,
    top: 234,
    width: 220,
    height: 24,
    size: 15,
    bold: true,
    color: COLORS.blue,
  });
  const steps = [
    ["首页", "展示平台定位、搜索入口与热门推荐。"],
    ["智能选股", "输入筛选条件，拿到候选池。"],
    ["个股详情", "展示趋势图、指标卡和 AI 解读。"],
    ["研究报告", "生成报告、保存快照并导出。"],
    ["双股对比", "切换年度，讲差值与 AI 结论。"],
    ["研究空间", "展示观察池、历史记录与报告快照。"],
    ["系统状态", "展示同步任务状态、日志和质量提示。"],
  ];
  steps.forEach((item, index) => {
    addTimelineStep(slide, index + 1, 92, 274 + index * 52, 410, item[0], item[1], [COLORS.blue, COLORS.teal, COLORS.gold, COLORS.coral, COLORS.cyan, "#8B5CF6", "#0EA5A5"][index]);
    if (index < steps.length - 1) {
      addShape(slide, "rect", 105, 310 + index * 52, 3, 22, "#C7D6E6");
    }
  });

  addInfoCard(slide, 620, 212, 600, 130, "答辩技巧", "每一步都不要只说“我做了什么”，而要补一句“这一步证明了什么”。例如系统状态页证明项目考虑了真实运行与可运维性。", COLORS.teal);
  addInfoCard(slide, 620, 362, 600, 130, "现场建议", "优先演示详情页与系统状态页，这两页最能同时体现产品深度和工程深度。报告中心和观察池则用来证明结果可以沉淀。", COLORS.gold);
  addInfoCard(slide, 620, 512, 600, 130, "时间控制", "如果答辩时间紧，演示顺序可以压缩为：首页 -> 智能选股 -> 个股详情 -> 研究报告 -> 系统状态。", COLORS.coral);

  addNote(
    slide,
    "这里相当于给你一张现场脚本卡。答辩时照着这条顺序走，既能覆盖主要能力，也不会因为页面太多而失去节奏。",
  );
}

function slide8(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 8, "工程亮点：不是只有页面，更有稳定交付能力", "这页帮助你回答“项目为什么不仅仅是个前端作业”。", COLORS.blue, true);

  const items = [
    ["统一分页", "PageResult<T> 统一后端分页返回，前端页面复用一致的数据结构。", COLORS.blue],
    ["缓存降级", "Redis 失效时接口回源，保证查询链路不被缓存故障阻断。", COLORS.teal],
    ["按需补齐", "真实模式缺失财务趋势时，后端同步等待 AKShare 拉取并落库。", COLORS.gold],
    ["AI 策略", "保留模板分析 fallback，同时允许配置外部 DeepSeek Provider。", COLORS.coral],
    ["系统状态 DTO", "系统状态页不直接依赖 actuator 原始结构，而是读取后端专用 DTO。", COLORS.cyan],
    ["CI / 部署", "GitHub Actions 固定跑前端测试、构建、后端测试和 Compose 校验。", "#7C3AED"],
  ];

  items.forEach((item, index) => {
    const col = index % 3;
    const row = Math.floor(index / 3);
    addInfoCard(slide, 60 + col * 390, 228 + row * 180, 360, 150, item[0], item[1], item[2], true);
  });

  addText(slide, "这些点都来自当前仓库文档与代码结构，不是答辩时临时补充的描述。", {
    left: 60,
    top: 610,
    width: 1160,
    height: 28,
    size: 13,
    color: "#C2D6EC",
  });

  addNote(
    slide,
    "讲工程亮点时，建议选 3 个最强点重点展开：缓存降级、按需补齐、系统状态 DTO。这样会显得你对系统行为而不只是对页面结构有理解。",
  );
}

function slide9(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 9, "部署与验收路径", "把“能跑起来、能验证、能交付”讲清楚，答辩会更完整。");

  addInfoCard(slide, 60, 220, 340, 108, "步骤 01：环境准备", "复制 .env.production.example，填写 JWT、MySQL、CORS 与 AI Provider 相关变量。", COLORS.blue);
  addInfoCard(slide, 60, 344, 340, 108, "步骤 02：预检查", "运行 deploy/preflight-check.ps1 检查环境变量、Docker 可用性和端口占用。", COLORS.teal);
  addInfoCard(slide, 60, 468, 340, 108, "步骤 03：启动与烟测", "构建后端、执行 docker compose up -d --build，再运行 deploy/smoke-test.ps1。", COLORS.gold);

  addPanel(slide, 436, 220, 784, 356, { fill: COLORS.white, stroke: COLORS.border, strokeWidth: 1 });
  addText(slide, "验收命令", {
    left: 460,
    top: 244,
    width: 140,
    height: 24,
    size: 15,
    bold: true,
    color: COLORS.blue,
    face: FONT.mono,
  });
  addPanel(slide, 460, 282, 736, 244, {
    geometry: "roundRect",
    fill: "#0E1726",
    stroke: COLORS.transparent,
    strokeWidth: 0,
  });
  addText(
    slide,
    "npm.cmd run test:unit\nnpm.cmd run build\nSet-Location backend; .\\mvnw.cmd clean test -q\ndocker compose config -q",
    {
      left: 492,
      top: 314,
      width: 672,
      height: 180,
      size: 22,
      color: "#E7F1FF",
      face: FONT.mono,
      autoFit: "shrinkText",
    },
  );

  addPanel(slide, 60, 600, 1160, 58, {
    fill: COLORS.lavender,
    stroke: COLORS.transparent,
    strokeWidth: 0,
  });
  addText(slide, "默认部署方式为单机 Docker Compose，特别适合作品集展示、课程答辩和中小规模演示。", {
    left: 88,
    top: 618,
    width: 1100,
    height: 22,
    size: 15,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });

  addNote(
    slide,
    "这页可以回答评委最常见的问题：怎么部署、怎么验收、是不是只在本机截图里能看。把脚本和命令讲出来，会显得项目成熟度更高。",
  );
}

function slide10(presentation) {
  const slide = presentation.slides.add();
  addContentHeader(slide, 10, "总结与后续扩展", "最后一页用于收束价值、说明边界、自然过渡到提问环节。");

  addInfoCard(slide, 60, 220, 360, 340, "本次答辩可以证明", "• 具备完整的投研产品链路设计能力。\n• 能把前后端、数据库、缓存和部署串成可运行系统。\n• 能把研究结果沉淀为报告、观察池和系统状态视图。", COLORS.blue);
  addInfoCard(slide, 460, 220, 360, 340, "当前边界", "• 聚焦 A 股 6 位代码，不扩展港股和美股。\n• 默认 AI 仍以模板分析为主，外部 Provider 通过配置接入。\n• 默认部署为单机 Compose，适合演示与中小规模场景。", COLORS.gold);
  addInfoCard(slide, 860, 220, 360, 340, "后续扩展方向", "• 增加更完整的估值与因子体系。\n• 接入更强的外部大模型与行业知识库。\n• 强化监控、告警与权限管理，逐步向生产场景演进。", COLORS.teal);

  addPanel(slide, 60, 590, 1160, 62, {
    fill: COLORS.white,
    stroke: COLORS.border,
    strokeWidth: 1,
  });
  addText(slide, "一句话收尾：这个项目的价值，不只是“能看财报”，而是“把研究过程做成了可演示、可部署、可扩展的系统”。", {
    left: 88,
    top: 608,
    width: 1104,
    height: 26,
    size: 16,
    bold: true,
    color: COLORS.ink,
    autoFit: "shrinkText",
  });

  addNote(
    slide,
    "最后先用一句话收束，再把扩展方向交给评委提问。这样结尾会更稳，也更容易把答辩从“展示”过渡到“交流”。",
  );
}

async function createDeck() {
  await ensureDirs();
  const presentation = Presentation.create({
    slideSize: { width: W, height: H },
  });

  await slide1(presentation);
  slide2(presentation);
  slide3(presentation);
  slide4(presentation);
  slide5(presentation);
  await slide6(presentation);
  slide7(presentation);
  slide8(presentation);
  slide9(presentation);
  slide10(presentation);

  return presentation;
}

async function saveBlobToFile(blob, filePath) {
  const bytes = new Uint8Array(await blob.arrayBuffer());
  await fs.writeFile(filePath, bytes);
}

async function exportDeck(presentation) {
  const previewPaths = [];
  for (let index = 0; index < presentation.slides.items.length; index += 1) {
    const slide = presentation.slides.items[index];
    const preview = await presentation.export({ slide, format: "png", scale: 1 });
    const previewPath = path.join(PREVIEW_DIR, `slide-${String(index + 1).padStart(2, "0")}.png`);
    await saveBlobToFile(preview, previewPath);
    previewPaths.push(previewPath);
  }

  const pptx = await PresentationFile.exportPptx(presentation);
  const pptxPath = path.join(OUT_DIR, "output.pptx");
  await pptx.save(pptxPath);
  return { pptxPath, previewPaths };
}

const deck = await createDeck();
const result = await exportDeck(deck);
console.log(result.pptxPath);
