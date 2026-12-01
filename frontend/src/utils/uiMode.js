const STORAGE_KEY = 'aircargo_ui_mode'

export const UI_MODES = [
  { value: 'current', labelKey: 'settings.uiModeCurrent' },
  { value: 'new', labelKey: 'settings.uiModeNew' },
]

export const VALID_UI_MODES = UI_MODES.map((m) => m.value)
export const DEFAULT_UI_MODE = 'current'

export function getUiMode() {
  try {
    const stored = localStorage.getItem(STORAGE_KEY)
    return VALID_UI_MODES.includes(stored) ? stored : DEFAULT_UI_MODE
  } catch {
    return DEFAULT_UI_MODE
  }
}

export function setUiMode(mode) {
  const next = VALID_UI_MODES.includes(mode) ? mode : DEFAULT_UI_MODE
  try {
    localStorage.setItem(STORAGE_KEY, next)
  } catch {
    /* ignore */
  }
  applyUiMode(next)
  return next
}

export function applyUiMode(mode = getUiMode()) {
  const next = VALID_UI_MODES.includes(mode) ? mode : DEFAULT_UI_MODE
  document.documentElement.dataset.uiMode = next
  document.documentElement.classList.toggle('ui-new', next === 'new')
  document.documentElement.classList.toggle('ui-current', next === 'current')
  return next
}

export function initUiMode() {
  return applyUiMode(getUiMode())
}
