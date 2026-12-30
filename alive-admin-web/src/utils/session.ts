import type { AdminLoginResponse } from '../types/api'

const SESSION_KEY = 'alive-admin-session'

export function safeRedirect(value: unknown): string {
  return typeof value === 'string' && /^\/(?:dashboard|events(?:\/[1-9]\d*)?)(?:\?[^#]*)?$/.test(value)
    ? value
    : '/dashboard'
}

export function readAdminProfile(): AdminLoginResponse | null {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY)
    if (!raw) return null
    const profile = JSON.parse(raw)
    const parts = profile.accessToken.split('.')
    if (parts.length === 3 && typeof profile.username === 'string' && typeof profile.displayName === 'string'
        && Number.isSafeInteger(profile.adminId)) {
      // The server verifies the signature. This only avoids restoring an expired tab.
      const { exp } = JSON.parse(atob(parts[1].replace(/-/g, '+').replace(/_/g, '/')))
      if (Number.isFinite(exp) && exp * 1000 > Date.now()) return profile
    }
  } catch {
    // Corrupt or inaccessible browser storage should not break the login page.
  }
  clearAdminSession()
  return null
}

export function readAdminToken(): string {
  return readAdminProfile()?.accessToken ?? ''
}

export function writeAdminSession(profile: AdminLoginResponse): void {
  try {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(profile))
  } catch {
    throw new Error('无法保存登录状态，请允许此站点使用浏览器存储。')
  }
}

export function clearAdminSession(): void {
  try {
    sessionStorage.removeItem(SESSION_KEY)
  } catch {
    // Storage may be blocked by the browser.
  }
}
