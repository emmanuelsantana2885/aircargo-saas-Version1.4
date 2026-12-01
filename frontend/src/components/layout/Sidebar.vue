<template>
  <aside class="sidebar" :class="{ 'sidebar-collapsed': collapsed, 'sidebar-mobile': isMobile && mobileOpen }">
    <div class="rail"></div>

    <!-- Logo -->
    <div class="sidebar-logo">
      <component :is="icons.Package" :size="20" :stroke-width="1.8" />
      <div v-if="!collapsed">
        <div class="font-bold text-[14px] tracking-wide">AirCargo</div>
        <div class="sidebar-site text-[10px] font-medium tracking-wider">{{ auth.selectedSite?.code || 'SDQ' }} {{ t('sidebar.operations') }}</div>
      </div>
      <div v-else class="text-center">
        <component :is="icons.Package" :size="22" :stroke-width="1.8" />
      </div>
    </div>

    <!-- Nav -->
    <nav class="sidebar-nav" v-if="!collapsed">
      <div class="nav-section">{{ t('sidebar.operations') }}</div>
      <RouterLink v-for="item in mainMenu" :key="item.path" :to="item.path"
        class="nav-item" :class="{ on: isActive(item.path) }"
        @click="closeMobileSidebar">
        <component :is="icons[item.iconKey]" class="pi" />
        <span>{{ t(item.labelKey) }}</span>
      </RouterLink>

      <div class="nav-section" v-if="settingsMenu.length">{{ t('sidebar.sectionAdmin') }}</div>
      <RouterLink v-for="item in settingsMenu" :key="item.path" :to="item.path"
        class="nav-item" :class="{ on: isActive(item.path) }"
        @click="closeMobileSidebar">
        <component :is="icons[item.iconKey]" class="pi" />
        <span>{{ t(item.labelKey) }}</span>
      </RouterLink>
    </nav>

    <!-- Collapsed nav (icons only) -->
    <nav class="sidebar-nav-collapsed" v-else>
      <RouterLink v-for="item in mainMenu" :key="item.path" :to="item.path"
        class="nav-item-collapsed" :class="{ on: isActive(item.path) }"
        :title="t(item.labelKey)"
        @click="closeMobileSidebar">
        <component :is="icons[item.iconKey]" class="pi" />
      </RouterLink>
      <div class="nav-divider" v-if="settingsMenu.length"></div>
      <RouterLink v-for="item in settingsMenu" :key="item.path" :to="item.path"
        class="nav-item-collapsed" :class="{ on: isActive(item.path) }"
        :title="t(item.labelKey)"
        @click="closeMobileSidebar">
        <component :is="icons[item.iconKey]" class="pi" />
      </RouterLink>
    </nav>

    <!-- User -->
    <div class="sidebar-user" v-if="!collapsed">
      <div class="user-avatar role-icon" :style="{ '--role': roleIcon.color }">
        <component :is="icons[roleIcon.iconKey]" :size="16" :stroke-width="1.8" style="color: var(--brand-ink)" />
      </div>
      <div class="user-info">
        <div class="font-bold text-[12px] truncate">{{ auth.fullName || auth.email }}</div>
        <div class="role-label text-[10px] truncate" :style="{ '--role': roleIcon.color }">{{ roleLabel }}</div>
      </div>
      <div class="user-actions">
        <button @click="showPasswordChange = true" :title="t('sidebar.changePassword')" class="hover:opacity-70 transition-opacity" :aria-label="t('sidebar.changePassword')">
          <component :is="icons.Key" :size="14" :stroke-width="1.5" />
        </button>
        <button @click="handleLogout" :title="t('sidebar.logout')" class="hover:opacity-70 transition-opacity" :aria-label="t('sidebar.logout')">
          <component :is="icons.Logout" :size="14" :stroke-width="1.5" />
        </button>
      </div>
    </div>

    <!-- Mobile overlay -->
    <div v-if="isMobile && mobileOpen" @click="mobileOpen = false"
      class="fixed inset-0 bg-black/40 z-40 transition-opacity lg:hidden"></div>
  </aside>

  <PasswordChangeModal :show="showPasswordChange" @close="showPasswordChange = false" />
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useAuthStore } from '../../stores/auth'
import { useIcons } from '../../composables/useIcons'
import PasswordChangeModal from '../PasswordChangeModal.vue'
import { captureForms, saveDraft, setReturnTo } from '../../utils/formDraft'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const { t } = useI18n()
const icons = useIcons()

