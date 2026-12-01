import { onMounted, onUnmounted, unref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { isSessionDead } from '@/api/client'

export function useLiveRefresh(refresh, { interval = 30000, pauses = [] } = {}) {
  let timer = null

  // Sin sesión operativa el refresco periódico sobra: cada tick sería un 401 y,
  // con la sesión ya muerta, un refresh condenado a fallar cada 30 s (que es lo
  // que llenaba la consola mientras la redirección a /login estaba en curso).
  const noSession = () => {
    if (isSessionDead()) return true
    try {
      return !useAuthStore().isAuthenticated
    } catch {
      return false
    }
  }

  const paused = () => {
    if (typeof document !== 'undefined' && document.visibilityState === 'hidden') return true
    if (noSession()) return true
    return pauses.some(p => (typeof p === 'function' ? p() : unref(p)))
  }

  const run = () => {
    if (paused()) return
    Promise.resolve(refresh()).catch(() => {})
  }

  const onShow = () => {
    if (typeof document === 'undefined' || !document.hidden) run()
  }

  onMounted(() => {
    timer = setInterval(run, interval)
    if (typeof document !== 'undefined') document.addEventListener('visibilitychange', onShow)
    if (typeof window !== 'undefined') window.addEventListener('focus', onShow)
  })
  onUnmounted(() => {
    if (timer) clearInterval(timer)
    if (typeof document !== 'undefined') document.removeEventListener('visibilitychange', onShow)
    if (typeof window !== 'undefined') window.removeEventListener('focus', onShow)
  })

  return { run }
}