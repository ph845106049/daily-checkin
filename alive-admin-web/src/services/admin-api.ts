import { request } from './http'
import type {
  AdminEventDetail, AdminEventPage, AdminEventStats, AdminLoginRequest, AdminLoginResponse,
  CheckinReminderScanResponse, MissedCheckinScanResponse, NotificationDispatchResponse,
} from '../types/api'

export function loginAdmin(body: AdminLoginRequest) {
  return request<AdminLoginResponse>('/admin/auth/login', { method: 'POST', body })
}

export function fetchEventPage(
  { page, size, status, keyword }: { page: number, size: number, status?: string, keyword?: string },
  signal?: AbortSignal,
) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (status) params.set('status', status)
  if (keyword?.trim()) params.set('keyword', keyword.trim())
  return request<AdminEventPage>(`/admin/events/page?${params}`, { signal })
}

export function fetchEventStats(signal?: AbortSignal) {
  return request<AdminEventStats>('/admin/events/stats', { signal })
}

export function fetchAdminEventDetail(eventId: number, signal?: AbortSignal) {
  return request<AdminEventDetail>(`/admin/events/${eventId}`, { signal })
}

export function closeAdminEvent(eventId: number) {
  return request<AdminEventDetail>(`/admin/events/${eventId}/close`, { method: 'POST' })
}

function runJob<T>(name: string) {
  return request<T>(`/admin/jobs/${name}`, { method: 'POST', timeout: 120000 })
}

export const runCheckinReminderScan = () => runJob<CheckinReminderScanResponse>('checkin-reminder-scan')
export const runMissedCheckinScan = () => runJob<MissedCheckinScanResponse>('missed-checkin-scan')
export const runNotificationDispatch = () => runJob<NotificationDispatchResponse>('notification-dispatch')
