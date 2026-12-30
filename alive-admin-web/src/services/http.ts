import type { ApiResponse } from '../types/api'
import { clearAdminSession, readAdminToken, safeRedirect } from '../utils/session'

const baseURL = (import.meta.env.VITE_API_BASE || '/api/v1').replace(/\/$/, '')
const errorMessages: Record<number, string> = {
  400: '请求参数有误，请检查后重试。',
  401: '登录已过期，请重新登录。',
  403: '当前账号没有操作权限。',
  404: '未找到对应记录，请刷新列表。',
  409: '记录已变更，请刷新后重试。',
  429: '请求过于频繁，请稍后重试。',
}

export async function request<T>(
  path: string,
  { method = 'GET', body, signal, timeout = 15000 }: {
    method?: 'GET' | 'POST'
    body?: unknown
    signal?: AbortSignal
    timeout?: number
  } = {},
): Promise<T> {
  const login = path === '/admin/auth/login'
  const token = login ? '' : readAdminToken()
  const headers = new Headers({ Accept: 'application/json' })
  if (token) headers.set('Authorization', `Bearer ${token}`)
  if (body !== undefined) headers.set('Content-Type', 'application/json')
  signal?.throwIfAborted()
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeout)
  const abort = () => controller.abort()
  signal?.addEventListener('abort', abort, { once: true })
  try {
    const response = await fetch(baseURL + path, {
      method, headers, body: JSON.stringify(body), signal: controller.signal, cache: 'no-store',
    })
    if (response.status === 401 && !login && token === readAdminToken()) {
      clearAdminSession()
      const redirect = safeRedirect(location.pathname + location.search)
      location.replace('/login?redirect=' + encodeURIComponent(redirect))
    }
    if (!response.ok) {
      if (login && response.status === 401) throw new Error('用户名或密码错误。')
      throw new Error(errorMessages[response.status] ?? '服务暂时不可用，请稍后重试。')
    }
    const result: ApiResponse<T> = await response.json()
    if (result.code !== '0' || result.data == null) throw new Error('服务返回异常，请刷新后重试。')
    return result.data
  } catch (error) {
    if (signal?.aborted) throw error
    if (controller.signal.aborted) throw new Error(method === 'POST'
      ? '请求超时，请先刷新确认执行结果。' : '加载超时，请重试。')
    if (error instanceof TypeError || error instanceof SyntaxError) {
      throw new Error('无法连接后台服务，请检查网络和服务配置。')
    }
    throw error
  } finally {
    clearTimeout(timer)
    signal?.removeEventListener('abort', abort)
  }
}
