<script setup lang="ts">
import { Bell, CircleCheck, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import MetricCard from '../components/MetricCard.vue'
import StatusTag from '../components/StatusTag.vue'
import { fetchAdminEvents, runCheckinReminderScan, runMissedCheckinScan, runNotificationDispatch } from '../services/admin-api'
import type { AdminEventSummary } from '../types/api'
import { formatDateTime } from '../utils/format'

const loading = ref(false)
const events = ref<AdminEventSummary[]>([])

const pendingEvents = computed(() =>
  events.value.filter((event) => ['TRIGGERED', 'NOTIFIED', 'UNREACHABLE'].includes(event.status)).length,
)

const safeConfirmedEvents = computed(() =>
  events.value.filter((event) => event.status === 'SAFE_CONFIRMED').length,
)

const closedEvents = computed(() =>
  events.value.filter((event) => event.status === 'CLOSED').length,
)

const recentEvents = computed(() => events.value.slice(0, 5))

async function loadEvents(): Promise<void> {
  loading.value = true
  try {
    events.value = await fetchAdminEvents()
  } catch (error) {
    const message = error instanceof Error ? error.message : '事件列表加载失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

async function runJob<T extends object>(label: string, action: () => Promise<T>): Promise<void> {
  try {
    const result = await action()
    ElMessage.success(`${label}已执行：${Object.entries(result).map(([key, value]) => `${key}=${value}`).join('，')}`)
    await loadEvents()
  } catch (error) {
    const message = error instanceof Error ? error.message : `${label}执行失败`
    ElMessage.error(message)
  }
}

onMounted(loadEvents)
</script>

<template>
  <div class="dashboard">
    <section class="dashboard__hero soft-panel">
      <div>
        <h2 class="section-title">今日调度节奏</h2>
        <p class="section-caption">
          先提醒，再扫描，再分发。你可以手动触发三个关键任务，也可以从最近事件里直接进入详情。
        </p>
      </div>

      <div class="dashboard__jobs">
        <el-button size="large" @click="runJob('签到提醒扫描', runCheckinReminderScan)">
          <el-icon><Bell /></el-icon>
          触发签到提醒
        </el-button>
        <el-button size="large" type="warning" @click="runJob('失联预警扫描', runMissedCheckinScan)">
          <el-icon><Warning /></el-icon>
          触发失联预警
        </el-button>
        <el-button size="large" type="success" @click="runJob('通知分发', runNotificationDispatch)">
          <el-icon><CircleCheck /></el-icon>
          触发通知分发
        </el-button>
      </div>
    </section>

    <section class="dashboard__metrics">
      <MetricCard label="总事件数" :value="events.length" caption="当前后台已经记录的全部预警事件。" accent="sea" />
      <MetricCard label="待处理" :value="pendingEvents" caption="仍需管理员关注和跟进的事件数量。" accent="coral" />
      <MetricCard label="已确认安全" :value="safeConfirmedEvents" caption="由签到恢复或守护人反馈确认安全的事件。" accent="gold" />
      <MetricCard label="已人工关闭" :value="closedEvents" caption="管理员完成兜底处理并关闭的事件。" accent="sea" />
    </section>

    <section class="soft-panel dashboard__events">
      <div class="dashboard__section-head">
        <div>
          <h2 class="section-title">最近预警事件</h2>
          <p class="section-caption">这里展示最新的 5 条事件，点击可进入完整详情页。</p>
        </div>
        <router-link to="/events">
          <el-button text>查看全部事件</el-button>
        </router-link>
      </div>

      <el-table :data="recentEvents" :loading="loading" row-key="eventId">
        <el-table-column prop="eventId" label="事件 ID" min-width="88" />
        <el-table-column prop="displayName" label="用户" min-width="140" />
        <el-table-column prop="mobileMasked" label="手机号" min-width="120" />
        <el-table-column prop="missedDays" label="未签到天数" min-width="112" />
        <el-table-column label="状态" min-width="120">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="最新签到" min-width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.latestCheckinAt) }}
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">
            {{ formatDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <router-link :to="`/events/${row.eventId}`">
              <el-button text type="primary">查看详情</el-button>
            </router-link>
          </template>
        </el-table-column>
      </el-table>
    </section>
  </div>
</template>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.dashboard__hero,
.dashboard__events {
  padding: 24px;
}

.dashboard__hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.dashboard__jobs {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: flex-end;
}

.dashboard__metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.dashboard__section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

@media (max-width: 1200px) {
  .dashboard__metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .dashboard__hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .dashboard__jobs {
    justify-content: flex-start;
  }
}

@media (max-width: 640px) {
  .dashboard__metrics {
    grid-template-columns: 1fr;
  }

  .dashboard__hero,
  .dashboard__events {
    padding: 18px;
  }
}
</style>
