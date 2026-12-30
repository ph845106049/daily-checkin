<script setup lang="ts">
import { ArrowRight, CircleCheck, CircleClose, Files, Refresh, Warning } from '@element-plus/icons-vue'
import { computed, onMounted, onScopeDispose, ref } from 'vue'
import EventTable from '../components/EventTable.vue'
import JobPanel from '../components/JobPanel.vue'
import LoadError from '../components/LoadError.vue'
import MetricCard from '../components/MetricCard.vue'
import TrendPanel from '../components/TrendPanel.vue'
import { useResource } from '../components/useResource'
import { fetchEventPage, fetchEventStats } from '../services/admin-api'

const { data: stats, loading, error, updatedAt, load } = useResource(fetchEventStats)
const filter = ref('')
const filters = [
  { value: '', label: '最新' },
  { value: 'ACTIVE', label: '待处理' },
  { value: 'UNREACHABLE', label: '无法联系' },
]
const recent = useResource(signal => fetchEventPage({ page: 1, size: 6, status: filter.value }, signal))
const auto = ref(false)
const date = ref(new Date())
const dateLabel = computed(() => date.value.toLocaleDateString('zh-CN', {
  month: 'long', day: 'numeric', weekday: 'long',
}))
const priority = computed(() => {
  const data = stats.value
  if (!data) return null
  if (data.unreachable) return { status: 'UNREACHABLE', label: data.unreachable + ' 起无法联系，优先跟进' }
  if (data.active) return { status: 'ACTIVE', label: '查看待处理预警' }
  return { status: '', label: '查看全部事件' }
})

function refresh() {
  date.value = new Date()
  load()
  recent.load()
}

function selectFilter(value: string) {
  if (filter.value === value) return
  filter.value = value
  recent.load()
}

let timer: number
onMounted(() => {
  refresh()
  timer = window.setInterval(() => {
    if (auto.value && !document.hidden && !loading.value && !recent.loading.value) refresh()
  }, 60000)
})
onScopeDispose(() => clearInterval(timer))
</script>

<template>
  <div class="stack dashboard">
    <header class="cover-title">
      <div>
        <div class="sub"><span aria-hidden="true">✦</span> {{ dateLabel }}</div>
        <h1 v-if="!stats">守护工作台</h1>
        <h1 v-else-if="stats.active">当前有 <em>{{ stats.active.toLocaleString('zh-CN') }}</em> 起待处理预警</h1>
        <h1 v-else>当前没有待处理预警</h1>
        <router-link v-if="priority" class="priority" :to="{ path: '/events', query: { status: priority.status || undefined } }">
          {{ priority.label }} <el-icon aria-hidden="true"><ArrowRight /></el-icon>
        </router-link>
      </div>
    </header>
    <LoadError v-if="error" class="panel" :message="error" @retry="load" />
    <section v-else-if="stats" class="metrics" aria-label="累计预警统计">
      <MetricCard :total="stats.total" label="全部事件" :value="stats.total" :icon="Files" />
      <MetricCard :total="stats.total" label="待处理" :value="stats.active" :icon="Warning" status="ACTIVE" />
      <MetricCard :total="stats.total" label="已确认安全" :value="stats.safeConfirmed" :icon="CircleCheck" status="SAFE_CONFIRMED" />
      <MetricCard :total="stats.total" label="已关闭" :value="stats.closed" :icon="CircleClose" status="CLOSED" />
    </section>
    <div v-else class="loading panel" role="status" aria-label="正在加载统计">
      <el-skeleton animated :rows="2" />
    </div>
    <div class="tools">
      <span class="eyebrow">事件动态</span>
      <span v-if="stats" class="muted updated">更新于 {{ updatedAt }}</span>
      <label><input v-model="auto" type="checkbox" role="switch" />每分钟刷新</label>
      <el-button text :icon="Refresh" :loading="loading || recent.loading.value" @click="refresh">刷新</el-button>
    </div>
    <div v-if="stats?.failedNotifications" role="alert" class="failed">
      当前有 {{ stats.failedNotifications }} 条预警通知发送失败，请核查通知记录。
    </div>
    <div class="main-grid">
      <section class="panel recent">
        <div class="section-head">
          <h2>最近预警</h2>
          <div class="filters" role="group" aria-label="最近预警范围">
            <button v-for="item in filters" :key="item.value" :aria-pressed="filter === item.value"
              @click="selectFilter(item.value)">{{ item.label }}</button>
          </div>
          <router-link class="link" :to="{ path: '/events', query: { status: filter || undefined } }">
            查看全部 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
        <LoadError v-if="recent.error.value" :message="recent.error.value" @retry="recent.load" />
        <EventTable v-else-if="recent.data.value" :rows="recent.data.value.items" compact
          :filtered="Boolean(filter)" @reset="selectFilter('')" />
        <div v-else class="loading" role="status" aria-label="正在加载事件">
          <el-skeleton animated :rows="6" />
        </div>
      </section>
      <div class="stack side">
        <TrendPanel v-if="stats" :days="stats.trend" />
        <JobPanel :notifications="stats?.notifications" @refresh="refresh" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.dashboard { gap: 18px; }