const collapsed = ref(false)
const mobileOpen = ref(false)
const isMobile = ref(false)
const isTablet = ref(false)
const showPasswordChange = ref(false)

const roleConfig = {
  /* Solo el color identidad del rol. El fondo y la tinta se derivan con
   * color-mix en .role-icon, así se aclaran solos en dark. */
  SUPER_USER:        { iconKey: 'CrownFilled',       labelKey: 'users.roles.SUPER_USER', color: '#eab308' },
  ADMIN:             { iconKey: 'ShieldLock',         labelKey: 'users.roles.ADMIN', color: '#3b82f6' },
  OPERATIONS:        { iconKey: 'AirTrafficControl',  labelKey: 'users.roles.OPERATIONS', color: '#16a34a' },
  TRAFFIC:           { iconKey: 'ArrowsExchange',     labelKey: 'users.roles.TRAFFIC', color: '#8b5cf6' },
  LOAD_PLANNER:      { iconKey: 'Scale',              labelKey: 'users.roles.LOAD_PLANNER', color: '#0d9488' },
  WAREHOUSE_ASSISTANT:{ iconKey: 'Forklift',          labelKey: 'users.roles.WAREHOUSE_ASSISTANT', color: '#d97706' },
  READ_ONLY:         { iconKey: 'Eye',                labelKey: 'users.roles.READ_ONLY', color: '#64748b' },
}
const roleIcon = computed(() => roleConfig[auth.role] || { iconKey: 'User', labelKey: 'users.roles.READ_ONLY', color: '#64748b' })
const roleLabel = computed(() => t(roleIcon.value.labelKey) || auth.role?.replace('_', ' ') || '')

const isActive = (path) => path === '/' ? route.path === '/' : route.path.startsWith(path)

let wasTablet = false
function checkViewport() {
  const w = window.innerWidth
  isMobile.value = w < 768
  isTablet.value = w >= 768 && w <= 1023
  // On tablets and desktop, ensure sidebar is open/visible
  // On mobile, close it
  if (isTablet.value || !isMobile.value) mobileOpen.value = false
  /* En tablet el sidebar es un rail de 60 px: se colapsa de verdad al entrar
   * en esa franja para que se renderice el markup compacto (iconos). Antes el
   * CSS forzaba width:60px con el markup expandido, así que el logo y el sitio
   * se derramaban sobre el contenido y la navegación desaparecía. El usuario
   * puede volver a expandirlo con el botón del header. */
  if (isTablet.value && !wasTablet) collapsed.value = true
  wasTablet = isTablet.value
}

function closeMobileSidebar() {
  if (isMobile.value) mobileOpen.value = false
}

function handleLogout() {
  try {
    saveDraft({ route: router.currentRoute.value.fullPath, forms: captureForms() })
    setReturnTo(router.currentRoute.value.fullPath)
  } catch {}
  auth.logout()
  router.push('/login')
}

defineExpose({ mobileOpen, isMobile, isTablet, collapsed })
onMounted(() => { checkViewport(); window.addEventListener('resize', checkViewport) })
onUnmounted(() => { window.removeEventListener('resize', checkViewport) })

const allMenuItems = computed(() => [
  { path: '/',              labelKey: 'sidebar.dashboard',   iconKey: 'ChartPie',   view: 'DASHBOARD',     },
  { path: '/bookings',      labelKey: 'sidebar.bookings',    iconKey: 'Book',       view: 'BOOKINGS',      },
  { path: '/receipts',      labelKey: 'sidebar.receipts',    iconKey: 'Inbox',      view: 'RECEIPTS',      },
  { path: '/flights',       labelKey: 'sidebar.flights',     iconKey: 'Send',       view: 'FLIGHTS',       },
  { path: '/mawbs',         labelKey: 'sidebar.mawbs',       iconKey: 'File',       view: 'MAWBS',         },
  { path: '/load-planning', labelKey: 'sidebar.loadPlanning',iconKey: 'ThLarge',    view: 'LOAD_PLANNING', },
  { path: '/ulds',          labelKey: 'sidebar.ulds',        iconKey: 'Pallet',     view: 'ULDS',          },
  { path: '/exports',       labelKey: 'sidebar.exports',     iconKey: 'ChartBar',   view: 'EXPORTS',       },
])
const mainMenu = computed(() => allMenuItems.value.filter(item => auth.canView(item.view)))
const settingsMenu = computed(() => {
  const items = []
  if (auth.canView('USERS')) items.push({ path: '/users', labelKey: 'sidebar.users', iconKey: 'Users' })
  if (auth.canView('SETTINGS')) items.push({ path: '/settings', labelKey: 'sidebar.settings', iconKey: 'Cog' })
  if (auth.canView('SECURITY')) items.push({ path: '/security', labelKey: 'sidebar.security', iconKey: 'Shield' })
  if (auth.canView('API_CATALOG')) items.push({ path: '/api-catalog', labelKey: 'sidebar.apiCatalog', iconKey: 'Code' })
  return items
})
</script>

