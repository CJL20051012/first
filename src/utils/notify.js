import { ElMessage } from 'element-plus/es/components/message/index'

export function notifySuccess(message) {
  ElMessage.success(message)
}

export function notifyError(message) {
  ElMessage.error(message)
}

export function notifyInfo(message) {
  ElMessage.info(message)
}
