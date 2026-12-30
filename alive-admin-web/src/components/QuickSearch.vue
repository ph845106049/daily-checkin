<script setup lang="ts">
import { ArrowRight, Bell, Close, DataBoard, List, Phone, Search } from '@element-plus/icons-vue'
import { computed, onBeforeUnmount, onMounted, ref, useId, watch, type Component } from 'vue'
import { useRoute, useRouter, type RouteLocationRaw } from 'vue-router'
import { fetchEventPage } from '../services/admin-api'
import { useAuthStore } from '../stores/auth'
import type { AdminEventPage } from '../types/api'
import { readAdminToken } from '../utils/session'
import StatusTag from './StatusTag.vue'

interface Choice {
  label: string
  to: RouteLocationRaw
  icon?: Component
  detail?: string
  status?: string
}

const shortcuts: Choice[] = [
  { label: '全部事件', icon: List, to: '/events' },
  { label: '待处理', icon: Bell, to: '/events?status=ACTIVE' },
  { label: '无法联系', icon: Phone, to: '/events?status=UNREACHABLE' },
  { label: '首页', icon: DataBoard, to: '/dashboard' },
]
const shortcut = /Mac|iPhone|iPad/.test(navigator.platform) ? '⌘ K' : 'Ctrl K'
const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const id = useId()
const dialog = ref<HTMLDialogElement>()
const input = ref<HTMLInputElement>()
const list = ref<HTMLUListElement>()
const keyword = ref('')
const term = computed(() => keyword.value.trim().replace(/^#(?=\d+$)/, ''))
const index = ref(0)
const result = ref<AdminEventPage>()
const error = ref('')
const retry = ref(0)
const loading = computed(() => Boolean(term.value && !result.value && !error.value))

const choices = computed<Choice[]>(() => {
  if (!term.value) return shortcuts
  if (!result.value) return []
  const query = { keyword: term.value }
  const items: Choice[] = result.value.items.map(event => ({
    label: event.displayName,
    detail: `#${event.eventId} · ${event.mobileMasked}`,
    status: event.status,
    to: { path: '/events/' + event.eventId, query },
  }))
  if (items.length) {
    items.push({ label: `查看全部 ${result.value.total} 条结果`, icon: List, to: { path: '/events', query } })
  }
  return items
})

function close() {
  dialog.value?.close()
  keyword.value = ''
  index.value = 0
}

function authorized() {
  if (auth.isAuthenticated && readAdminToken()) return true
  close()
  void router.replace({ path: '/login', query: { redirect: route.fullPath } })
  return false
}

function open() {
  if (!dialog.value || !authorized()) return
  if (!dialog.value.open) dialog.value.showModal()
  input.value?.focus()
  input.value?.select()
}

function hotkey(e: KeyboardEvent) {
  if (e.defaultPrevented || e.isComposing || e.altKey || e.shiftKey ||
    !(e.ctrlKey || e.metaKey) || e.key.toLowerCase() !== 'k') return
  // Do not stack dialogs over a pending confirmation.
  if (!dialog.value?.open && document.querySelector('dialog[open], [aria-modal="true"]')) return
  e.preventDefault()
  if (!e.repeat) open()
}

function choose(choice: Choice) {
  if (!authorized()) return
  close()
  void router.push(choice.to)
}

function navigate(e: KeyboardEvent) {
  if (e.isComposing || e.keyCode === 229) return
  if (e.key === 'Enter') {
    e.preventDefault()
    const choice = choices.value[index.value]
    if (choice) choose(choice)
    else if (loading.value) choose({ label: term.value, to: { path: '/events', query: { keyword: term.value } } })
    else if (error.value) retry.value++
    return
  }
  if (e.key !== 'ArrowDown' && e.key !== 'ArrowUp') return
  e.preventDefault()
  const count = choices.value.length
  if (!count) return
  index.value = (index.value + (e.key === 'ArrowDown' ? 1 : -1) + count) % count
  list.value?.children[index.value]?.scrollIntoView({ block: 'nearest' })
}

watch([term, retry], ([text], _, cleanup) => {
  result.value = undefined
  error.value = ''
  index.value = 0
  if (list.value) list.value.scrollTop = 0
  if (!text) return
  const controller = new AbortController()
  const timer = window.setTimeout(async () => {
    if (!authorized()) return
    try {
      const page = await fetchEventPage({ keyword: text, page: 1, size: 5 }, controller.signal)
      if (!controller.signal.aborted) result.value = page
    } catch (e) {
      if (!controller.signal.aborted) error.value = e instanceof Error ? e.message : '搜索失败，请重试。'
    }
  }, 220)
  cleanup(() => {
    window.clearTimeout(timer)
    controller.abort()
  })
}, { flush: 'sync' })

watch([() => route.fullPath, () => auth.accessToken], close)
onMounted(() => window.addEventListener('keydown', hotkey))
onBeforeUnmount(() => {
  window.removeEventListener('keydown', hotkey)
  close()
})
</script>

<template>
  <button v-if="auth.isAuthenticated" class="launcher" type="button" aria-label="快捷搜索"
    aria-haspopup="dialog" aria-keyshortcuts="Control+k Meta+k" :title="'快捷搜索 (' + shortcut + ')'" @click="open">
    <el-icon :size="17" aria-hidden="true"><Search /></el-icon>
    <span>搜索</span><kbd>{{ shortcut }}</kbd>
  </button>
  <Teleport to="body">
    <dialog ref="dialog" class="quick-search" aria-label="快捷搜索" @cancel.prevent="close" @click.self="close">
      <div class="field">
        <el-icon :size="21" aria-hidden="true"><Search /></el-icon>
        <input ref="input" v-model="keyword" autofocus maxlength="64" autocomplete="off" spellcheck="false"
          role="combobox" aria-label="搜索事件" aria-autocomplete="list" enterkeyhint="search"
          :aria-expanded="Boolean(choices.length)" :aria-controls="id"
          :aria-activedescendant="choices.length ? id + '-' + index : undefined"
          placeholder="姓名、手机尾号、事件或用户 ID" @keydown="navigate" />
        <button class="dismiss" type="button" aria-label="关闭搜索" @click="close">
          <kbd>Esc</kbd><el-icon :size="20" aria-hidden="true"><Close /></el-icon>
        </button>
      </div>
      <div aria-live="polite" class="notice" :class="{ empty: !choices.length }">
        <template v-if="loading">正在搜索…</template>
        <template v-else-if="error">
          {{ error }}
          <button type="button" class="retry" @click="retry++; input?.focus()">重试</button>
        </template>
        <template v-else-if="!term">快捷导航</template>
        <template v-else-if="result?.total">匹配到 {{ result.total }} 条事件</template>
        <template v-else>未找到匹配事件，请换个关键词。</template>
      </div>
      <ul :id="id" ref="list" role="listbox" :aria-label="term ? '事件结果' : '快捷导航'" :aria-busy="loading">
        <li v-for="(item, i) in choices" :id="id + '-' + i" :key="i" role="option"
          :aria-selected="index === i" @mousemove="index = i" @mousedown.prevent @click="choose(item)">
          <span class="mark" aria-hidden="true">
            <el-icon v-if="item.icon" :size="18"><component :is="item.icon" /></el-icon>
            <template v-else>{{ Array.from(item.label)[0] }}</template>
          </span>
          <span class="copy">
            <strong>{{ item.label }}</strong>
            <small v-if="item.detail">{{ item.detail }}</small>
          </span>
          <StatusTag v-if="item.status" :status="item.status" />
          <el-icon v-else :size="15" aria-hidden="true"><ArrowRight /></el-icon>
        </li>
      </ul>
      <div class="keys" aria-hidden="true">
        <kbd>↑</kbd><kbd>↓</kbd> 选择
        <kbd>Enter</kbd> 打开
        <kbd>Esc</kbd> 关闭
      </div>
    </dialog>
  </Teleport>
</template>

<style scoped>
.launcher, .field, .dismiss, li, .keys { display: flex; align-items: center; }
.launcher {
  flex: none; gap: 7px; height: 36px; padding: 0 8px 0 11px; border-radius: 10px;
  font-size: 13px; white-space: nowrap; color: #dbe5ff; background: #101a36b3;
  border: 1px solid #bdceff40; transition: border-color .18s, background .18s;
}
.launcher:is(:hover, :focus-visible) { border-color: #97b3ff; background: #253761; color: white; }
kbd {
  padding: 1px 6px; font-family: inherit; font-weight: 550; font-size: 11px;
  line-height: 18px; border: 1px solid var(--line); border-radius: 5px;
}
.launcher kbd { margin-left: 9px; color: #c7d5f7; border-color: #c4d6ff3b; background: #f0f4ff0d; }
:global(html:has(.quick-search[open])) { overflow: hidden; }
.quick-search {
  position: fixed; inset: 0; margin: min(12dvh, 100px) auto auto; padding: 0;
  width: min(550px, calc(100vw - 28px)); max-height: 82dvh;
  background: var(--panel); color: var(--ink); overflow: hidden;
  border: 1px solid var(--line); border-radius: 20px;
  box-shadow: 0 30px 110px #00073780, 0 0 0 1px #a4baff14;
}
.quick-search[open] { display: flex; flex-direction: column; animation: enter .16s ease-out; }
@keyframes enter { from { opacity: 0; transform: translateY(-8px); } }
.quick-search::backdrop { background: #030719a8; backdrop-filter: blur(8px); }
.field {
  flex: none; padding: 12px 20px; gap: 13px; color: var(--teal); border-bottom: 1px solid var(--line);
  background: linear-gradient(110deg, var(--mint), transparent 70%);
}
.field input {
  flex: 1; font-size: 16px; padding: 0; outline: none; border: none; box-shadow: none;
  color: var(--ink); caret-color: var(--teal); background: none;
}
.field input::placeholder, .dismiss, .keys, .notice, small { color: var(--muted); }
.dismiss { height: 36px; justify-content: center; }
.dismiss .el-icon { display: none; }
.notice { padding: 16px 22px 8px; font-size: 12px; font-weight: 550; }
.empty { text-align: center; font-size: 14px; padding: 36px 22px; }
.retry { color: var(--teal); margin-left: 8px; }
ul { overflow-y: auto; overscroll-behavior: contain; margin: 0; padding: 0 10px 10px; }
ul:empty { padding: 0; }
li { gap: 12px; padding: 11px 13px; cursor: pointer; border-radius: 11px; }
li[aria-selected=true] { background: var(--mint); color: var(--teal); }
.mark {
  display: grid; place-items: center; flex: none; width: 34px; height: 34px; border-radius: 10px;
  color: var(--teal); background: var(--surface); border: 1px solid var(--line); font-weight: 650;
}
.copy { flex: 1; min-width: 0; }
strong, small { display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
strong { font-weight: 570; }
small { margin-top: 2px; font-size: 12px; }
.keys { flex: none; gap: 6px; font-size: 12px; padding: 12px 20px; border-top: 1px solid var(--line); }
.keys kbd:nth-child(n+3) { margin-left: 10px; }
@media (max-width: 740px) {
  .launcher { justify-content: center; width: 36px; padding: 0; }
  .launcher > span, kbd, .keys { display: none; }
  .dismiss .el-icon { display: inline-flex; }
  .quick-search { margin-top: max(14px, env(safe-area-inset-top)); max-height: 60dvh; border-radius: 16px; }
  .field { padding: 8px 10px 8px 14px; gap: 8px; }
  .dismiss { min-width: 30px; }
  .notice { padding-left: 16px; }
  ul { padding-inline: 6px; }
  li { padding: 10px; gap: 9px; }
}
@media (max-width: 370px) {
  .field input::placeholder { font-size: 13px; }
  .copy:has(small) { margin-left: 4px; }
  .mark:has(+ .copy small) { display: none; }
}
</style>
