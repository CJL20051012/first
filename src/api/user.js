import apiClient from './client.js'

export function getFavorites() {
  return apiClient.get('/user/favorites')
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

export function getHistory() {
  return apiClient.get('/user/history')
}
