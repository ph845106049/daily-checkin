<script setup lang="ts">
import { Bell, ChatDotRound, CircleCheck, InfoFilled, Message, Promotion, Sort, View } from '@element-plus/icons-vue'
import { computed, ref } from 'vue'
import type { AdminEventDetail, NotificationTaskResponse } from '../types/api'
import { formatDate, formatDateTime } from '../utils/format'
import StatusTag from './StatusTag.vue'

const props = defineProps<{ event: AdminEventDetail }>()
const newestFirst = ref(false)
const receivers: Record<string, string> = { ADMIN: '管理员', GUARDIAN: '守护人', USER: '用户' }
const icons = { created: Bell, queued: Message, sent: Promotion, viewed: View, feedback: ChatDotRound, closed: CircleCheck }

interface Milestone {
  kind: keyof typeof icons
  at: string
  title: string
  task?: NotificationTaskResponse
  status?: string
}

// Keep server timestamps in their original calendar. A failed or cancelled task has
// no separate outcome timestamp, so its current state stays attached to creation.
const milestones = computed(() => {
  const event = props.event
  const items: Milestone[] = [{ kind: 'created', at: event.createdAt, title: '创建预警事件' }]
  for (const task of event.notifications) {
    items.push({
      kind: 'queued', at: task.createdAt, title: '创建通知任务', task,
      status: task.sentAt && task.sendStatus === 'SENT' ? undefined : task.sendStatus,
    })
    if (task.sentAt) {
      items.push({ kind: 'sent', at: task.sentAt, title: '通知分发', task, status: 'SENT' })
    }
    if (task.firstViewedAt) {
      items.push({ kind: 'viewed', at: task.firstViewedAt, title: '首次查看预警', task })
    }
    if (task.feedbackAt) {
      items.push({ kind: 'feedback', at: task.feedbackAt, title: '反馈记录', task, status: task.feedbackStatus })
    }
  }
  if (event.closedAt) {
    const title = event.status === 'SAFE_CONFIRMED' ? '确认安全，事件结束' : '关闭预警事件'
    items.push({ kind: 'closed', at: event.closedAt, title })
  }
  // Preserve causal order for tasks recorded in the same transaction.
  items.sort((a, b) => a.at.localeCompare(b.at))
  return newestFirst.value ? items.reverse() : items
})
</script>

<template>
  <section class="panel progress" aria-labelledby="progress-heading">
    <header class="section-head">
      <div class="row summary">
        <h2 id="progress-heading">事件进展</h2>
        <span class="muted">通知任务 {{ event.notificationCount }} 条</span>
        <span v-if="event.assignedAdminId != null && !event.closedAt" class="muted">
          管理员 ID {{ event.assignedAdminId }}
        </span>
      </div>
      <button
        type="button"
        class="sort"
        :aria-label="newestFirst ? '切换为最早在前' : '切换为最新在前'"
        @click="newestFirst = !newestFirst"
      >
        <el-icon :size="15" aria-hidden="true"><Sort /></el-icon>
        {{ newestFirst ? '最新在前' : '最早在前' }}
      </button>
    </header>
    <ol class="timeline">
      <li
        v-for="(item, index) in milestones"
        :key="item.kind + (item.task?.id ?? '')"
        :class="[item.kind, { latest: index === (newestFirst ? 0 : milestones.length - 1) }]"
      >
        <span class="marker" aria-hidden="true">
          <el-icon :size="18"><component :is="icons[item.kind]" /></el-icon>
        </span>
        <div>
          <div class="headline">
            <div class="label">
              <h3>{{ item.title }}</h3>
              <span v-if="item.task" class="number">#{{ item.task.id }}</span>
              <StatusTag v-if="item.status" :status="item.status" pending-label="待发送" />
            </div>
            <time :datetime="item.at">{{ formatDateTime(item.at) }}</time>
          </div>
          <p v-if="item.kind === 'created'" class="caption">事件日期 {{ formatDate(event.eventDate) }}</p>
          <p v-if="item.kind === 'closed' && event.assignedAdminId != null" class="caption">
            管理员 ID {{ event.assignedAdminId }}
          </p>
          <div v-if="item.task" :class="item.kind === 'queued' ? 'receipt' : 'caption'">
            <p class="recipient">
              {{ receivers[item.task.receiverType] || item.task.receiverType }}
              <span>{{ item.task.receiverTarget }}</span>
            </p>
            <template v-if="item.kind === 'queued'">
              <p class="metadata">
                <span>{{ item.task.channel }}</span>
                <span>{{ item.task.templateCode }}</span>
                <span>重试 {{ item.task.retryCount }} 次</span>
              </p>
              <p v-if="item.task.failureReason" class="error">{{ item.task.failureReason }}</p>
              <div v-if="item.task.feedbackStatus && !item.task.feedbackAt" class="row">
                反馈记录 <StatusTag :status="item.task.feedbackStatus" />
              </div>
            </template>
          </div>
        </div>
      </li>
    </ol>
    <p v-if="!event.notifications.length" class="empty">暂无通知任务</p>
    <p class="notice">
      <el-icon :size="16" aria-hidden="true"><InfoFilled /></el-icon>
      当前仅模拟发送并记录日志，不会发送真实短信。
    </p>
  </section>
