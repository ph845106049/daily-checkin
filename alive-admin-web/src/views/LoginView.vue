<script setup lang="ts">
import { Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { loginAdmin } from '../services/admin-api'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)

const form = reactive({
  username: 'admin',
  password: 'Admin123!',
})

async function submit(): Promise<void> {
  loading.value = true
  try {
    const session = await loginAdmin(form)
    authStore.setSession(session)
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    await router.push(redirect)
  } catch (error) {
    const message = error instanceof Error ? error.message : '登录失败，请检查账号密码'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page-shell login-shell">
    <section class="login-shell__hero">
      <div class="login-shell__hero-card soft-panel">
        <p class="login-shell__eyebrow">Alive Admin Web</p>
        <h1 class="login-shell__title">把每日签到、失联预警和通知调度放在一个指挥台里。</h1>
        <p class="login-shell__copy">
          这套后台优先服务处置效率。管理员登录后可以触发提醒任务、查看预警闭环、追踪通知发送状态，并在单个事件详情页完成兜底处理。
        </p>
        <div class="hero-strip">
          <div class="hero-strip__pill">Vue 3+</div>
          <div class="hero-strip__pill">Element Plus</div>
          <div class="hero-strip__pill">JWT Session</div>
        </div>
      </div>
    </section>

    <section class="login-shell__panel">
      <div class="login-card soft-panel">
        <p class="login-card__eyebrow">管理员登录</p>
        <h2 class="login-card__title">进入安全守护后台</h2>
        <p class="login-card__copy">默认管理员账号已预填，确认后可直接进入管理界面。</p>

        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input v-model="form.username" :prefix-icon="User" size="large" placeholder="请输入管理员用户名" />
          </el-form-item>

          <el-form-item label="密码">
            <el-input
              v-model="form.password"
              :prefix-icon="Lock"
              size="large"
              type="password"
              show-password
              placeholder="请输入管理员密码"
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-button class="login-card__submit" type="primary" size="large" :loading="loading" @click="submit">
            登录并进入控制台
          </el-button>
        </el-form>

        <div class="login-card__hint">
          <span class="mono">admin / Admin123!</span>
          <span>可在后端启动配置里修改默认管理员信息。</span>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-shell {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(380px, 520px);
  min-height: 100vh;
}

.login-shell__hero,
.login-shell__panel {
  padding: 28px;
}

.login-shell__hero {
  display: flex;
  align-items: stretch;
}

.login-shell__hero-card {
  width: 100%;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  padding: 42px;
  background:
    radial-gradient(circle at top left, rgba(241, 184, 87, 0.3), transparent 34%),
    linear-gradient(160deg, rgba(255, 252, 246, 0.95), rgba(244, 235, 223, 0.85));
}

.login-shell__eyebrow,
.login-card__eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: var(--alive-ink-soft);
}

.login-shell__title {
  margin: 18px 0 0;
  font-size: clamp(46px, 5vw, 76px);
  line-height: 0.96;
  letter-spacing: -0.08em;
  max-width: 10ch;
}

.login-shell__copy,
.login-card__copy {
  margin: 18px 0 0;
  max-width: 560px;
  color: var(--alive-ink-soft);
  line-height: 1.8;
}

.hero-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 34px;
}

.hero-strip__pill {
  padding: 10px 14px;
  border-radius: 999px;
  background: rgba(23, 67, 74, 0.08);
  color: var(--alive-sea);
  font-size: 13px;
  font-weight: 600;
}

.login-shell__panel {
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-card {
  width: min(100%, 460px);
  padding: 34px;
}

.login-card__title {
  margin: 12px 0 0;
  font-size: 34px;
  letter-spacing: -0.06em;
}

.login-card :deep(.el-form-item) {
  margin-bottom: 22px;
}

.login-card__submit {
  width: 100%;
  margin-top: 6px;
  border: none;
  border-radius: 16px;
  background: linear-gradient(120deg, var(--alive-sea), var(--alive-sea-bright));
}

.login-card__hint {
  display: grid;
  gap: 6px;
  margin-top: 18px;
  padding-top: 18px;
  border-top: 1px solid rgba(19, 37, 43, 0.08);
  color: var(--alive-ink-soft);
  font-size: 13px;
}

@media (max-width: 1024px) {
  .login-shell {
    grid-template-columns: 1fr;
  }

  .login-shell__hero {
    min-height: 42vh;
  }
}

@media (max-width: 720px) {
  .login-shell__hero,
  .login-shell__panel {
    padding: 14px;
  }

  .login-shell__hero-card,
  .login-card {
    padding: 24px;
  }
}
</style>
