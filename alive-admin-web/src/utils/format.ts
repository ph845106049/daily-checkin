// The API returns LocalDate and LocalDateTime. Keep the original calendar day in every browser timezone.
export function formatDate(value?: string | null): string {
  return value?.match(/^\d{4}-\d{2}-\d{2}/)?.[0] ?? (value || '-')
}

export function formatDateTime(value?: string | null): string {
  return value?.match(/^\d{4}-\d{2}-\d{2}[T ]\d{2}:\d{2}/)?.[0].replace('T', ' ') ?? (value || '-')
}
