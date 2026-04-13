import apiClient from './client.js'

export function getFavorites(params = {}) {
  return apiClient.get('/user/favorites', { params })
}

export function addFavorite(stock) {
  return apiClient.post('/user/favorite', {
    stockCode: stock.code,
    stockName: stock.name
  })
}

export function removeFavorite(code) {
  return apiClient.delete(`/user/favorite/${code}`)
}

export function getHistory(params = {}) {
  return apiClient.get('/user/history', { params })
}

export function saveResearchNote(payload) {
  return apiClient.post('/research/note', payload)
}
