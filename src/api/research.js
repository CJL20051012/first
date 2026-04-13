import apiClient from './client.js'

export function getResearchReport(code, year) {
  return apiClient.get(`/research/report/${code}`, {
    params: year ? { year } : {}
  })
}

export function saveResearchReport(payload) {
  return apiClient.post('/research/report/save', payload)
}

export function getResearchReports(params = {}) {
  return apiClient.get('/research/reports', { params })
}

export function getResearchReportSnapshot(id) {
  return apiClient.get(`/research/reports/${id}`)
}
