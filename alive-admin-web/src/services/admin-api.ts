import { http, unwrapResponse } from './http'
import type {
  AdminEventDetail,
  AdminEventSummary,
  AdminLoginRequest,
  AdminLoginResponse,
  CheckinReminderScanResponse,
  MissedCheckinScanResponse,
  NotificationDispatchResponse,
} from '../types/api'

export function loginAdmin(payload: AdminLoginRequest): Promise<AdminLoginResponse> {
  return unwrapResponse(http.post('/admin/auth/login', payload))
}

export function fetchAdminEvents(): Promise<AdminEventSummary[]> {
  return unwrapResponse(http.get('/admin/events'))
}

export function fetchAdminEventDetail(eventId: number): Promise<AdminEventDetail> {
  return unwrapResponse(http.get(`/admin/events/${eventId}`))
}

export function closeAdminEvent(eventId: number): Promise<AdminEventDetail> {
  return unwrapResponse(http.post(`/admin/events/${eventId}/close`))
}

export function runCheckinReminderScan(): Promise<CheckinReminderScanResponse> {
  return unwrapResponse(http.post('/admin/jobs/checkin-reminder-scan'))
}

export function runMissedCheckinScan(): Promise<MissedCheckinScanResponse> {
  return unwrapResponse(http.post('/admin/jobs/missed-checkin-scan'))
}

export function runNotificationDispatch(): Promise<NotificationDispatchResponse> {
  return unwrapResponse(http.post('/admin/jobs/notification-dispatch'))
}
