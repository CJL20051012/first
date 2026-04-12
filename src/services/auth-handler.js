let unauthorizedHandler = null

export function registerUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

export function triggerUnauthorized(error) {
  if (typeof unauthorizedHandler === 'function') {
    unauthorizedHandler(error)
  }
}
