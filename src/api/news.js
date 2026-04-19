import apiClient from './client.js'
import { canUseDevFallback, createDevPage } from './dev-fallback.js'

export const fallbackFinancialNews = [
  {
    id: 1,
    title: '央行发布最新流动性安排，市场关注资金面边际变化',
    summary: '央行公开市场操作继续保持稳健节奏，资金利率整体平稳，权益市场对增量流动性预期升温。',
    source: '东方财富',
    publishTime: '2026-04-17 11:05:00',
    url: 'https://finance.eastmoney.com/'
  },
  {
    id: 2,
    title: '科技制造链进入备货窗口，核心环节景气度持续提升',
    summary: '消费电子与先进制造板块同步回暖，上游零部件排产改善，机构继续跟踪龙头厂商订单恢复情况。',
    source: '东方财富',
    publishTime: '2026-04-17 10:48:00',
    url: 'https://finance.eastmoney.com/'
  },
  {
    id: 3,
    title: '黄金与避险资产走强，全球宏观波动推升配置需求',
    summary: '海外利率路径和地缘因素仍在影响风险偏好，黄金与高股息资产再度获得部分增量资金关注。',
    source: '东方财富',
    publishTime: '2026-04-17 10:30:00',
    url: 'https://finance.eastmoney.com/'
  },
  {
    id: 4,
    title: '券商密集解读一季报预告，盈利修复主线受到关注',
    summary: '部分行业利润增速改善带动风险偏好回升，研究机构提醒继续观察业绩兑现与估值匹配度。',
    source: '东方财富',
    publishTime: '2026-04-17 09:42:00',
    url: 'https://finance.eastmoney.com/'
  }
]

function filterFallbackNews(keyword) {
  const normalizedKeyword = String(keyword || '').trim().toLowerCase()
  if (!normalizedKeyword) {
    return fallbackFinancialNews
  }

  return fallbackFinancialNews.filter((item) =>
    [item.title, item.summary, item.source]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(normalizedKeyword))
  )
}

export async function getFinancialNews(params = {}) {
  try {
    return await apiClient.get('/news/financial', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevPage(filterFallbackNews(params.keyword), params)
    }

    throw error
  }
}
