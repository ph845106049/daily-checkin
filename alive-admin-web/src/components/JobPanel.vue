<script setup lang="ts">
import { AlarmClock, Aim, Promotion } from '@element-plus/icons-vue'
import { ElMessageBox } from 'element-plus'
import { onScopeDispose, ref } from 'vue'
import { runCheckinReminderScan, runMissedCheckinScan, runNotificationDispatch } from '../services/admin-api'

defineProps<{ notifications?: number }>()
const emit = defineEmits<{ refresh: [] }>()
const running = ref('')
const result = ref('')
const failure = ref('')
const jobs = [
  {
    name: '签到提醒',
    icon: AlarmClock,
    description: '为到点仍未签到的用户创建提醒',
    async run() {
      const r = await runCheckinReminderScan()
      return `扫描 ${r.scannedUsers} 人，匹配 ${r.matchedUsers} 人，创建 ${r.createdTasks} 条提醒`
    },
  },
  {
    name: '失联预警',
    icon: Aim,
    description: '按连续未签到天数创建或更新预警',
    async run() {
      const r = await runMissedCheckinScan()
      return `扫描 ${r.scannedUsers} 人，新增 ${r.createdEvents} 个预警，更新 ${r.updatedEvents} 个，创建 ${r.notificationTasks} 条通知`
    },
  },
  {
    name: '通知分发',
    icon: Promotion,
    description: '模拟发送待处理的提醒和预警',
    async run() {
      const r = await runNotificationDispatch()
      return `扫描 ${r.scannedTasks} 条，模拟发送 ${r.sentTasks} 条，失败 ${r.failedTasks} 条，取消 ${r.cancelledTasks} 条`
    },
  },
]
let disposed = false
onScopeDispose(() => { disposed = true })

async function runJob(job: typeof jobs[number]) {
  if (running.value) return
  try {
    await ElMessageBox.confirm(`本次操作将${job.description}。`, `执行${job.name}？`, {
      confirmButtonText: '确认执行',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  if (disposed || running.value) return
  running.value = job.name
  result.value = ''
  failure.value = ''
  try {
    result.value = `${job.name}完成。${await job.run()}。`
  } catch (e) {
    failure.value = e instanceof Error ? e.message : `${job.name}执行失败`
  } finally {
    running.value = ''
    if (!disposed) emit('refresh')
  }
}
</script>

<template>
  <section class="panel jobs">
    <div class="section-head">
      <h2>手动调度</h2>
      <span v-if="notifications != null" class="muted">累计 {{ notifications }} 条预警通知</span>
    </div>
    <div v-for="job in jobs" :key="job.name" class="job">
      <el-icon :size="21" aria-hidden="true"><component :is="job.icon" /></el-icon>
      <div>
        <h3>{{ job.name }}</h3>
        <p class="secondary">{{ job.description }}</p>
      </div>
      <el-button
        type="primary"
        plain
        :loading="running === job.name"
        :disabled="Boolean(running)"
        :aria-label="'执行' + job.name"
        @click="runJob(job)"
      >执行</el-button>
    </div>
    <p class="notice">当前为日志模拟模式，不会发送真实短信。</p>
    <div v-if="failure || result" class="feedback">
      <p v-if="failure" class="error" role="alert">{{ failure }}</p>
      <p v-else role="status">{{ result }}</p>
    </div>
  </section>
</template>

<style scoped>
.jobs { padding: 0 22px; }
.section-head { padding: 18px 0; }
.section-head span { font-size: 12px; }
.job {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 10px;
  padding: 14px 0;
  align-items: center;
  border-top: 1px solid var(--line);
}
.job > .el-icon { color: var(--teal); background: var(--mint); padding: 8px; box-sizing: content-box; border-radius: 12px; }
.job:nth-child(3) > .el-icon { color: var(--amber); background: color-mix(in srgb,var(--amber) 11%,transparent); }
.job:nth-child(4) > .el-icon { color: var(--violet); background: color-mix(in srgb,var(--violet) 11%,transparent); }
.notice { padding: 12px; background: color-mix(in srgb,var(--amber) 9%,transparent); color: var(--amber); font-size: 13px; border-radius: 8px; margin-bottom: 20px; }
.feedback { background: var(--mint); padding: 12px; margin-bottom: 18px; border-radius: 8px; }
@media (max-width: 740px) {
  .jobs { padding-inline: 16px; }
  .job { gap: 12px; padding: 16px 0; }
}
</style>
