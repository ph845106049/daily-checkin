import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { AdminLoginResponse } from '../types/api'
import { clearAdminSession, readAdminProfile, readAdminToken, writeAdminSession } from '../utils/session'

export const useAuthStore = defineStore('auth', () => {
  const profile = ref<AdminLoginResponse | null>(readAdminProfile())
  const accessToken = ref<string>(readAdminToken())

  const isAuthenticated = computed(() => Boolean(accessToken.value))
  const displayName = computed(() => profile.value?.displayName ?? 'Administrator')

  function setSession(payload: AdminLoginResponse): void {
    writeAdminSession(payload)
    profile.value = payload
    accessToken.value = payload.accessToken
  }

  function logout(): void {
    profile.value = null
    accessToken.value = ''
    clearAdminSession()
  }

  return {
    accessToken,
    displayName,
    isAuthenticated,
    profile,
    logout,
    setSession,
  }
})
