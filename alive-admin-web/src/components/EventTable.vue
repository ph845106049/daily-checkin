<script setup lang="ts">
import { ArrowRight, Search } from '@element-plus/icons-vue'
import type { LocationQueryRaw } from 'vue-router'
import type { AdminEventSummary } from '../types/api'
import { formatDate, formatDateTime } from '../utils/format'
import StatusTag from './StatusTag.vue'

defineProps<{
  rows: AdminEventSummary[]
  compact?: boolean
  query?: LocationQueryRaw
  filtered?: boolean
}>()
defineEmits<{ reset: [] }>()
</script>

<template>
  <div v-if="!rows.length" class="state" role="status">
    <el-icon v-if="filtered" :size="32" aria-hidden="true"><Search /></el-icon>
    <svg v-else viewBox="0 0 156 86" width="142" aria-hidden="true">
      <circle cx="80" cy="45" r="39" fill="#e2f6f1" />
      <circle cx="55" cy="25" r="9" fill="#ffc88d" />
      <path fill="#7acbc3" d="M18 58h119l-9 6H30zm23 10h75l-10 5H52z"/>
      <path fill="#146173" d="M49 48h57l-9 13H61z"/>
      <path fill="#179e93" d="M80 5 57 44h23zm4 9v30h19z"/>
      <path fill="none" stroke="#508a8d" stroke-width="2" d="M107 17q5-3 8 2 4-5 8-3M27 38q4-2 7 2 3-4 7-2"/>
    </svg>
    <p>{{ filtered ? '没有匹配的事件' : '暂无预警事件' }}</p>
    <button v-if="filtered" class="link" type="button" @click="$emit('reset')">清空筛选</button>
  </div>
  <div v-else class="event-list" :class="{ compact }">
    <table aria-label="预警事件">
      <thead>
        <tr>
          <th>用户</th>
          <th v-if="!compact">事件编号 / 日期</th>
          <th>连续未签到</th>
          <th>当前状态</th>
          <th v-if="!compact">守护人 / 通知</th>
          <th>{{ compact ? '创建时间' : '创建 / 最近签到' }}</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="row in rows" :key="row.eventId">
          <td class="user">
            <span class="initial" :class="'tone-' + row.userId % 4" aria-hidden="true">{{ Array.from(row.displayName)[0] }}</span>
            <strong>{{ row.displayName }}</strong>
            <span class="secondary">
              {{ row.mobileMasked }}
              <span v-if="!compact" class="id">ID {{ row.userId }}</span>
            </span>
          </td>
          <td v-if="!compact" class="event-date" data-label="事件日期">
            #{{ row.eventId }}
            <span class="secondary">{{ formatDate(row.eventDate) }}</span>
          </td>
          <td class="days" data-label="连续未签到"><b>{{ row.missedDays }}</b> 天</td>
          <td class="status"><StatusTag :status="row.status" /></td>
          <td v-if="!compact" class="counts" data-label="守护与通知">
            {{ row.guardianCount }} 人 / {{ row.notificationCount }} 条
          </td>
          <td class="dates" data-label="创建时间">
            {{ formatDateTime(row.createdAt) }}
            <span v-if="!compact" class="secondary" data-label="最近签到">
              {{ row.latestCheckinAt ? formatDateTime(row.latestCheckinAt) : '暂无签到' }}
            </span>
          </td>
          <td class="action">
            <router-link
              class="link"
              :to="{ path: '/events/' + row.eventId, query }"
              :aria-label="'查看事件 #' + row.eventId + ' 的详情'"
            >
              详情 <el-icon><ArrowRight /></el-icon>
            </router-link>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<style scoped>
.event-list { container-type: inline-size; }
table { width: 100%; text-align: left; border-collapse: collapse; font-size: 14px; }
th, td { padding: 15px 10px; }
th:first-child, td:first-child { padding-left: 22px; }
th:last-child, td:last-child { text-align: right; padding-right: 22px; }
th { padding-block: 11px; background: color-mix(in srgb,var(--surface) 64%,var(--panel)); font-weight: 500; color: var(--muted); font-size: 13px; }
tbody tr + tr { border-top: 1px solid var(--line); }
tbody tr:hover { background: var(--mint); }
.user { max-width: 195px; }
.initial {
  display: grid; float: left; place-content: center; width: 36px; height: 36px; border-radius: 50%;
  margin: 4px 12px 0 0; font-weight: 650; color: var(--green); background: color-mix(in srgb,currentColor 13%,transparent);
}
.tone-1 { color: var(--violet); }
.tone-2 { color: var(--teal); }
.tone-3 { color: var(--amber); }
.days b { font-size: 16px; }
@container (max-width: 470px) { .initial { display: none; } }
.id { padding-left: 6px; white-space: nowrap; }
.days { font-weight: 600; }
.action { white-space: nowrap; }
@container (max-width: 910px) {
  .event-list:not(.compact) table, .event-list:not(.compact) tbody { display: block; }
  .event-list:not(.compact) thead { display: none; }
  .event-list:not(.compact) tr {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    padding: 16px;
    gap: 8px;
    border-top: 1px solid var(--line);
  }
  .event-list:not(.compact) td { display: block; padding: 0; }
  .event-list:not(.compact) .status { grid-area: 1/2; text-align: right; }
  .event-list:not(.compact) .user { max-width: none; }
  .event-list:not(.compact) .action { grid-area: 6/2; align-self: end; }
  .event-list:not(.compact) [data-label] { grid-column: 1/-1; font-weight: 400; }
  .event-list:not(.compact) [data-label]::before { content: attr(data-label); display: inline-block; min-width: 88px; color: var(--muted); }
  .event-date .secondary { display: inline; margin-left: 8px; }
  .dates .secondary { margin-top: 8px; font-size: 14px; color: var(--ink); }
}
@container (max-width: 610px) {
  .compact table, .compact tbody { display: block; }
  .compact thead { display: none; }
  .compact tr {
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    padding: 16px;
    gap: 6px;
    border-top: 1px solid var(--line);
  }
  .compact td { padding: 0; }
  .compact .status { text-align: right; grid-area: 1/2; }
  .compact .days { font-size: 13px; }
  .compact .days::before { content: '连续未签到 '; color: var(--muted); font-weight: 400; }
  .compact .dates { grid-area: 3/1; color: var(--muted); font-size: 13px; }
  .compact .action { grid-area: 3/2; }
}
</style>
