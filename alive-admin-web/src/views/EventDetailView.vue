<script setup lang="ts">
import { ArrowLeft, Calendar, CircleCheck, Refresh, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onScopeDispose, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import EventTimeline from '../components/EventTimeline.vue'
import HarborPanorama from '../components/HarborPanorama.vue'
import LoadError from '../components/LoadError.vue'
import StatusTag from '../components/StatusTag.vue'
import { useResource } from '../components/useResource'
import { closeAdminEvent, fetchAdminEventDetail } from '../services/admin-api'
import { formatDate, formatDateTime } from '../utils/format'

const props = defineProps<{ eventId: string }>()
const route = useRoute()
const closing = ref(false)
const { data: detail, error, loading, load } = useResource(async (signal) => {
  const id = Number(props.eventId)
  if (!Number.isSafeInteger(id)) throw new Error('事件编号无效')
  return fetchAdminEventDetail(id, signal)
})
const canClose = computed(() => detail.value && !['CLOSED', 'SAFE_CONFIRMED'].includes(detail.value.status))
watch(() => props.eventId, load, { immediate: true })

let disposed = false
onScopeDispose(() => { disposed = true })

async function closeEvent() {
  const event = detail.value
  if (!event || !canClose.value || loading.value || closing.value) return
  closing.value = true
  try {
    await ElMessageBox.confirm(
      `确认已跟进 ${event.displayName} 的预警？关闭后，此事件将退出待处理列表，无法重新打开。`,
      `关闭事件 #${event.eventId}？`,
      { type: 'warning', confirmButtonText: '确认关闭', cancelButtonText: '取消' },
    )
  } catch {
    closing.value = false
    return
  }
  try {
    if (disposed || event !== detail.value || loading.value) return
    const result = await closeAdminEvent(event.eventId)
    if (disposed || event !== detail.value || loading.value) return
    detail.value = result
    if (result.status === 'CLOSED') ElMessage.success('事件已关闭')
    else ElMessage.info('事件状态已变更，已更新详情')
  } catch (e) {
    if (!disposed) ElMessage.error(e instanceof Error ? e.message : '关闭事件失败')
  } finally {
    closing.value = false
  }
}
</script>

<template>
  <div class="stack">
    <div class="page-head breadcrumbs">
      <router-link class="link" :to="{ path: '/events', query: route.query }">
        <el-icon><ArrowLeft /></el-icon> 返回事件列表
      </router-link>
      <time v-if="detail && !error && !loading" :datetime="detail.updatedAt">更新于 {{ formatDateTime(detail.updatedAt) }}</time>
    </div>
    <LoadError v-if="error" class="panel" :message="error" @retry="load" />
    <div v-else-if="loading || !detail" class="panel loading" role="status" aria-label="正在加载详情">
      <el-skeleton animated :rows="10" />
    </div>
    <template v-else>
      <header class="page-head titlebar">
        <div class="row title">
          <h1>预警事件 <span>#{{ detail.eventId }}</span></h1>
          <StatusTag :status="detail.status" />
        </div>
        <div class="row actions">
          <el-button size="large" :icon="Refresh" :loading="loading" :disabled="closing" @click="load">刷新</el-button>
          <el-button
            v-if="canClose"
            type="primary"
            size="large"
            :icon="CircleCheck"
            :loading="closing"
            @click="closeEvent"
          >关闭事件</el-button>
        </div>
      </header>

      <div class="columns">
        <div class="stack dossier">
          <section class="panel profile" aria-label="用户档案">
            <div class="identity">
              <HarborPanorama class="portrait-art" />
              <span class="avatar" aria-hidden="true">
                {{ Array.from(detail.displayName)[0] }}
                <svg viewBox="0 0 20 20" fill="currentColor">
                  <path d="M10 0Q11 9 20 10Q11 11 10 20Q9 11 0 10Q9 9 10 0Z" />
                </svg>
              </span>
              <div class="bio">
                <h2>{{ detail.displayName }}</h2>
                <p>{{ detail.mobileMasked }} <span>用户 ID {{ detail.userId }}</span></p>
              </div>
            </div>
            <dl class="overview">
              <div>
                <dt>连续未签到</dt>
                <dd class="missed" :class="{ active: canClose }">
                  <strong>{{ detail.missedDays }}</strong> 天
                </dd>
              </div>
              <div>
                <dt>最近签到</dt>
                <dd class="latest">{{ detail.latestCheckinAt ? formatDateTime(detail.latestCheckinAt) : '暂无记录' }}</dd>
              </div>
            </dl>
          </section>

          <section class="panel records">
            <header class="section-head">
              <h2><el-icon aria-hidden="true"><User /></el-icon>守护人关系</h2>
              <span class="muted">已绑定 {{ detail.guardianCount }} 人</span>
            </header>
            <p v-if="!detail.guardians.length" class="empty">暂无守护人记录</p>
            <article v-for="guardian in detail.guardians" :key="guardian.id" class="entry">
              <div class="row">
                <h3>{{ guardian.guardianName }} <span>{{ guardian.relationType }}</span></h3>
                <StatusTag :status="guardian.status" pending-label="待验证" />
              </div>
              <p>{{ guardian.mobileMasked }}</p>
              <p v-if="guardian.verifiedAt" class="secondary">验证于 {{ formatDateTime(guardian.verifiedAt) }}</p>
            </article>
          </section>

          <section class="panel records">
            <header class="section-head">
              <h2><el-icon aria-hidden="true"><Calendar /></el-icon>最近签到记录</h2>
              <span v-if="detail.recentCheckins.length" class="muted">{{ detail.recentCheckins.length }} 条</span>
            </header>
            <p v-if="!detail.recentCheckins.length" class="empty">暂无签到记录</p>
            <article v-for="item in detail.recentCheckins" :key="item.id" class="entry checkin">
              <div class="row">
                <h3>{{ formatDate(item.checkinDate) }}</h3>
                <time :datetime="item.checkinTime">
                  签到于 {{ formatDateTime(item.checkinTime).replace(formatDate(item.checkinDate) + ' ', '') }}
                </time>
              </div>
              <p :class="{ muted: !item.messageText }">{{ item.messageText || '无附言' }}</p>
            </article>
          </section>
        </div>
        <EventTimeline :event="detail" />
      </div>
    </template>
  </div>
</template>

<style scoped>
.breadcrumbs { margin-bottom: -6px; gap: 6px; }
.breadcrumbs time { font-size: 13px; }
.titlebar { gap: 12px 20px; }
.title { flex-wrap: wrap; }
.title h1 { color: var(--ink); overflow-wrap: anywhere; }
.title h1 span { margin-left: 3px; color: var(--teal); font-weight: 500; }
.columns {
  display: grid;
  gap: 22px;
  grid-template-columns: minmax(336px, 1fr) minmax(0, 1.9fr);
  align-items: start;
}
.profile { overflow: hidden; }
.identity {
  position: relative;
  isolation: isolate;
  display: flex;
  align-items: center;
  gap: 14px;
  min-height: clamp(140px, 12.8vw, 185px);
  padding: 22px;
  background: var(--art-left);
  color: var(--banner-ink);
  overflow: hidden;
}
.identity .portrait-art {
  position: absolute;
  z-index: -2;
  inset: 0;
  height: 100%;
  width: 100%;
}
.identity::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, color-mix(in srgb, var(--art-left) 80%, transparent),
    color-mix(in srgb, var(--art-left) 65%, transparent) 38%, transparent 62%);
  z-index: -1;
}
.avatar {
  position: relative;
  width: 50px;
  height: 50px;
  display: grid;
  place-items: center;
  flex: none;
  background: linear-gradient(145deg, #ecdfff, #b8c9ff 60%, #92d6ff);
  box-shadow: 0 0 0 5px #cbd5ff18, 0 0 28px #a4b7ff35;
  border: 1px solid #ffffffa6;
  color: #233264;
  border-radius: 50%;
  font-size: 22px;
  font-weight: 650;
}
.avatar svg { position: absolute; width: 17px; color: #fff0da; top: -5px; right: -5px; }
.bio { min-width: 0; max-width: 38%; text-shadow: 0 1px 6px var(--art-left); }
.bio h2 { font-size: 22px; line-height: 1.28; }
.bio p { margin-top: 5px; color: var(--banner-ink); font-size: 14px; }
.bio p span { display: block; color: var(--banner-muted); font-size: 12px; }
.overview { display: grid; grid-template-columns: 1fr 1.42fr; gap: 16px; padding: 22px; }
.overview div + div { border-left: 1px solid var(--line); padding-left: 20px; }
dt { color: var(--muted); font-size: 13px; margin-bottom: 6px; }
dd { font-weight: 600; }
.missed { color: var(--teal); }
.missed.active { color: var(--amber); }
.missed strong { font-size: 32px; line-height: 1.18; }
.latest { display: flex; align-items: center; min-height: 38px; font-size: 15px; }
.records { padding: 0 22px; }
.section-head { padding: 20px 0 18px; gap: 8px; }
.section-head h2 { display: flex; align-items: center; gap: 10px; font-size: 17px; }
.section-head .el-icon { color: var(--teal); font-size: 19px; }
.section-head span, .entry h3 span, time { color: var(--muted); font-weight: 400; font-size: 13px; }
.entry { border-top: 1px solid var(--line); padding: 16px 0; }
.entry .row { justify-content: space-between; flex-wrap: wrap; gap: 5px 10px; margin-bottom: 6px; }
.entry h3 span { margin-left: 6px; }
.empty { color: var(--muted); padding: 0 0 22px; }
.checkin p { white-space: pre-wrap; }
@media (max-width: 860px) {
  .columns { grid-template-columns: minmax(0, 1fr); gap: 16px; }
  .dossier { display: contents; }
  .records { order: 1; }
  .identity { min-height: clamp(128px, 36vw, 210px); }
  .identity :deep(.sea) { background-position: center 25%; }
}
@media (max-width: 580px) {
  .titlebar { gap: 14px; }
  .title { flex: 0 0 100%; }
  .title h1 { font-size: 22px; }
  .titlebar .actions { flex: 1; }
  .actions .el-button { flex: 1; padding-inline: 10px; }
  .breadcrumbs time { font-size: 12px; }
  .records { padding: 0 16px; }
  .identity { padding: 18px; gap: 11px; }
  .avatar { width: 42px; height: 42px; font-size: 19px; }
  .bio h2 { font-size: 20px; }
  .overview { padding: 16px; gap: 10px; }
  .overview div + div { padding-left: 12px; }
  .latest { font-size: 14px; line-height: 1.45; }
}
@media (max-width: 360px) {
  .identity { padding: 14px; gap: 9px; }
  .identity :deep(.sea) { background-position: left center; }
  .avatar { width: 36px; height: 36px; }
  .bio p { font-size: 13px; }
}
</style>
