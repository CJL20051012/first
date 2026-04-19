export const marketTicks = [
  { label: 'SHANGHAI', value: '3,047.12', change: '-0.21%', positive: false },
  { label: 'SHENZHEN', value: '9,394.61', change: '+0.45%', positive: true },
  { label: 'CHINEXT', value: '1,807.05', change: '+0.82%', positive: true },
  { label: 'STAR 50', value: '754.20', change: '-0.12%', positive: false },
  { label: 'HANG SENG', value: '16,723.92', change: '+1.18%', positive: true }
]

export const stockUniverse = [
  { name: '贵州茅台', code: '600519', symbol: '600519.SH', industry: '白酒', price: 1685.2, change: 1.24, pe: 28.45, roe: 31.2, revenueGrowth: 18.52, score: 82 },
  { name: '宁德时代', code: '300750', symbol: '300750.SZ', industry: '锂电池', price: 192.45, change: -0.85, pe: 16.32, roe: 22.15, revenueGrowth: 25.3, score: 78 },
  { name: '中国平安', code: '601318', symbol: '601318.SH', industry: '保险', price: 45.62, change: 0.42, pe: 9.8, roe: 12.45, revenueGrowth: 5.12, score: 69 },
  { name: '立讯精密', code: '002475', symbol: '002475.SZ', industry: '消费电子', price: 32.1, change: 2.15, pe: 19.45, roe: 18.6, revenueGrowth: 12.8, score: 74 },
  { name: '中信证券', code: '600030', symbol: '600030.SH', industry: '证券', price: 18.95, change: 0.12, pe: 11.2, roe: 8.95, revenueGrowth: 4.2, score: 65 },
  { name: '科大讯飞', code: '002230', symbol: '002230.SZ', industry: '人工智能', price: 48.32, change: 2.45, pe: 44.1, roe: 13.4, revenueGrowth: 22.6, score: 82 },
  { name: '金山办公', code: '688111', symbol: '688111.SH', industry: '软件服务', price: 312.4, change: 1.12, pe: 58.2, roe: 17.8, revenueGrowth: 30.4, score: 75 }
]

export const researchCards = [
  {
    tag: '深度行业专题',
    date: '2024.03.22',
    title: '新能源车出海专题：供应链全球化布局的新机遇与挑战',
    summary: '随着国内市场竞争加剧，头部车企加速海外工厂建设。本文深度透视比亚迪、长城汽车在东南亚及欧洲的产能规划与财务模型。',
    author: '陈明远',
    rating: '强烈买入',
    accent: 'tiger'
  },
  {
    tag: '财务预警',
    date: '2024.03.21',
    title: '零售行业存货周转率下降：如何识别资产负债表中的隐形减值风险',
    summary: '通过对 30 家上市零售企业近三年的现金流质量对比，我们发现部分企业存货规模异常扩张，未来利润修正压力需要重点关注。',
    author: '李思',
    rating: '谨慎增持',
    accent: 'vessel'
  },
  {
    tag: '个股研报',
    date: '2024.05.22',
    title: '腾讯控股：游戏业务重回增长轨道，视频号潜力加速释放',
    summary: '公司一季度财报超预期，毛利率持续改善，广告与金融科技业务形成更稳定的现金流组合。',
    author: '陈明远',
    rating: '强烈买入'
  },
  {
    tag: '行业深度',
    date: '2024.05.21',
    title: '白酒行业：存量竞争下的高端化路径分析',
    summary: '高端白酒需求韧性仍强，龙头企业在渠道控制、品牌力和现金流上维持明显优势。',
    author: '王志强',
    rating: '推荐'
  }
]

export const newsItems = [
  { time: '11:05', text: '财政部：前 2 月证券交易印花税收入 150 亿元，同比下降 46.8%。' },
  { time: '10:48', text: '华为 P70 系列有望下月发布，供应链核心厂商受关注。' },
  { time: '10:30', text: '现货黄金突破 2200 美元关口，再创历史新高。' }
]

export const aiSignals = [
  { time: '09:42', text: '中微公司发布的 2023 年报显示收入同比增长 49%，毛利率稳定在 45.8%，AI 评价为核心竞争力增强。' },
  { time: '09:15', text: '迈瑞医疗近期接待 248 家机构调研，重点关注全自动生化分析仪在欧洲市场的准入进展。' }
]

export const boardHotList = [
  { name: 'CPO 概念', meta: '热度 145.2', change: 3.42 },
  { name: '低空经济', meta: '热度 98.4', change: 2.15 },
  { name: '创新药', meta: '热度 212.8', change: -1.08 },
  { name: '存储芯片', meta: '热度 76.5', change: 1.84 },
  { name: '高股息资产', meta: '热度 120.3', change: 0.12 }
]

export const compareMetrics = [
  { group: '盈利能力 (Profitability)', label: '营业总收入', values: ['609.0 B', '941.1 B', '276.7 B'], growth: ['+10%', '+8%', '+25%'] },
  { group: '盈利能力 (Profitability)', label: '毛利率 (%)', values: ['49.7%', '37.8%', '35.2%'], highlight: 0 },
  { group: '盈利能力 (Profitability)', label: '净资产收益率 (ROE)', values: ['16.4%', '10.2%', '5.8%'], danger: 2 },
  { group: '偿债能力 (Solvency)', label: '资产负债率 (%)', values: ['42.1%', '34.5%', '48.9%'], highlight: 1 },
  { group: '偿债能力 (Solvency)', label: '现金及现金等价物', values: ['172.3 B', '548.2 B', '33.3 B'], highlight: 1 },
  { group: '成长潜力 (Growth)', label: '净利润同比增长 (%)', values: ['+36.0%', '+9.0%', '+102.0%'], positive: true },
  { group: '成长潜力 (Growth)', label: '研发投入占比 (%)', values: ['10.5%', '5.8%', '8.2%'] }
]

export const systemMock = {
  latency: [20, 24, 21, 25, 38, 22, 26],
  logLines: [
    '[INFO] 13:42:01  Syncing symbol: 600519.SH ... SUCCESS',
    "[INFO] 13:42:05  AI Parser detected new section: 'Management Discussion'",
    '[WARN] 13:42:15  Retrying connection to SSE-Gateway (Attempt 2/5)',
    "[INFO] 13:42:18  Vectorized 256 fragments for 'CITIC Securities Sector Report'",
    '[SYNC] 13:42:45  Pulling real-time market snapshots...'
  ]
}
