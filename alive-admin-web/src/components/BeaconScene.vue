<script setup lang="ts">
import art from '../assets/night-whale.webp'
</script>

<template>
  <div class="sky" aria-hidden="true">
    <img :src="art" alt="" fetchpriority="high" />
    <svg viewBox="0 0 1440 900" preserveAspectRatio="none" fill="#f7edff">
      <circle v-for="i in 164" :key="i" :cx="i * i * 23 % 1439" :cy="(i * 37) % 285" :r=".4 + i % 6 * .17" :opacity=".15 + i % 7 * .09"/>
      <path class="glow" d="m495 92 1.6 7 6.4 2-6.4 2-1.6 7-1.6-7-6.4-2 6.4-2zm740 107 1 4 4 1-4 1-1 5-1-5-4-1 4-1z"/>
      <path class="glow later" d="m762 291 1 5 5 1-5 1-1 6-1-6-5-1 5-1zm600-181 1 6 5 1-5 1-1 6-1-6-5-1 5-1z"/>
    </svg>
  </div>
</template>

<style scoped>
.sky {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  background:
    radial-gradient(ellipse at 70% 42%, #193474 0, transparent 56%),
    linear-gradient(170deg, #030f2a 0%, #071a41 47%, #080f22 92%);
}
.sky img {
  position: absolute;
  width: 106%;
  max-width: none;
  right: -2%;
  top: 53%;
  transform: translateY(-50%);
  mask-image: linear-gradient(transparent, black 10%, black 86%, transparent 100%);
}
svg { position: absolute; inset: 0; width: 100%; height: 100%; }
@media (prefers-reduced-motion: no-preference) {
  .glow { animation: twinkle 3.2s ease-in-out alternate infinite; }
  .later { animation-delay: -2.3s; }
}
@keyframes twinkle { from { opacity: .24; } to { opacity: .94; } }
@media (max-width: 900px), (max-aspect-ratio: 9/10) {
  .sky {
    background:
      radial-gradient(ellipse at 80% 38%, #243671 0, transparent 54%),
      linear-gradient(#021333, #080f22);
  }
  .sky img {
    top: 46px;
    width: 169%;
    right: -2%;
    transform: none;
    mask-image: linear-gradient(transparent, black 12%, black 78%, transparent);
  }
}
@media (min-width: 580px) and (max-width: 900px), (min-width: 580px) and (max-aspect-ratio: 9/10) {
  .sky img { width: 120%; top: 0; }
}
</style>
