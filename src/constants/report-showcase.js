import pingAnBankCover from '@/assets/report-covers/pingan-bank-2024.svg'
import kweichowMoutaiCover from '@/assets/report-covers/kweichow-moutai-2024.svg'
import ningdeTimesCover from '@/assets/report-covers/ningde-times-2024.svg'
import bydCover from '@/assets/report-covers/byd-2024.svg'
import smicCover from '@/assets/report-covers/smic-2024.svg'
import zijinMiningCover from '@/assets/report-covers/zijin-mining-2024.svg'

export const reportShowcaseMap = {
  '000001': {
    image: pingAnBankCover,
    analyst: '林景妍 · 银行组',
    tag: '银行跟踪'
  },
  '002594': {
    image: bydCover,
    analyst: '顾南舟 · 汽车组',
    tag: '整车龙头'
  },
  '300750': {
    image: ningdeTimesCover,
    analyst: '宋远 · 新能源组',
    tag: '产业深度'
  },
  '600519': {
    image: kweichowMoutaiCover,
    analyst: '周宸 · 消费组',
    tag: '消费龙头'
  },
  '601899': {
    image: zijinMiningCover,
    analyst: '邵临川 · 资源组',
    tag: '资源景气'
  },
  '688981': {
    image: smicCover,
    analyst: '季明川 · 半导体组',
    tag: '国产替代'
  }
}

export function getReportShowcase(stockCode) {
  return reportShowcaseMap[String(stockCode || '')] || null
}
