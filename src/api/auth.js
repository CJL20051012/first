import apiClient from './client.js'
import { canUseDevFallback } from './dev-fallback.js'
import { mockUserInfo } from './mock.js'

let lastDevUsername = 'demo'

function normalizeDevUsername(username) {
  return String(username || '').trim() || 'demo'
}

function createDevUser(username = lastDevUsername) {
  const normalizedUsername = normalizeDevUsername(username)

  return {
    ...mockUserInfo,
    username: normalizedUsername,
    nickname: mockUserInfo.name || normalizedUsername,
    name: mockUserInfo.name || normalizedUsername,
    role: mockUserInfo.role || 'USER'
  }
}

function createDevAuthResult(username) {
  lastDevUsername = normalizeDevUsername(username)

  return {
    token: `dev-mock-token:${lastDevUsername}`,
    user: createDevUser(lastDevUsername),
    devFallback: true
  }
}

export async function login(username, password) {
  try {
    return await apiClient.post('/user/login', { username, password })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevAuthResult(username)
    }

    throw error
  }
}

export async function register(username, password) {
  try {
    return await apiClient.post('/user/register', { username, password })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return {
        ...createDevAuthResult(username),
        message: 'dev mock registered'
      }
    }

    throw error
  }
}

export async function getUserInfo() {
  try {
    return await apiClient.get('/user/info')
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevUser()
    }

    throw error
  }
}
