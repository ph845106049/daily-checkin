<script setup lang="ts">
import { labels } from './status'

defineProps<{ status: string; pendingLabel?: string }>()
</script>

<template>
  <span class="status" :class="status">{{ status === 'PENDING' ? pendingLabel : labels[status] ?? status }}</span>
</template>

<style scoped>
.status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 550;
  line-height: 20px;
  padding: 3px 10px;
  border-radius: 16px;
  color: var(--muted);
  background: color-mix(in srgb, currentColor 11%, transparent);
  white-space: nowrap;
}
.status::before {
  content: '';
  background: currentColor;
  width: 6px;
  height: 6px;
  border-radius: 50%;
}
.NOTIFIED { color: var(--teal); }
.TRIGGERED, .PENDING_TRIGGER, .PENDING { color: var(--amber); }
.UNREACHABLE, .FAILED { color: var(--red); }
.SAFE_CONFIRMED, .BOUND, .SENT { color: var(--green); }
</style>
