<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  status: string
}>()

const tagType = computed(() => {
  switch (props.status) {
    case 'NOTIFIED':
    case 'TRIGGERED':
      return 'danger'
    case 'SAFE_CONFIRMED':
      return 'success'
    case 'UNREACHABLE':
      return 'warning'
    case 'CLOSED':
      return 'info'
    case 'SENT':
      return 'success'
    case 'FAILED':
      return 'danger'
    case 'PENDING':
      return 'warning'
    default:
      return ''
  }
})
</script>

<template>
  <el-tag :type="tagType" effect="light" round>
    {{ status }}
  </el-tag>
</template>
