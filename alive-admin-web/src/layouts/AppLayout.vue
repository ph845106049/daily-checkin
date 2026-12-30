<script setup lang="ts">
import { DataBoard, Moon, Sunny, SwitchButton, Warning } from '@element-plus/icons-vue'
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import HarborPanorama from '../components/HarborPanorama.vue'
import QuickSearch from '../components/QuickSearch.vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const navigation = [
  { label: '守护总览', path: '/dashboard', icon: DataBoard },
  { label: '预警事件', path: '/events', icon: Warning },
]
const light = ref(document.documentElement.dataset.theme === 'light')
const themeAction = computed(() => light.value ? '切换到星夜' : '切换到晨光')

function switchTheme() {
  light.value = !light.value
  const mode = light.value ? 'light' : 'dark'
  document.documentElement.dataset.theme = mode
  try { localStorage.setItem('alive-ui-theme', mode) } catch { /* Optional preference. */ }
}
function logout() {
  authStore.logout()
  router.replace('/login')
}
</script>

<template>
  <a class="skip" href="#main">跳到主要内容</a>
  <div v-if="route.name !== 'event-detail'" class="sky" :class="{ slim: route.name === 'events' }">
    <HarborPanorama />
  </div>
  <header class="header">
    <div class="container bar">
      <router-link to="/dashboard" class="brand" aria-label="Alive 安全守护后台首页">
        <img src="/favicon.svg" alt="" width="40" height="40" />
        Alive
      </router-link>
      <nav aria-label="主导航">
        <router-link v-for="item in navigation" :key="item.path" :to="item.path"
          :class="{ current: route.path.startsWith(item.path) }"
          :aria-current="route.path.startsWith(item.path) ? 'page' : undefined">
          <el-icon aria-hidden="true" :size="17"><component :is="item.icon" /></el-icon>
          {{ item.label }}
        </router-link>
      </nav>
      <div class="account">
        <QuickSearch />
        <button class="icon-button theme" :title="themeAction" :aria-label="themeAction" @click="switchTheme">
          <el-icon :size="20"><Moon v-if="light" /><Sunny v-else /></el-icon>
        </button>
        <span class="divider"></span>
        <span class="avatar" aria-hidden="true">{{ Array.from(authStore.displayName)[0] }}</span>
        <span class="name" :title="authStore.displayName">{{ authStore.displayName }}</span>
        <button class="icon-button" type="button" aria-label="退出登录" title="退出登录" @click="logout">
          <el-icon :size="18"><SwitchButton /></el-icon>
        </button>
      </div>
    </div>
  </header>
  <main id="main" class="container" :class="{ cover: route.name !== 'event-detail' }" tabindex="-1">
    <router-view />
  </main>
</template>

<style scoped>
.skip { position: fixed; z-index: 10; left: 10px; top: 8px; background: var(--surface); padding: 8px 12px; border-radius: 8px; }
.skip:not(:focus-visible) { clip-path: inset(50%); pointer-events: none; }
.sky {
  position: absolute; inset: 0 0 auto; overflow: hidden; height: 605px; z-index: -1;
  background: linear-gradient(var(--art-left) 42%, var(--ambient) 62%, var(--page) 98%);
}
.sky .harbor {
  width: 1090px; height: 436px; top: 30px;
  right: max(0px, calc(50% - 760px));
  mask-image: linear-gradient(90deg, transparent, black 29%, black 98%, transparent);
}
.sky::after {
  content: ''; position: absolute; inset: 0;
  background: linear-gradient(transparent 40%, var(--page) 77%);
}
.sky.slim { height: 400px; }
.slim .harbor { width: 740px; height: 296px; top: 36px; }
.header {
  background: #080f23e8; color: #f7f9ff; border-bottom: 1px solid #a6baff1c;
  backdrop-filter: blur(28px); position:relative; z-index:2;
}
.container { width: min(1280px, 90%); margin: auto; }
.bar, nav, nav a, .account { display: flex; align-items: center; }
.brand { font-size: 27px; font-weight: 800; gap: 8px; letter-spacing:-1.4px; }
nav { gap: 30px; margin-left: 70px; }
nav a {
  position: relative; gap: 8px; height: 72px; padding: 0 4px;
  font-size: 14px; font-weight: 550; color: #aebbd9;
}
nav a.current, nav a:hover { color: white; }
.current::after {
  content: ''; position: absolute; inset: auto 6px -1px; height: 3px; border-radius: 8px;
  background: #a4bdff; box-shadow: 0 -3px 18px 1px #8da9ff9c;
}
.account { margin-left: auto; gap: 10px; }
.icon-button { color: #c0cfe9; border-radius: 50%; }
.icon-button:hover { background:#ffffff14; color:white; }
.theme:hover .el-icon { transform: rotate(30deg); }
.theme .el-icon { transition: transform .25s; }
.divider { width: 1px; height: 22px; background: #ffffff26; margin: 0 10px 0 2px; }
.avatar {
  display:grid; place-items:center; border-radius:50%; color:#243358;
  background: linear-gradient(150deg,#b1dbff,#c2adff); width:33px; height:33px; font-weight:800;
}
.name { font-size: 13px; max-width: 12vw; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
main { padding: 32px 0 54px; outline: none; }
main.cover { padding-top: 0; }
@media (min-width: 1521px) { .sky .harbor { mask-image:linear-gradient(90deg,transparent,black 30%,black 90%,transparent); } }
@media (max-width: 1520px) { .sky .harbor { right: -16px; } }
@media (max-width: 1080px) {
  .container { width: 93%; }
  .name { display:none; }
  nav { gap: 22px; margin-left: 36px; }
  .sky .harbor { width: 92vw; height: 36.8vw; top: 55px; right: -2vw; }
  .sky.slim .harbor { width: 64vw; height: 25.6vw; }
}
@media (max-width: 900px) {
  .avatar,.divider {display:none}
  .account { gap: 5px; }
  .sky .harbor { mask-image: linear-gradient(90deg, transparent 20%, black 50%); }
}
@media (max-width: 740px) {
  .bar { flex-wrap: wrap; padding-top: 8px; }
  .brand { font-size: 24px; }
  .brand img { width: 36px; height: 36px; }
  nav { order: 1; width: 100%; margin: 4px 0 0; gap: 0; }
  nav a { height: 46px; flex: 1; justify-content: center; font-size: 14px; }
  .current::after { inset-inline: 25%; }
  .sky { height: 520px; }
  .sky .harbor { width: 88vw; height: 35.2vw; top: 92px; right: -5px; mask-image: linear-gradient(90deg, transparent 24%, black 55%); }
  .sky::after { background: linear-gradient(transparent calc(22vw + 72px), var(--page) calc(35.2vw + 92px)); }
  .sky.slim { height: 380px; }
  .sky.slim .harbor { width: 480px; height: 192px; top: 80px; }
  main { padding-top: 18px; }
}
@media (max-width: 570px) {
  .sky .harbor { width: 125vw; height: 50vw; top: 86px; right: 0; mask-image:none; }
  .sky { height: 530px; }
  .sky::after { background: linear-gradient(transparent calc(28vw + 76px), var(--art-left) calc(50vw + 86px), var(--page)); }
  .sky.slim .harbor { width: 94vw; height: 37.6vw; top: 92px; mask-image: linear-gradient(90deg,transparent,black 65%); }
  .slim.sky::after { background:linear-gradient(transparent 42%,var(--page) 68%); }
}
</style>