<style scoped>
.sidebar {
  width: var(--sidebar-width);
  background: var(--surface-2);
  border-right: 1px solid var(--border);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  height: 100vh;
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  z-index: 50;
  transition: width 0.3s ease;
}
.sidebar.sidebar-collapsed {
  width: var(--sidebar-width-collapsed);
}
.sidebar.sidebar-mobile {
  transform: translateX(0);
  box-shadow: 4px 0 20px rgba(0,0,0,0.15);
}
.sidebar.sidebar-mobile:not(.sidebar-collapsed) {
  width: var(--sidebar-width);
}
.rail {
  width: 5px;
  background: var(--brand);
  border-radius: 0 4px 4px 0;
  margin: 8px 0;
}
.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 14px;
  border-bottom: 1px solid var(--border);
  font-weight: 800;
  color: var(--brand);
}
.sidebar-logo .pi {
  font-size: 20px;
}
/* Antes `text-slate-500`: fijo en los 12 temas y a 4.4:1 en light
 * (por debajo de AA). --text-2 lo deriva el motor de tema desde el
 * muted del tema (15% hacia --text) y pasa 4.97:1 en el peor caso. */
.sidebar-site {
  color: var(--text-2);
}
.sidebar-nav {
  flex: 1;
  padding: 8px;
  overflow-y: auto;
}
.sidebar-nav-collapsed {
  flex: 1;
  padding: 8px 4px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.nav-section {
  padding: 8px 14px 4px;
  font-size: 10px;
  font-weight: 800;
  color: var(--text-2);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
.nav-divider {
  width: 100%;
  height: 1px;
  background: var(--border);
  margin: 8px 0;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 14px;
  cursor: pointer;
  color: var(--brand);
  font-weight: 600;
  font-size: 13px;
  border-radius: 8px;
  margin: 1px 4px;
  transition: background 0.15s, color 0.15s;
  text-decoration: none;
}
.nav-item .pi {
  font-size: 15px;
}
.nav-item:hover {
  background: var(--surface-3);
}
.nav-item.on {
  background: var(--brand);
  color: var(--brand-ink);
}
.nav-item.on .pi {
  color: var(--brand-ink);
}
.nav-item-collapsed {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  cursor: pointer;
  color: var(--brand);
  border-radius: 8px;
  margin: 4px 0;
  transition: background 0.15s, color 0.15s;
  text-decoration: none;
}
.nav-item-collapsed .pi {
  font-size: 18px;
}
.nav-item-collapsed:hover {
  background: var(--surface-3);
}
.nav-item-collapsed.on {
  background: var(--brand);
  color: var(--brand-ink);
}
.nav-item-collapsed.on .pi {
  color: var(--brand-ink);
}
.sidebar-user {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-top: 1px solid var(--border);
  background: linear-gradient(180deg, var(--surface) 0%, var(--surface-3) 100%);
}
.role-icon {
  background: color-mix(in srgb, var(--role) 18%, transparent);
}
.role-label {
  /* En light mezcla hacia el negro (oscurece, como antes); en dark mezcla
   * hacia el blanco y gana contraste sin cambiar el color identidad. */
  color: color-mix(in srgb, var(--role) 68%, var(--text));
}
.user-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.user-info {
  flex: 1;
  min-width: 0;
}
.user-actions {
  display: flex;
  gap: 6px;
}
.user-actions button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  color: var(--text-2);
  background: transparent;
  border: none;
}
.user-actions button:hover {
  background: var(--border);
  color: var(--brand);
}
@media (max-width: 767px) {
  .sidebar {
    transform: translateX(-100%);
    transition: transform 0.3s ease, width 0.3s ease;
  }
  .sidebar.sidebar-mobile {
    transform: translateX(0);
  }
}
/* Antes esta franja (768-1023) forzaba `width: 60px` sin colapsar el markup:
 * las etiquetas seguían renderizadas y se recortaban dentro de 60px, y
 * App.vue reservaba los 210px de `sidebarMarginLeft` (collapsed=false), dejando
 * 150px de hueco muerto. El colapso real lo decide el usuario con el botón del
 * header, que ya mantiene markup y margen sincronizados. */
</style>
