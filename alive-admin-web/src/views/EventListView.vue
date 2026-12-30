<script setup lang="ts">
import { Refresh, Search, Operation } from '@element-plus/icons-vue'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import EventTable from '../components/EventTable.vue'
import LoadError from '../components/LoadError.vue'
import { eventStatuses } from '../components/status'
import { useResource } from '../components/useResource'
import { fetchEventPage } from '../services/admin-api'

const route = useRoute()
const router = useRouter()
const statuses = { ACTIVE: '全部待处理', ...eventStatuses }
const shortcuts = [
  { label: '全部事件', value: '' },
  { label: '待处理', value: 'ACTIVE' },
  { label: '无法联系', value: 'UNREACHABLE' },
  { label: '已确认安全', value: 'SAFE_CONFIRMED' },
  { label: '已关闭', value: 'CLOSED' },
]
const sizes = [10, 20, 50, 100]
const keyword = ref('')
const status = ref('')
const size = ref(20)
const page = ref(1)
const filtered = computed(() => Boolean(route.query.keyword || route.query.status))

const { data, loading, error, load } = useResource(signal => fetchEventPage({
  page: page.value,
  size: size.value,
  keyword: keyword.value,
  status: status.value,
}, signal))

function search(nextPage = 1) {
  const query = {
    keyword: keyword.value.trim() || undefined,
    status: status.value || undefined,
    page: nextPage === 1 ? undefined : String(nextPage),
    size: size.value === 20 ? undefined : String(size.value),
  }
  const location = { path: '/events', query }
  if (router.resolve(location).fullPath === route.fullPath) {
    load()
  } else {
    router.replace(location)
  }
}

function reset() {
  keyword.value = ''
  status.value = ''
  search()
}

watch(() => route.fullPath, async () => {
  if (route.name !== 'events') return
  const q = route.query
  keyword.value = typeof q.keyword === 'string' ? q.keyword.slice(0, 64) : ''
  status.value = typeof q.status === 'string' && Object.hasOwn(statuses, q.status) ? q.status : ''
  size.value = sizes.includes(Number(q.size)) ? Number(q.size) : 20
  const requestedPage = Number(q.page)
  page.value = Number.isInteger(requestedPage) && requestedPage > 0 && requestedPage <= 2147483647 ? requestedPage : 1
  await load()
  // Closing the last matching event can remove the final page when returning from its detail.
  if (!loading.value && data.value && page.value > 1 && data.value.items.length === 0) {
    search(Math.max(1, Math.ceil(data.value.total / size.value)))
  }
}, { immediate: true })
</script>

<template>
  <div class="stack">
    <header class="cover-title">
      <div>
        <div class="sub"><el-icon aria-hidden="true"><Operation /></el-icon> 事件管理</div>
        <h1>预警事件</h1>
      </div>
      <el-button class="refresh" :loading="loading" :icon="Refresh" @click="search(page)">刷新</el-button>
    </header>
    <section class="panel">
      <div class="shortcuts" role="group" aria-label="快速筛选">
        <button v-for="item in shortcuts" :key="item.value" :aria-pressed="status === item.value"
          @click="status = item.value; search()">
          {{ item.label }}
        </button>
        <span v-if="data && !loading" class="muted" role="status">共 {{ data.total }} 条</span>
      </div>
      <form aria-label="筛选事件" @submit.prevent="search()">
        <div class="keyword">
          <el-icon :size="18" aria-hidden="true"><Search /></el-icon>
          <input
            v-model="keyword"
            type="search"
            aria-label="搜索预警事件"
            placeholder="姓名、脱敏手机号、事件或用户 ID"
            maxlength="64"
          />
        </div>
        <select v-model="status" aria-label="事件状态" @change="search()">
          <option value="">全部状态</option>
          <option v-for="(name, key) in statuses" :key="key" :value="key">{{ name }}</option>
        </select>
        <el-button type="primary" native-type="submit" size="large" :loading="loading">查询</el-button>
        <el-button size="large" @click="reset">重置</el-button>
      </form>
      <LoadError v-if="error" :message="error" @retry="search(page)" />
      <div v-else-if="loading || !data" class="loading" role="status" aria-label="正在加载事件">
        <el-skeleton animated :rows="8" />
      </div>
      <template v-else>
        <EventTable :rows="data.items" :query="route.query" :filtered="filtered" @reset="reset" />
        <div v-if="data.total" class="pagination">
          <select v-model.number="size" aria-label="每页条数" @change="search()">
            <option v-for="n in sizes" :key="n" :value="n">每页 {{ n }} 条</option>
          </select>
          <el-pagination
            layout="prev, pager, next"
            :current-page="page"
            :page-size="size"
            :total="data.total"
            :pager-count="5"
            @update:current-page="search"
          />
        </div>
      </template>
    </section>
  </div>
</template>

<style scoped>
.cover-title { min-height: 108px; padding-top: 14px; }
.shortcuts { display: flex; align-items: center; padding: 0 22px; gap: 26px; border-bottom: 1px solid var(--line); }
.shortcuts button { padding: 20px 0 16px; font-weight: 550; color: var(--muted); border-bottom: 3px solid transparent; }
.shortcuts button[aria-pressed=true] { color: var(--teal); border-color: var(--teal); }
.shortcuts button:hover { color: var(--teal); }
.shortcuts span { margin-left: auto; font-size: 13px; }
@media (max-width: 740px) {
  .shortcuts { overflow-x: auto; gap: 18px; padding: 0 16px; white-space: nowrap; font-size: 13px; }
  .shortcuts button { padding: 16px 0 12px; }
  .cover-title { min-height: 94px; }
}
form, .pagination { display: flex; gap: 12px; padding: 20px 22px; align-items: center; }
.keyword { flex: 1; position: relative; }
.keyword .el-icon { position: absolute; left: 14px; top: 11px; color: var(--muted); }
input { width: 100%; padding-left: 40px; }
form select { min-width: 170px; }
.pagination { justify-content: space-between; border-top: 1px solid var(--line); }
@media (max-width: 740px) {
  form { display: grid; gap: 10px; padding: 16px; grid-template-columns: minmax(0, 1fr) auto auto; }
  .keyword { grid-column: 1/-1; }
  form select { min-width: 0; padding: 0 4px; }
  .el-button { padding-inline: 14px; }
  .pagination { padding: 16px 4px; flex-direction: column-reverse; }
  .pagination :deep(.el-pager li) { min-width: 28px; }
}
</style>