</template>

<style scoped>
.progress {
  --pad: clamp(18px, 2.4vw, 32px);
  padding: 0 var(--pad) var(--pad);
}
.section-head { padding: 20px 0; border-bottom: 1px solid var(--line); }
.summary { flex-wrap: wrap; }
.section-head .muted { font-size: 13px; }
.sort {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 34px;
  padding: 0 10px;
  font-size: 13px;
  color: var(--teal);
  border-radius: 9px;
  font-weight: 600;
}
.sort:hover, .sort:focus-visible { background: var(--mint); }
.timeline { margin: 0; padding: var(--pad) 0 0; list-style: none; }
li {
  --accent: var(--teal);
  position: relative;
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 18px;
  padding-bottom: 30px;
}
.created { --accent: var(--amber); }
.sent, .closed { --accent: var(--green); }
.feedback, .viewed { --accent: var(--violet); }
li:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 19px;
  top: 44px;
  bottom: 6px;
  width: 1px;
  background: linear-gradient(color-mix(in srgb, var(--accent) 58%, transparent), var(--line));
}
.marker {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  color: var(--accent);
  background: linear-gradient(145deg, color-mix(in srgb, currentColor 17%, transparent), color-mix(in srgb, currentColor 6%, transparent));
  border: 1px solid color-mix(in srgb, currentColor 24%, transparent);
}
.latest .marker {
  box-shadow: 0 0 0 4px color-mix(in srgb, currentColor 7%, transparent),
              0 0 22px color-mix(in srgb, currentColor 10%, transparent);
}
.headline, .label { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 10px; }
.headline { padding-top: 6px; justify-content: space-between; min-height: 32px; }
h3 { font-size: 16px; }
.number, time, .metadata { color: var(--muted); font-size: 13px; }
.caption { color: var(--muted); margin-top: 6px; }
.receipt {
  margin-top: 13px;
  background: var(--surface);
  border-radius: 12px;
  border: 1px solid var(--line);
  padding: 14px 18px;
}
.receipt .recipient { font-weight: 600; }
.recipient span { margin-left: 6px; }
.receipt p + p, .receipt .row { margin-top: 8px; }
.metadata { display: flex; align-items: center; flex-wrap: wrap; gap: 4px 10px; }
.metadata span:first-child { font-size: 12px; font-weight: 600; color: var(--teal); }
.metadata span:last-child { margin-left: auto; }
.empty { padding: 0 0 24px 58px; color: var(--muted); }
.notice {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 13px 16px;
  border-radius: 12px;
  background: color-mix(in srgb, var(--amber) 8%, transparent);
  color: var(--amber);
  font-size: 13px;
}
.notice .el-icon { margin-top: 2px; flex: none; }
@media (max-width: 1020px) {
  .headline { align-items: start; flex-direction: column; }
}
@media (max-width: 580px) {
  .progress { --pad: 16px; }
  .section-head { padding: 14px 0; gap: 4px; }
  .sort { min-height: 40px; padding: 0 4px; }
  .section-head .muted { font-size: 12px; }
  li { gap: 11px; padding-bottom: 22px; }
  .marker { width: 32px; height: 32px; }
  li:not(:last-child)::before { left: 15px; top: 38px; }
  .label { column-gap: 6px; }
  h3 { font-size: 15px; }
  .receipt { padding: 10px 12px; }
  .metadata span:last-child { margin-left: 0; }
  .empty { padding-left: 43px; }
}
</style>
