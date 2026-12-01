import { ref } from 'vue'
import { DEFAULT_UI_MODE, getUiMode, setUiMode, UI_MODES, VALID_UI_MODES } from '@/utils/uiMode'

const uiMode = ref(getUiMode())

export function useUiMode() {
  function updateUiMode(mode) {
    uiMode.value = setUiMode(mode)
  }

  return {
    uiMode,
    updateUiMode,
    uiModes: UI_MODES,
    validUiModes: VALID_UI_MODES,
    defaultUiMode: DEFAULT_UI_MODE,
  }
}
