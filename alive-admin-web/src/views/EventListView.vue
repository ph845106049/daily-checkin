<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import StatusTag from '../components/StatusTag.vue'
import { fetchAdminEvents } from '../services/admin-api'
import type { AdminEventSummary } from '../types/api'
import { formatDate, formatDateTime } from '../utils/format'

const loading = ref(false)
const keyword = ref('')
const selectedStatus = ref('ALL')
const events = ref<AdminEventSummary[]>([])
const statusOptions = ['ALL', 'TRIGGERED', 'NOTIFIED', 'UNREACHABLE', 'SAFE_CONFIRMED', 'CLOSED']

const filteredEvents = computed(() =>
  events.value.filter((event) => {
    const matchesStatus = selectedStatus.value === 'ALL' || event.status === selectedStatus.value
    const value = keyword.value.trim().toLowerCase()
    const matchesKeyword =
      !value ||
      [event.displayName, event.mobileMasked, String(event.eventId), String(event.userId)]
        .join(' ')
        .toLowerCase()
        .includes(value)
    return matchesStatus && matchesKeyword
  }),
)

async function loadEvents(): Promise<void> {
  loading.value = true
  try {
    events.value = await fetchAdminEvents()
  } catch (error) {
    const message = error instanceof Error ? error.message : '事件加载失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

onMounted(loadEvents)
</script>

<template>
  <div class="events-page soft-panel">
    <div class="events-page__head">
      <div>
        <h2 class="section-title">预警事件中心</h2>
        <p class="section-caption">支持按状态和关键词过滤，便于管理员快速锁定需要处理的事件。</p>
      </div>
      <el-button plain @click="loadEvents">刷新列表</el-button>
    </div>

    <div class="events-page__filters">
      <el-input v-model="keyword" :prefix-icon="Search" clearable placeholder="搜索事件 ID、用户 ID、姓名、手机号" />
      <el-select v-model="selectedStatus" placeholder="按状态筛选">
        <el-option v-for="item in statusOptions" :key="item" :label="item" :value="item" />
      </el-select>
    </div>

    <el-table :data="filteredEvents" :loading="loading" row-key="eventId">
      <el-table-column prop="eventId" label="事件 ID" width="100" />
      <el-table-column prop="userId" label="用户 ID" width="100" />
      <el-table-column prop="displayName" label="用户" min-width="140" />
      <el-table-column prop="mobileMasked" label="手机号" min-width="120" />
      <el-table-column prop="missedDays" label="未签到天数" min-width="112" />
      <el-table-column label="状态" min-width="120">
        <template #default="{ row }">
          <StatusTag :status="row.status" />
        </template>
      </el-table-column>
      <el-table-column label="事件日期" min-width="132">
        <template #default="{ row }">
          {{ formatDate(row.eventDate) }}
        </template>
      </el-table-column>
      <el-table-column label="最近签到" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.latestCheckinAt) }}
        </template>
      </el-table-column>
      <el-table-column prop="guardianCount" label="守护人" width="90" />
      <el-table-column prop="notificationCount" label="通知数" width="90" />
      <el-table-column label="创建时间" min-width="170">
        <template #default="{ row }">
          {{ formatDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <router-link :to="`/events/${row.eventId}`">
            <el-button text type="primary">查看</el-button>
          </router-link>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.events-page {
  padding: 24px;
}

.events-page__head,
.events-page__filters {
  display: flex;
  gap: 16px;
}

.events-page__head {
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 18px;
}

.events-page__filters {
  margin-bottom: 18px;
}

.events-page__filters > *:first-child {
  flex: 1;
}

.events-page__filters > *:last-child {
  width: 200px;
}

@media (max-width: 720px) {
  .events-page {
    padding: 18px;
  }

  .events-page__head,
  .events-page__filters {
    flex-direction: column;
  }

  .events-page__filters > *:last-child {
    width: 100%;
  }
}
</style>
