export const mockStockList = [
  { name: '贵州茅台', code: '600519', industry: '白酒', change: 2.35 },
  { name: '五粮液', code: '000858', industry: '白酒', change: -1.28 },
  { name: '中国平安', code: '601318', industry: '保险', change: 0.85 },
  { name: '招商银行', code: '600036', industry: '银行', change: 1.52 }
]

export const mockStockDetail = {
  '600519': {
    name: '贵州茅台',
    code: '600519',
    industry: '白酒',
    change: 2.3,
    marketCap: '2.1万亿',
    listingDate: '2001-08-27',
    pe: 30.5,
    pb: 9.8
  },
  '300750': {
    name: '宁德时代',
    code: '300750',
    industry: '电池',
    change: -0.5,
    marketCap: '1.2万亿',
    listingDate: '2018-06-11',
    pe: 25.3,
    pb: 6.2
  },
  '002594': {
    name: '比亚迪',
    code: '002594',
    industry: '汽车',
    change: 1.2,
    marketCap: '8900亿元',
    listingDate: '2011-06-30',
    pe: 28.7,
    pb: 5.4
  },
  '601318': {
    name: '中国平安',
    code: '601318',
    industry: '保险',
    change: 0.85,
    marketCap: '8500亿元',
    listingDate: '2007-03-01',
    pe: 8.9,
    pb: 0.9
  }
}

export const mockUserInfo = {
  name: '张三',
  role: 'USER',
  avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=zhangsan',
  registerDate: '2024-01-15'
}

export const mockFavorites = [
  { name: '贵州茅台', code: '600519' },
  { name: '宁德时代', code: '300750' }
]

export const mockHistory = [
  { name: '贵州茅台', code: '600519', time: '2026-03-25 14:30' },
  { name: '宁德时代', code: '300750', time: '2026-03-24 10:15' },
  { name: '比亚迪', code: '002594', time: '2026-03-23 16:42' },
  { name: '中国平安', code: '601318', time: '2026-03-22 09:08' }
]

export const mockCompareData = {
  companyAData: {
    revenue: 1505,
    netProfit: 747,
    roe: 0.312,
    debtRatio: 0.228,
    yoyRevenue: 0.18,
    yoyNetProfit: 0.191
  },
  companyBData: {
    revenue: 832,
    netProfit: 302,
    roe: 0.245,
    debtRatio: 0.312,
    yoyRevenue: 0.125,
    yoyNetProfit: 0.138
  }
}

export const mockRadarData = {
  dimensions: ['盈利能力', '偿债能力', '运营能力', '成长能力', '现金流'],
  companyA: [95, 88, 82, 85, 90],
  companyB: [78, 72, 75, 70, 68]
}

export const mockAICompareAnalysis =
  '贵州茅台在营收、利润和现金流方面整体优于五粮液，但两者都具备白酒龙头公司的经营韧性。'

export const mockDetailedCompareReport = `
## 一、执行摘要
贵州茅台与五粮液都具备白酒龙头属性，但在收入规模、利润厚度和现金流表现上，贵州茅台当前更占优。五粮液在结构升级和增长弹性上仍具备持续观察价值。

## 二、对比范围与公司画像
- 公司 A：贵州茅台（600519），白酒行业。
- 公司 B：五粮液（000858），白酒行业。
- 报告年度：2024 年。

## 三、核心财务指标逐项对照
- 营业收入：贵州茅台体量更大。
- 净利润：贵州茅台利润贡献更高。
- ROE：贵州茅台股东回报效率更强。

## 四、增长、盈利与现金流拆解
两家公司都处在成熟消费龙头区间，但贵州茅台在盈利质量和现金流覆盖上更稳，五粮液则更适合继续跟踪产品结构与渠道优化后的增长兑现。

## 五、风险与待验证问题
- 需继续验证行业景气度切换对高端白酒需求的影响。
- 需跟踪新年度利润增速与现金流是否继续匹配。

## 六、适用场景与后续跟踪
适合用作消费龙头横向研究的详细草稿首版，后续可继续补充估值、渠道与区域动销信息。
`.trim()

export const mockAIInterpretation = {
  '600519': '公司营收、利润与现金流表现较强，整体财务质量优秀。'
}
