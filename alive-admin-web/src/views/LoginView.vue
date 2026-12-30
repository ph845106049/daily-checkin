<script setup lang="ts">
import { Hide, Lock, Right, User, View } from '@element-plus/icons-vue'
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BeaconScene from '../components/BeaconScene.vue'
import { loginAdmin } from '../services/admin-api'
import { useAuthStore } from '../stores/auth'
import { safeRedirect } from '../utils/session'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const username = ref('')
const password = ref('')
const visible = ref(false)
const loading = ref(false)
const error = ref('')

async function submit() {
  if (loading.value) return
  if (!username.value.trim() || !password.value.trim()) {
    error.value = '请输入用户名和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    authStore.setSession(await loginAdmin({ username: username.value.trim(), password: password.value }))
    await router.replace(safeRedirect(route.query.redirect))
  } catch (e) {
    error.value = e instanceof Error ? e.message : '登录失败，请检查用户名和密码'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login">
    <BeaconScene class="landscape" />
    <div class="identity"><img src="/favicon.svg" width="46" height="46" alt="" />Alive</div>
    <div class="welcome">
      <p class="tagline">每一声回应，<span>都有回响。</span></p>
      <form @submit.prevent="submit">
        <div class="form-heading">
          <h1>管理员登录</h1>
          <svg aria-hidden="true" viewBox="0 0 68 36" width="68" height="36" fill="#d4deff">
            <path d="m6 24 15-13 17 9 19-12" stroke="#8aaaff" stroke-opacity=".53" fill="none"/>
            <circle cx="6" cy="24" r="2"/>
            <circle cx="38" cy="20" r="2.5"/>
            <path d="m21 5 1.4 4.6L27 11l-4.6 1.4L21 17l-1.4-4.6L15 11l4.6-1.4Z"/>
            <path fill="#ffdaa2" d="m57 0 2 6 6 2-6 2-2 6-2-6-6-2 6-2Z"/>
          </svg>
        </div>
        <label for="username">用户名</label>
        <div class="field">
          <el-icon aria-hidden="true" :size="18"><User /></el-icon>
          <input
            id="username"
            v-model="username"
            name="username"
            autocomplete="username"
            placeholder="请输入用户名"
            required
          />
        </div>
        <label for="password">密码</label>
        <div class="field">
          <el-icon aria-hidden="true" :size="18"><Lock /></el-icon>
          <input
            id="password"
            v-model="password"
            :type="visible ? 'text' : 'password'"
            name="password"
            autocomplete="current-password"
            placeholder="请输入密码"
            required
          />
          <button
            type="button"
            class="reveal"
            :aria-label="visible ? '隐藏密码' : '显示密码'"
            @click="visible = !visible"
          >
            <el-icon :size="19"><Hide v-if="visible" /><View v-else /></el-icon>
          </button>
        </div>
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <el-button type="primary" native-type="submit" :loading="loading" size="large">
          {{ loading ? '正在登录' : '登录工作台' }}
          <el-icon v-if="!loading" :size="18" class="el-icon--right"><Right /></el-icon>
        </el-button>
      </form>
    </div>
  </main>
</template>

<style scoped>
.login {
  --inset: clamp(36px, 6.5vw, 180px);
  min-height: 100vh;
  min-height: 100svh;
  position: relative;
  isolation: isolate;
  display: flex;
  align-items: center;
  padding: clamp(98px, 12vh, 180px) var(--inset) clamp(38px, 7vh, 98px);
  background: #080f22;
  color: #f1f5ff;
  color-scheme: dark;
}
.landscape { z-index: -1; }
.identity {
  position: absolute;
  left: clamp(30px, 4vw, 90px);
  top: clamp(21px, 4vh, 62px);
  display: flex;
  gap: 11px;
  align-items: center;
  font-size: 30px;
  font-weight: 700;
  letter-spacing: -.8px;
}
.welcome { width: clamp(355px, 31vw, 470px); }
.tagline {
  font-family: 'Songti SC', 'SimSun', serif;
  font-size: clamp(27px, 2.3vw, 36px);
  letter-spacing: .08em;
  margin-bottom: 26px;
  text-shadow: 0 2px 16px #94b6ff44;
  color: #eef3ff;
  white-space: nowrap;
}
.tagline span { color: #ffdcbb; }
form {
  position: relative;
  padding: clamp(28px, 2.8vw, 44px);
  border-radius: 26px;
  background: linear-gradient(147deg, #253d7387, #101c3e96 60%, #2535657a);
  backdrop-filter: blur(27px) saturate(118%);
  -webkit-backdrop-filter: blur(27px) saturate(118%);
  border: 1px solid #b3c9ff41;
  box-shadow: 0 24px 70px #0207204a, inset 0 1px #eef4ff1a;
}
form::before {
  content: '';
  position: absolute;
  width: 60%;
  left: 8%;
  top: -1px;
  height: 1px;
  background: linear-gradient(90deg, transparent, #abc9ffb3, transparent);
}
.form-heading { display: flex; align-items: center; justify-content: space-between; margin-bottom: 28px; }
h1 { margin: 0; font-size: 25px; color: #f1f5ff; letter-spacing: .04em; }
label { display: block; margin: 21px 0 8px; color: #e4eaff; font-size: 14px; font-weight: 500; }
.field { position: relative; color: #a9bde9; }
.field > .el-icon { position: absolute; left: 16px; top: 16px; }
.field input {
  width: 100%;
  padding: 0 46px;
  height: 50px;
  color: #f6f8ff;
  border-radius: 12px;
  border: 1px solid #465b8e;
  background: #050d2969;
  caret-color: #bfcbff;
}
input::placeholder { color: #99aacd; }
.field input:focus {
  border-color: #9ab9ff;
  box-shadow: 0 0 0 3px #7a9df72b;
  outline: none;
}
.reveal {
  display: grid;
  place-items: center;
  color: #a9bde9;
  position: absolute;
  top: 4px;
  right: 5px;
  width: 42px;
  height: 42px;
  border-radius: 9px;
}
.reveal:hover { color: #eff5ff; background: #ffffff0d; }
.login-error { margin: 14px 0 0; color: #ffb7b7; }
.login .el-button {
  width: 100%;
  height: 50px;
  margin-top: 32px;
  font-weight: 650;
  font-size: 16px;
  border-radius: 12px;
  border: 1px solid #bfcfff99;
  color: #08153a;
  background: linear-gradient(106deg, #a9d4ff, #a2bcff 48%, #beb3ff);
  box-shadow: 0 5px 25px #638bff40, inset 0 1px #ffffff40;
}
.login .el-button:hover { background: linear-gradient(106deg, #c1dfff, #bebfff); }
.login button:focus-visible { outline: 3px solid #a7c0ff; outline-offset: 3px; }

@media (min-width: 901px) and (max-width: 1060px) {
  .login { --inset: 5vw; }
}
@media (max-width: 900px), (max-aspect-ratio: 9/10) {
  .login { justify-content: center; align-items: start; padding: calc(39vw + 46px) 5% 40px; }
  .identity { top: 14px; left: 5%; gap: 7px; font-size: 25px; }
  .identity img { width: 38px; height: 38px; }
  .welcome { width: min(100%, 415px); }
  .tagline { display: none; }
  form { padding: clamp(22px, 6vw, 31px); border-radius: 22px; }
  h1 { font-size: 23px; }
  .form-heading { margin-bottom: 19px; }
  label { margin-top: 18px; }
}
@media (max-width: 579px) {
  .login { padding-top: calc(55vw + 50px); }
}
</style>
