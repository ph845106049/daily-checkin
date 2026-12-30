<script setup lang="ts">
import { computed, type Component } from 'vue'

const props = defineProps<{
  label: string
  value: number
  total: number
  icon: Component
  status?: string
}>()
const percentage = computed(() => props.total ? Math.round(props.value / props.total * 100) : 0)
</script>

<template>
  <router-link :to="{ path: '/events', query: { status } }" class="metric" :class="status || 'total'">
    <div>
      <span class="label"><el-icon aria-hidden="true"><component :is="icon" /></el-icon>{{ label }}</span>
      <strong>{{ value.toLocaleString('zh-CN') }}</strong>
    </div>
    <div v-if="status && total" class="ring" :title="'占全部事件的 ' + percentage + '%'">
      <svg viewBox="0 0 60 60" aria-hidden="true">
        <circle cx="30" cy="30" r="26" opacity=".16" />
        <circle class="arc" cx="30" cy="30" r="26" pathLength="100" :stroke-dasharray="percentage + ' 100'" />
      </svg>
      <span>{{ percentage }}%</span>
    </div>
    <svg v-else class="waves" viewBox="0 0 140 80" fill="none" aria-hidden="true">
      <path v-for="i in 14" :key="i" :transform="'translate(0 ' + i*2.8 + ')'"
        d="M-22 40 C 30 60 55 -28 96 10 S148 30 170 10" stroke="currentColor" :opacity=".14+i*.025" />
    </svg>
  </router-link>
</template>

<style scoped>
.metric {
  --accent: var(--teal);
  display: flex; justify-content: space-between; align-items: center; gap: 10px;
  min-width: 0; padding: 20px clamp(16px, 1.75vw, 26px); overflow:hidden;
  border-radius: 20px; position: relative; isolation:isolate;
  background: linear-gradient(120deg, color-mix(in srgb,var(--accent) 6%, transparent), transparent 75%),
              color-mix(in srgb, var(--panel) 83%, transparent);
  border: 1px solid color-mix(in srgb,var(--accent) 22%, transparent);
  box-shadow: inset 0 1px #ffffff0d, var(--shadow); backdrop-filter: blur(24px);
  transition: transform .2s, border-color .25s;
}
.metric:hover { transform: translateY(-3px); border-color: var(--accent); }
.label { display: flex; gap: 9px; align-items:center; font-weight: 550; }
.label .el-icon { font-size: 18px; color: var(--accent); }
strong { display:block; margin-top:8px; font-size: clamp(30px,2.7vw,42px); font-weight: 720; letter-spacing:-.04em; line-height:1.12; overflow-wrap:anywhere; }
.ACTIVE { --accent: var(--amber); }
.SAFE_CONFIRMED { --accent: var(--green); }
.CLOSED { --accent: var(--violet); }
.ring { position:relative; color:var(--accent); display:grid; place-items:center; flex:none; width:58px; aspect-ratio:1; font-size:12px; font-weight:700; }
.ring svg { position:absolute; inset:0; width:100%; fill:none; stroke: currentColor; stroke-width:4; transform:rotate(-90deg); }
.arc { stroke-linecap:round; transition:stroke-dasharray .5s; }
.waves { color:var(--accent); position:absolute; right:0; width:58%; bottom:-5px; z-index:-1; mask-image:linear-gradient(90deg,transparent,black); }
@media(max-width:900px) {
  .metric {padding:16px 13px;}
  .ring { width:42px; font-size:10px; }
  .label {font-size:13px;gap:5px;}
}
@media(max-width:740px) { .metric {border-radius:16px;} }
@media(max-width:425px) {
  .ring { width:auto; aspect-ratio:auto; font-size:12px; align-self:flex-end; }
  .ring svg { display:none; }
}
@media(max-width:360px) { .ring {display:none;} }
</style>
