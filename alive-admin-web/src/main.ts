import 'element-plus/es/components/base/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import { createPinia } from 'pinia'
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import './style.css'

try {
  if (localStorage.getItem('alive-ui-theme') === 'light') document.documentElement.dataset.theme = 'light'
} catch { /* Default to the night theme. */ }

// Remove persistent credentials left by older versions of the console.
try {
  localStorage.removeItem('alive-admin-token')
  localStorage.removeItem('alive-admin-profile')
} catch {
  // Storage may be disabled.
}

createApp(App).use(createPinia()).use(router).mount('#app')
