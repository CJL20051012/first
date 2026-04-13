import apiClient from './client.js'

export function getSystemSyncStatus() {
  return apiClient.get('/system/sync-status')
}