.cover-title { min-height: 252px; padding-top: 4px; }
.cover-title .sub { font-size: 15px; margin-bottom: 12px; }
.sub span { font-size: 18px; color: var(--amber); }
.cover-title h1 { font-size: clamp(32px,3.05vw,48px); letter-spacing: .005em; line-height: 1.26; }
.eyebrow { margin-right: auto; display: inline-flex; align-items:center; gap:10px; color:var(--ink); font-size: 18px; font-weight: 650; }
.eyebrow::before { content:''; width:4px;height:17px;background:linear-gradient(#95cdff,#9985fd);border-radius:3px; }
h1 em { font-style: normal; color: var(--amber); font-size: 1.24em; line-height: 1; font-weight: 720; }
.priority {
  margin-top: 23px; display: inline-flex; align-items: center; gap: 12px; color: var(--banner-ink);
  font-weight: 550; padding: 10px 17px; font-size: 14px; border-radius: 24px;
  border: 1px solid color-mix(in srgb, var(--banner-ink) 23%, transparent);
  background: color-mix(in srgb, var(--banner-ink) 8%, transparent);
  backdrop-filter: blur(12px); transition: background .25s;
}
.priority::before { content:''; width:7px; height:7px; border-radius:50%; background:var(--amber);
  box-shadow:0 0 0 4px #fcb6721f,0 0 12px #ffb0638c; }
.priority:hover { background: color-mix(in srgb,var(--banner-ink) 18%, transparent); }
.priority .el-icon { transition: transform .2s; }
.priority:hover .el-icon { transform: translateX(3px); }
.metrics { display: grid; gap: 16px; grid-template-columns: repeat(4, minmax(0, 1fr)); }
.tools { display: flex; align-items: center; justify-content: flex-end; gap: 20px; color: var(--muted); font-size: 13px; margin: 9px 0 -2px; }
.tools label { display: flex; gap: 7px; align-items: center; cursor: pointer; }
.tools input { cursor: pointer; margin: 0; appearance: none; padding: 0; height: 18px; width: 32px; display: grid; align-items: center;
  border-radius: 16px; border:0; background:color-mix(in srgb, var(--muted) 42%, transparent);
}
.tools input::before { content: ''; display:block; width:12px; height:12px; margin-left:3px; background:white; border-radius:50%; transition:transform .2s; }
.tools input:checked { background: #536fe4; }
.tools input:checked::before { transform: translateX(14px); }
.tools .el-button { padding: 0 3px; font-size: 13px; }
.failed { background: color-mix(in srgb,var(--red) 13%,transparent); color: var(--red); padding: 13px 18px; font-weight: 600; border-radius: 12px; }
.main-grid { display: grid; gap: 22px; grid-template-columns: minmax(0, 2.05fr) minmax(360px, 1fr); align-items: start; }
.side { gap: 18px; }
.section-head { padding-block: 18px; }
.filters { display: flex; padding: 4px; background: var(--surface); border-radius: 10px; gap: 2px; margin-right: auto; margin-left: 8px; }
.filters button { padding: 5px 14px; border-radius: 7px; color: var(--muted); font-size: 13px; }
.filters button[aria-pressed=true] { background: var(--panel); color: var(--teal); font-weight: 650; box-shadow: 0 1px 4px #1234441a; }
.filters button:hover { color: var(--teal); }
@media (max-width: 1070px) {
  .cover-title { min-height: 23vw; }
  .main-grid { grid-template-columns: minmax(0, 1fr); }
  .side { grid-template-columns: repeat(2,minmax(0,1fr)); align-items: start; }
}
@media (max-width: 740px) {
  .cover-title { min-height: 210px; padding-top: 0; }
  .metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dashboard { gap: 14px; }
  .main-grid, .side { gap: 16px; grid-template-columns: minmax(0,1fr); }
  .tools { gap: 12px; font-size: 12px; }
  .filters { order: 2; width: 100%; margin: 0; }
  .filters button { flex: 1; padding-inline: 2px; }
  .priority { margin-top: 10px; }
  .cover-title h1 { font-size: 26px; }
  .eyebrow { font-size: 15px; gap: 7px; }
  .metrics { gap: 10px; }
  .updated { display:none; }
}
@media (max-width: 570px) {
  .cover-title { padding: calc(40vw - 12px) 0 6px 4px; }
  .cover-title .sub { display: none; }
  .priority { font-size: 13px; padding: 7px 14px; }
  .cover-title h1 { text-shadow: 0 1px 15px var(--art-left); }
}

</style>
