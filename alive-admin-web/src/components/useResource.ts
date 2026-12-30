import { onScopeDispose, ref, shallowRef } from 'vue'

// A superseded response (including its error or loading state) must never replace the current one.
export function useResource<T>(request: (signal: AbortSignal) => Promise<T>) {
  const data = shallowRef<T>()
  const error = ref('')
  const loading = ref(false)
  const updatedAt = ref('')
  let controller: AbortController | undefined
  onScopeDispose(() => controller?.abort())

  async function load() {
    controller?.abort()
    controller = new AbortController()
    const { signal } = controller
    loading.value = true
    error.value = ''
    try {
      const value = await request(signal)
      if (!signal.aborted) {
        data.value = value
        updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
      }
    } catch (e) {
      if (!signal.aborted) {
        data.value = undefined
        error.value = e instanceof Error ? e.message : '请求失败，请稍后重试'
      }
    } finally {
      if (!signal.aborted) loading.value = false
    }
  }

  return { data, error, loading, updatedAt, load }
}
