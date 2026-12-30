export interface ApiResponse<T> {
  code: string
  message: string
  data: T
}

export interface AdminLoginRequest {
  username: string
  password: string
}

export interface AdminLoginResponse {
  adminId: number
  username: string
  displayName: string
  accessToken: string
}

export interface AdminEventPage {
  items: AdminEventSummary[]
  total: number
}

export interface EventTrendDay {
  date: string
  total: number
  active: number
}

export interface AdminEventStats {
  trend: EventTrendDay[]
  failedNotifications: number
  total: number
  active: number
  unreachable: number
  closed: number
  safeConfirmed: number
  notifications: number
}

export interface AdminEventSummary {
  eventId: number
  userId: number
  displayName: string
  mobileMasked: string
  missedDays: number
  status: string
  eventDate: string
  latestCheckinAt: string | null
  guardianCount: number
  notificationCount: number
  createdAt: string
}

export interface GuardianResponse {
  id: number
  guardianName: string
  relationType: string
  mobileMasked: string
  status: string
  verifiedAt: string | null
}

export interface CheckinHistoryItem {
  id: number
  checkinDate: string
  checkinTime: string
  messageText: string | null
}

export interface NotificationTaskResponse {
  id: number
  receiverType: string
  receiverTarget: string
  channel: string
  locale: string
  templateCode: string
  sendStatus: string
  providerMessageId: string | null
  failureReason: string | null
  retryCount: number
  sentAt: string | null
  firstViewedAt?: string
  feedbackStatus?: string
  feedbackAt?: string
  createdAt: string
}

export interface AdminEventDetail {
  eventId: number
  userId: number
  displayName: string
  mobileMasked: string
  missedDays: number
  status: string
  eventDate: string
  latestCheckinAt: string | null
  createdAt: string
  updatedAt: string
  assignedAdminId?: number
  closedAt?: string
  guardianCount: number
  notificationCount: number
  guardians: GuardianResponse[]
  recentCheckins: CheckinHistoryItem[]
  notifications: NotificationTaskResponse[]
}

export interface CheckinReminderScanResponse {
  scannedUsers: number
  matchedUsers: number
  createdTasks: number
}

export interface MissedCheckinScanResponse {
  scannedUsers: number
  createdEvents: number
  updatedEvents: number
  notificationTasks: number
}

export interface NotificationDispatchResponse {
  scannedTasks: number
  sentTasks: number
  failedTasks: number
  cancelledTasks: number
}
