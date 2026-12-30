<script setup lang="ts">
import { Refresh, Warning } from '@element-plus/icons-vue'

defineProps<{ message: string }>()
defineEmits<{ retry: [] }>()
</script>

<template>
  <div class="state" role="alert">
    <el-icon class="error" :size="26"><Warning /></el-icon>
    <p class="error">{{ message }}</p>
    <el-button :icon="Refresh" @click="$emit('retry')">重新加载</el-button>
  </div>
</template>
