<script setup lang="ts">
import { ArrowLeft, CircleCheck } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import StatusTag from '../components/StatusTag.vue'
import { closeAdminEvent, fetchAdminEventDetail } from '../services/admin-api'
import type { AdminEventDetail } from '../types/api'
import { formatDate, formatDateTime } from '../utils/format'

const props = defineProps<{
  eventId: string
}>()

const router = useRouter()
const loading = ref(false)
const closing = ref(false)
const eventDetail = ref<AdminEventDetail | null>(null)

const canClose = computed(() => Boolean(eventDetail.value && eventDetail.value.status !== 'CLOSED'))

async function loadDetail(): Promise<void> {
  loading.value = true
  try {
    eventDetail.value = await fetchAdminEventDetail(Number(props.eventId))
  } catch (error) {
    const message = error instanceof Error ? error.message : '事件详情加载失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

async function closeEvent(): Promise<void> {
  closing.value = true
  try {
    eventDetail.value = await closeAdminEvent(Number(props.eventId))
    ElMessage.success('事件已关闭')
  } catch (error) {
    const message = error instanceof Error ? error.message : '关闭事件失败'
    ElMessage.error(message)
  } finally {
    closing.value = false
  }
}

watch(() => props.eventId, loadDetail)
onMounted(loadDetail)
</script>

<template>
  <div class="detail-page">
    <section class="soft-panel detail-page__hero">
      <div class="detail-page__hero-main">
        <el-button text @click="router.push('/events')">
          <el-icon><ArrowLeft /></el-icon>
          返回事件列表
        </el-button>

        <div v-if="eventDetail" class="detail-page__title-wrap">
          <div>
            <p class="detail-page__eyebrow">Event #{{ eventDetail.eventId }}</p>
            <h2 class="section-title">{{ eventDetail.displayName }} 的安全事件</h2>
            <p class="section-caption">
              用户 {{ eventDetail.mobileMasked }}，连续 {{ eventDetail.missedDays }} 天未签到。
            </p>
          </div>
          <StatusTag :status="eventDetail.status" />
        </div>
      </div>

      <el-button v-if="canClose" type="primary" size="large" :loading="closing" @click="closeEvent">
        <el-icon><CircleCheck /></el-icon>
        关闭事件
      </el-button>
    </section>

    <el-skeleton v-if="loading && !eventDetail" :rows="10" animated class="soft-panel detail-page__skeleton" />

    <template v-else-if="eventDetail">
      <section class="detail-grid">
        <article class="soft-panel detail-card">
          <h3 class="detail-card__title">事件概览</h3>
          <dl class="info-grid">
            <div>
              <dt>事件日期</dt>
              <dd>{{ formatDate(eventDetail.eventDate) }}</dd>
            </div>
            <div>
              <dt>最近签到</dt>
              <dd>{{ formatDateTime(eventDetail.latestCheckinAt) }}</dd>
            </div>
            <div>
              <dt>创建时间</dt>
              <dd>{{ formatDateTime(eventDetail.createdAt) }}</dd>
            </div>
            <div>
              <dt>更新时间</dt>
              <dd>{{ formatDateTime(eventDetail.updatedAt) }}</dd>
            </div>
            <div>
              <dt>守护人数</dt>
              <dd>{{ eventDetail.guardianCount }}</dd>
            </div>
            <div>
              <dt>通知任务</dt>
              <dd>{{ eventDetail.notificationCount }}</dd>
            </div>
          </dl>
        </article>

        <article class="soft-panel detail-card">
          <h3 class="detail-card__title">守护人关系</h3>
          <el-table :data="eventDetail.guardians" empty-text="暂无守护人数据">
            <el-table-column prop="guardianName" label="姓名" min-width="120" />
            <el-table-column prop="relationType" label="关系" min-width="100" />
            <el-table-column prop="mobileMasked" label="手机号" min-width="120" />
            <el-table-column label="状态" min-width="120">
              <template #default="{ row }">
                <StatusTag :status="row.status" />
              </template>
            </el-table-column>
            <el-table-column label="验证时间" min-width="160">
              <template #default="{ row }">
                {{ formatDateTime(row.verifiedAt) }}
              </template>
            </el-table-column>
          </el-table>
        </article>
      </section>

      <section class="detail-grid detail-grid--single">
        <article class="soft-panel detail-card">
          <h3 class="detail-card__title">最近签到记录</h3>
          <el-table :data="eventDetail.recentCheckins" empty-text="暂无签到记录">
            <el-table-column prop="checkinDate" label="日期" min-width="120" />
            <el-table-column label="签到时间" min-width="170">
              <template #default="{ row }">
                {{ formatDateTime(row.checkinTime) }}
              </template>
            </el-table-column>
            <el-table-column prop="messageText" label="附言" min-width="220" />
          </el-table>
        </article>

        <article class="soft-panel detail-card">
          <h3 class="detail-card__title">通知任务明细</h3>
          <el-table :data="eventDetail.notifications" empty-text="暂无通知任务">
            <el-table-column prop="id" label="任务 ID" width="96" />
            <el-table-column prop="receiverType" label="接收方类型" min-width="120" />
            <el-table-column prop="receiverTarget" label="接收目标" min-width="160" />
            <el-table-column prop="templateCode" label="模板" min-width="180" />
            <el-table-column label="发送状态" min-width="120">
              <template #default="{ row }">
                <StatusTag :status="row.sendStatus" />
              </template>
            </el-table-column>
            <el-table-column prop="retryCount" label="重试" width="76" />
            <el-table-column label="发送时间" min-width="170">
              <template #default="{ row }">
                {{ formatDateTime(row.sentAt) }}
              </template>
            </el-table-column>
            <el-table-column label="失败原因" min-width="220">
              <template #default="{ row }">
                {{ row.failureReason || '-' }}
              </template>
            </el-table-column>
          </el-table>
        </article>
      </section>
    </template>
  </div>
</template>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.detail-page__hero,
.detail-page__skeleton,
.detail-card {
  padding: 24px;
}

.detail-page__hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.detail-page__hero-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-page__title-wrap {
  display: flex;
  align-items: flex-start;
  gap: 16px;
  justify-content: space-between;
}

.detail-page__eyebrow {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--alive-ink-soft);
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.detail-grid--single {
  grid-template-columns: 1fr;
}

.detail-card__title {
  margin: 0 0 16px;
  font-size: 22px;
  letter-spacing: -0.04em;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  margin: 0;
}

.info-grid dt {
  margin: 0 0 6px;
  color: var(--alive-ink-soft);
  font-size: 13px;
}

.info-grid dd {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

@media (max-width: 1080px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .detail-page__hero,
  .detail-card,
  .detail-page__skeleton {
    padding: 18px;
  }

  .detail-page__hero,
  .detail-page__title-wrap {
    flex-direction: column;
    align-items: flex-start;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
