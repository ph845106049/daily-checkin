<script setup lang="ts">
import { computed, ref } from 'vue'
import type { EventTrendDay } from '../types/api'

const props = defineProps<{ days: EventTrendDay[] }>()
const selected = ref<number>()
const weekly = computed(() => props.days.reduce((sum, d) => sum + d.total, 0))
const max = computed(() => Math.max(1, ...props.days.map(d => d.total)))
const current = computed(() => selected.value == null ? null : props.days[selected.value])
const shortDate = (day: EventTrendDay) => day.date.slice(5).replace('-', '/')
const series = ['total', 'active'] as const
const y = (value: number) => 98 - 84 * value / max.value

// Horizontal tangents keep curves between successive measurements.
function curve(key: typeof series[number]) {
  return props.days.map((day, i) => {
    const previous = props.days[i - 1]
    const x = i * 50 + 25
    return previous
      ? `C${x - 30} ${y(previous[key])} ${x - 20} ${y(day[key])} ${x} ${y(day[key])}`
      : `M${x} ${y(day[key])}`
  }).join(' ')
}
</script>

<template>
  <section class="panel trend" aria-label="近七日预警趋势">
    <div class="top">
      <h2>近七日预警</h2>
      <span class="legend">新增</span>
      <span class="legend active">待处理</span>
    </div>
    <p v-if="current" class="caption">
      {{ shortDate(current) }} 新增 <b>{{ current.total }}</b> 起，仍待处理 <b>{{ current.active }}</b> 起
    </p>
    <p v-else class="caption">按预警日期统计，共 <b>{{ weekly }}</b> 起</p>
    <div class="chart" @mouseleave="selected = undefined">
      <svg viewBox="0 0 350 110" preserveAspectRatio="none" aria-hidden="true">
        <defs>
          <linearGradient id="volume" x2="0" y2="1">
            <stop stop-color="#829aff" stop-opacity=".42" />
            <stop offset="1" stop-color="#758efa" stop-opacity=".02" />
          </linearGradient>
        </defs>
        <path v-for="i in 4" :key="i" :d="'M0 ' + (i*28-14) + 'H350'" stroke="var(--line)" stroke-dasharray="4 4"/>
        <path :d="curve('total') + ' L325 99H25Z'" fill="url(#volume)"/>
        <path v-if="selected != null" :d="'M'+ (selected*50+25) + ' 5v95'" stroke="var(--muted)" stroke-dasharray="3 3" />
        <g v-for="key in series" :key="key" :class="key">
          <path :d="curve(key)" stroke="currentColor" stroke-width="2.5" fill="none" vector-effect="non-scaling-stroke" />
          <circle v-for="(d,i) in days" :key="d.date" :cx="i*50+25" :cy="y(d[key])"
            :r="i === selected ? 5 : 3.2" stroke="currentColor" stroke-width="2" fill="var(--panel)" />
        </g>
      </svg>
      <button v-for="(day, index) in days" :key="day.date" type="button"
        :aria-label="`${day.date} 新增 ${day.total} 起，其中 ${day.active} 起待处理`"
        :class="{ chosen: index === selected }" @mouseenter="selected = index" @focus="selected = index"
        @click="selected = index" @blur="selected = undefined">
        {{ index === days.length - 1 ? '今天' : shortDate(day) }}
      </button>
    </div>
  </section>
</template>

<style scoped>
.trend { padding: 20px 22px; }
.top { display: flex; gap: 14px; align-items: center; }
h2 { margin-right: auto; }
.legend, .caption, button { font-size: 12px; color: var(--muted); }
.legend::before { content: ''; display: inline-block; width: 8px; height: 8px; border-radius: 50%; background: #859eff; margin-right: 5px; }
.legend.active::before { background: var(--amber); }
.caption { margin: 4px 0 12px; }
.caption b { color: var(--ink); }
.chart { display: flex; position:relative; }
svg { width:100%; height:110px; position:absolute; pointer-events:none; }
svg .total { color:#859eff; }
svg .active { color:var(--amber); }
button { flex: 1; padding-top: 112px; border-radius: 8px; }
button.chosen { color:var(--ink); background:var(--mint); }
@media (max-width: 420px) {
  .trend { padding-inline: 14px; }
  .top { gap: 8px; }
  button { font-size: 11px; }
}
</style>
