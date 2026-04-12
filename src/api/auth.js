import apiClient from './client.js'

export function login(username, password) {
  return apiClient.post('/user/login', { username, password })
}

export function register(username, password) {
  return apiClient.post('/user/register', { username, password })
}

export function getUserInfo() {
  return apiClient.get('/user/info')
}
