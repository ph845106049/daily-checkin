<script setup lang="ts">
import { House, SwitchButton, Warning } from '@element-plus/icons-vue'
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const navigationItems = [
  { label: '调度总览', path: '/dashboard', icon: House },
  { label: '预警事件', path: '/events', icon: Warning },
]

const pageTitle = computed(() => {
  if (route.name === 'event-detail') {
    return '事件详情'
  }
  return route.name === 'events' ? '预警事件' : '调度总览'
})

function logout(): void {
  authStore.logout()
  router.push('/login')
}
</script>

<template>
  <div class="page-shell layout-shell">
    <aside class="layout-shell__sidebar soft-panel">
      <div class="brand-lockup">
        <div class="brand-lockup__badge">ALIVE</div>
        <div>
          <h1 class="brand-lockup__title">安全守护后台</h1>
          <p class="brand-lockup__caption">每日签到、失联预警、通知调度一屏处理</p>
        </div>
      </div>

      <nav class="side-nav">
        <router-link
          v-for="item in navigationItems"
          :key="item.path"
          :to="item.path"
          class="side-nav__item"
          :class="{ 'side-nav__item--active': route.path === item.path || route.path.startsWith(`${item.path}/`) }"
        >
          <el-icon size="18">
            <component :is="item.icon" />
          </el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <p class="sidebar-foot__label">当前管理员</p>
        <p class="sidebar-foot__name">{{ authStore.displayName }}</p>
        <el-button class="sidebar-foot__logout" plain @click="logout">
          <el-icon><SwitchButton /></el-icon>
          退出登录
        </el-button>
      </div>
    </aside>

    <main class="layout-shell__main">
      <header class="topbar soft-panel">
        <div>
          <p class="topbar__eyebrow">Alive Console</p>
          <h2 class="topbar__title">{{ pageTitle }}</h2>
        </div>
        <div class="topbar__chip">
          <span class="topbar__dot" />
          <span>Admin Session Ready</span>
        </div>
      </header>

      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout-shell {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 22px;
  padding: 22px;
}

.layout-shell__sidebar {
  display: flex;
  flex-direction: column;
  gap: 28px;
  padding: 28px 22px;
}

.layout-shell__main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.brand-lockup {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.brand-lockup__badge {
  width: fit-content;
  padding: 8px 12px;
  border-radius: 999px;
  background: linear-gradient(120deg, var(--alive-sea), var(--alive-sea-bright));
  color: #fff8ef;
  font-size: 12px;
  letter-spacing: 0.22em;
}

.brand-lockup__title {
  margin: 0;
  font-size: 28px;
  line-height: 1.05;
  letter-spacing: -0.05em;
}

.brand-lockup__caption {
  margin: 6px 0 0;
  color: var(--alive-ink-soft);
  line-height: 1.7;
  font-size: 14px;
}

.side-nav {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.side-nav__item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 18px;
  color: var(--alive-ink-soft);
  transition: transform 0.2s ease, background 0.2s ease, color 0.2s ease;
}

.side-nav__item:hover {
  transform: translateX(4px);
  background: rgba(23, 67, 74, 0.08);
  color: var(--alive-ink);
}

.side-nav__item--active {
  background: linear-gradient(120deg, rgba(23, 67, 74, 0.96), rgba(47, 110, 106, 0.88));
  color: #fff8ef;
  box-shadow: 0 14px 32px rgba(23, 67, 74, 0.22);
}

.sidebar-foot {
  margin-top: auto;
  padding: 18px;
  border-radius: 22px;
  background: linear-gradient(160deg, rgba(241, 184, 87, 0.18), rgba(255, 255, 255, 0.66));
  border: 1px solid rgba(215, 108, 77, 0.14);
}

.sidebar-foot__label {
  margin: 0;
  color: var(--alive-ink-soft);
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.sidebar-foot__name {
  margin: 8px 0 18px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.04em;
}

.sidebar-foot__logout {
  width: 100%;
  border-radius: 14px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 20px 24px;
}

.topbar__eyebrow {
  margin: 0;
  color: var(--alive-ink-soft);
  font-size: 12px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
}

.topbar__title {
  margin: 6px 0 0;
  font-size: clamp(28px, 4vw, 40px);
  letter-spacing: -0.05em;
}

.topbar__chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-radius: 999px;
  background: rgba(23, 67, 74, 0.08);
  color: var(--alive-sea);
  font-size: 13px;
}

.topbar__dot {
  width: 10px;
  height: 10px;
  border-radius: 999px;
  background: linear-gradient(135deg, var(--alive-gold), var(--alive-coral));
  box-shadow: 0 0 0 6px rgba(241, 184, 87, 0.14);
}

@media (max-width: 1080px) {
  .layout-shell {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .layout-shell {
    padding: 14px;
    gap: 14px;
  }

  .layout-shell__sidebar,
  .topbar {
    padding: 18px;
  }

  .topbar {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
