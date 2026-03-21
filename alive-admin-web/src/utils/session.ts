import type { AdminLoginResponse } from '../types/api'

const TOKEN_KEY = 'alive-admin-token'
const PROFILE_KEY = 'alive-admin-profile'

export function readAdminToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

export function readAdminProfile(): AdminLoginResponse | null {
  const raw = localStorage.getItem(PROFILE_KEY)
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as AdminLoginResponse
  } catch {
    localStorage.removeItem(PROFILE_KEY)
    return null
  }
}

export function writeAdminSession(profile: AdminLoginResponse): void {
  localStorage.setItem(TOKEN_KEY, profile.accessToken)
  localStorage.setItem(PROFILE_KEY, JSON.stringify(profile))
}

export function clearAdminSession(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(PROFILE_KEY)
}
