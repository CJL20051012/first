import apiClient from './client.js'

export function getSystemSyncStatus() {
  return apiClient.get('/admin/system/sync-status')
}
