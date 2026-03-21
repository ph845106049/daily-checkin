<script setup lang="ts">
const props = withDefaults(
  defineProps<{
    label: string
    value: number | string
    caption?: string
    accent?: 'sea' | 'coral' | 'gold'
  }>(),
  {
    caption: '',
    accent: 'sea',
  },
)
</script>

<template>
  <article class="metric-card" :class="`metric-card--${props.accent}`">
    <p class="metric-card__label">{{ props.label }}</p>
    <strong class="metric-card__value">{{ props.value }}</strong>
    <p v-if="props.caption" class="metric-card__caption">{{ props.caption }}</p>
  </article>
</template>

<style scoped>
.metric-card {
  min-height: 160px;
  padding: 22px;
  border-radius: 24px;
  border: 1px solid rgba(19, 37, 43, 0.08);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.94), rgba(255, 248, 240, 0.82)),
    var(--metric-surface);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.75);
}

.metric-card--sea {
  --metric-surface: radial-gradient(circle at top right, rgba(23, 67, 74, 0.16), transparent 44%);
}

.metric-card--coral {
  --metric-surface: radial-gradient(circle at top right, rgba(215, 108, 77, 0.2), transparent 44%);
}

.metric-card--gold {
  --metric-surface: radial-gradient(circle at top right, rgba(241, 184, 87, 0.24), transparent 44%);
}

.metric-card__label {
  margin: 0;
  color: var(--alive-ink-soft);
  font-size: 13px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.metric-card__value {
  display: block;
  margin-top: 14px;
  font-size: clamp(34px, 4vw, 52px);
  line-height: 1;
  letter-spacing: -0.06em;
  color: var(--alive-ink);
}

.metric-card__caption {
  margin: 18px 0 0;
  color: var(--alive-ink-soft);
  line-height: 1.6;
  font-size: 14px;
}
</style>
