<template>
  <Teleport to="body">
    <div v-if="show && uld" class="zlb-mask zlb-print-mask" @click.self="$emit('close')">
      <div class="zlb-modal zlb-print" role="dialog" aria-modal="true">
        <header class="zlb-modal-h">
          <h2>{{ t('ulds.labelEditor.printTitle') }}</h2>
          <button type="button" class="zlb-btn zlb-btn-ghost" @click="$emit('close')">&#10005;</button>
        </header>

        <div class="zlb-modal-body">
          <p v-if="!uld.backendId" class="zlb-alert-warn">{{ t('ulds.labelEditor.saveFirst') }}</p>
          <p v-if="emptyFields.length" class="zlb-alert-warn">
            <strong>{{ t('ulds.labelEditor.warningsTitle') }}:</strong>
            {{ t('ulds.labelEditor.emptyFields', { fields: emptyFields.join(', ') }) }}
          </p>

          <p class="zlb-sect">{{ t('ulds.labelEditor.secTpl') }}</p>
          <div class="zlb-mopts">
            <label>
              {{ t('ulds.labelEditor.template') }}
              <select v-model="selectedTemplateId" :disabled="!templates.length">
                <option v-for="tpl in templates" :key="tpl.id" :value="tpl.id">
                  {{ tpl.name }} ({{ tpl.widthInches }}×{{ tpl.heightInches }} {{ t('ulds.labelEditor.inches') }}){{ tpl.isDefault ? ' · ' + t('ulds.labelEditor.defaultTemplate') : '' }}
                </option>
              </select>
            </label>
            <label>
              {{ t('ulds.labelEditor.quantity') }}
              <input v-model.number="quantity" type="number" min="1" max="100" />
            </label>
          </div>

          <p class="zlb-sect">{{ t('ulds.labelEditor.uldNumber') }}</p>
          <label>
            {{ t('ulds.labelEditor.uldNumber') }}
            <span class="zlb-seg">
              <button type="button" :class="{ on: !numericOnly }" @click="numericOnly = false">{{ t('ulds.labelEditor.allChars') }}</button>
              <button type="button" :class="{ on: numericOnly }" @click="numericOnly = true">{{ t('ulds.labelEditor.numericOnly') }}</button>
            </span>
          </label>
          <p class="zlb-hint">{{ t('ulds.labelEditor.overridesHint') }}</p>
          <p class="zlb-hint">{{ t('ulds.labelEditor.printFilterHint') }}</p>

          <p class="zlb-sect">{{ t('ulds.labelEditor.dataFields') }}</p>

          <fieldset :disabled="!uld.backendId" class="zlb-fields">
            <label>
              {{ t('ulds.labelEditor.sealNumber') }}
              <input v-model="overrides.SEAL" type="text" class="zlb-mono" />
            </label>
            <label>
              {{ t('ulds.labelEditor.destination') }}
              <input v-model="overrides.DESTINATION" type="text" maxlength="3" class="zlb-upper" />
            </label>
            <label>
              {{ t('ulds.labelEditor.loadedBy') }}
              <input v-model="overrides.LOADED_BY" type="text" />
            </label>
            <label>
              {{ t('ulds.labelEditor.weighedBy') }}
              <input v-model="overrides.WEIGHED_BY" type="text" />
            </label>
            <label>
              {{ t('ulds.labelEditor.confirmedWith') }}
              <input v-model="overrides.CONFIRMED_WITH" type="text" />
            </label>
          </fieldset>

          <div v-if="zplText">
            <label>{{ t('ulds.labelEditor.zplPreview') }}</label>
            <textarea v-model="zplText" readonly class="zlb-mono" rows="6"></textarea>
          </div>
        </div>

        <div class="zlb-modal-f">
          <button type="button" class="zlb-btn" @click="clearOverrides">{{ t('ulds.labelEditor.clear') }}</button>
          <div class="zlb-sp"></div>
          <button type="button" class="zlb-btn" :disabled="busy || !canGenerate" @click="onDownload('ZPL')">
            {{ busy === 'ZPL' ? t('ulds.labelEditor.generating') : t('ulds.labelEditor.downloadZpl') }}
          </button>
          <button type="button" class="zlb-btn" :disabled="busy || !canGenerate" @click="onDownload('PDF')">
            {{ busy === 'PDF' ? t('ulds.labelEditor.generating') : t('ulds.labelEditor.downloadPdf') }}
          </button>
          <button type="button" class="zlb-btn" :disabled="!zplText" @click="onCopyZpl">{{ t('ulds.labelEditor.copyZpl') }}</button>
          <button type="button" class="zlb-btn" @click="$emit('close')">{{ t('common.cancel') }}</button>
          <button type="button" class="zlb-btn zlb-btn-pri" :disabled="busy || !canGenerate" @click="onPrintPdf">
            {{ busy === 'PDF' ? t('ulds.labelEditor.generating') : t('ulds.labelEditor.printPdf') }}
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToastStore } from '../stores/toast'
import { extractError } from '../utils/error'
import { labelTemplatesApi, uldLabelsApi, downloadBlob } from '../api/labels'

const props = defineProps({
  show: { type: Boolean, default: false },
  uld: { type: Object, default: null },
  templateId: { type: [String, Object], default: null },
})

defineEmits(['close'])

const { t } = useI18n()
const toast = useToastStore()

const templates = ref([])
const selectedTemplateId = ref(null)
const quantity = ref(1)
const busy = ref(null)
const zplText = ref('')
const numericOnly = ref(false)
const overrides = ref({ SEAL: '', DESTINATION: '', LOADED_BY: '', WEIGHED_BY: '', CONFIRMED_WITH: '' })

const canGenerate = computed(() => !!props.uld?.backendId && templates.value.length > 0)

const previewData = computed(() => {
  const u = props.uld || {}
  const rawNumber = u.uldNumber || ''
  const origin = /^([A-Za-z]{3})\b/.exec(String(u.route || '').trim())?.[1]?.toUpperCase() || ''
  return {
    ULD_NUMBER: numericOnly.value ? rawNumber.replace(/\D/g, '') : rawNumber,
    ORIGIN: origin,
  }
})

const emptyFields = computed(() => {
  const checks = [
    [props.uld?.uldNumber, t('ulds.labelEditor.uldNumber')],
    [overrides.value.DESTINATION, t('ulds.labelEditor.destination')],
    [overrides.value.LOADED_BY, t('ulds.labelEditor.loadedBy')],
    [overrides.value.WEIGHED_BY, t('ulds.labelEditor.weighedBy')],
    [overrides.value.CONFIRMED_WITH, t('ulds.labelEditor.confirmedWith')],
    [overrides.value.SEAL, t('ulds.labelEditor.sealNumber')],
  ]
  return checks.filter(([v]) => !String(v || '').trim()).map(([, label]) => label)
})

async function loadTemplates() {
  try {
    const res = await labelTemplatesApi.getAll('PALLET')
    templates.value = Array.isArray(res.data) ? res.data : []
    const preferred = templates.value.find(tp => tp.id === props.templateId)
      || templates.value.find(tp => tp.isDefault)
      || templates.value[0]
    selectedTemplateId.value = preferred?.id || null
  } catch (e) {
    toast.error(extractError(e))
  }
}

function buildPayload(format) {
  const clean = {}
  for (const [k, v] of Object.entries(overrides.value)) {
    const s = String(v ?? '').trim()
    if (s) clean[k] = s
  }
  clean.ORIGIN = previewData.value.ORIGIN
  if (numericOnly.value) {
    clean.ULD_NUMBER = (props.uld.uldNumber || '').replace(/\D/g, '')
  }
  return {
    ids: [props.uld.backendId],
    format,
    templateId: selectedTemplateId.value || null,
    quantity: Math.max(1, Math.min(100, Number(quantity.value) || 1)),
    overrides: { [props.uld.backendId]: clean },
  }
}

async function fetchLabel(format) {
  return uldLabelsApi.downloadPallet(buildPayload(format))
}

async function onDownload(format) {
  if (!canGenerate.value) return
  busy.value = format
  try {
    const { blob, fileName } = await fetchLabel(format)
    if (format === 'ZPL') zplText.value = await blob.text()
    downloadBlob(blob, fileName)
    toast.success(t('ulds.labelEditor.generated'))
  } catch (e) {
    toast.error(extractError(e))
  } finally {
    busy.value = null
  }
}

async function onPrintPdf() {
  if (!canGenerate.value) return
  busy.value = 'PDF'
  let url = null
  try {
    const { blob } = await fetchLabel('PDF')
    url = URL.createObjectURL(blob)
    const win = window.open(url, '_blank')
    if (!win) downloadBlob(blob, 'PALLET_LABELS.pdf')
    toast.success(t('ulds.labelEditor.generated'))
  } catch (e) {
    toast.error(extractError(e))
  } finally {
    busy.value = null
    if (url) setTimeout(() => URL.revokeObjectURL(url), 60000)
  }
}

async function onCopyZpl() {
  if (!zplText.value) return
  try {
    await navigator.clipboard.writeText(zplText.value)
  } catch {
    const ta = document.createElement('textarea')
    ta.value = zplText.value
    document.body.appendChild(ta)
    ta.select()
    document.execCommand('copy')
    ta.remove()
  }
  toast.success(t('ulds.labelEditor.copied'))
}

function clearOverrides() {
  overrides.value = { SEAL: '', DESTINATION: '', LOADED_BY: '', WEIGHED_BY: '', CONFIRMED_WITH: '' }
}

watch(() => [props.show, props.uld?.uid], ([open]) => {
  if (!open || !props.uld) return
  overrides.value = {
    SEAL: props.uld.sealNumber || '',
    DESTINATION: props.uld.destination || '',
    LOADED_BY: props.uld.loadedBy || '',
    WEIGHED_BY: props.uld.weighedBy || '',
    CONFIRMED_WITH: props.uld.confirmedWith || '',
  }
  numericOnly.value = false
  zplText.value = ''
  loadTemplates()
})
</script>

<style scoped>
.zlb-mask { position: fixed; inset: 0; background: rgba(10,16,22,.55); backdrop-filter: blur(4px); z-index: 120; display: flex; align-items: center; justify-content: center; padding: 16px; }
.zlb-modal { background: var(--pn); border: 1px solid var(--ln); border-radius: 14px; width: 100%; max-width: 560px; max-height: 92vh; display: flex; flex-direction: column; box-shadow: var(--shadow-lg); overflow: hidden;
  --bg:#eef2f6; --bg2:#e4eaf1; --pn:#ffffff; --pn2:#f7f9fc; --ink:#0f1b24; --mut:#5c6b7a; --ln:#d5dee8; --ln2:#e8eef4;
  --ac:#0d7c86; --ac2:#0a636b; --ac-soft:rgba(13,124,134,.12); --onac:#ffffff;
  --ok:#0b7a42; --ok-soft:rgba(11,122,66,.12); --err:#c62828; --err-soft:rgba(198,40,40,.1);
  --warn:#b26a00; --shadow:0 1px 2px rgba(15,27,36,.06),0 4px 16px rgba(15,27,36,.06); --shadow-lg:0 8px 28px rgba(15,27,36,.12);
  --radius:10px; --radius-sm:7px; --font:system-ui,-apple-system,"Segoe UI",Roboto,"Helvetica Neue",Arial,sans-serif;
}
html[data-theme='tokyo'] .zlb-modal {
  --bg:#0d1318; --bg2:#111920; --pn:#171f27; --pn2:#1c2630; --ink:#e8eef4; --mut:#93a4b3; --ln:#2a3744; --ln2:#22303c;
  --ac:#3ec4d0; --ac2:#2aa8b4; --ac-soft:rgba(62,196,208,.14); --onac:#062228;
  --ok:#3dd68c; --ok-soft:rgba(61,214,140,.14); --err:#ff6b6b; --err-soft:rgba(255,107,107,.12);
  --warn:#ffb74d; --shadow:0 1px 2px rgba(0,0,0,.25),0 4px 16px rgba(0,0,0,.2); --shadow-lg:0 10px 32px rgba(0,0,0,.35);
}
.zlb-modal-h { display:flex; align-items:center; gap:10px; padding:14px 16px; border-bottom:1px solid var(--ln); background:var(--pn2); }
.zlb-modal-h h2 { font-size:16px; margin:0; flex:1; font-weight:700; color:var(--ink); }
.zlb-modal-body { padding:16px; overflow:auto; flex:1; color:var(--ink); font:14px/1.45 var(--font); }
.zlb-modal-f { padding:12px 16px; border-top:1px solid var(--ln); display:flex; flex-wrap:wrap; gap:8px; justify-content:flex-end; align-items:center; background:var(--pn2); }
.zlb-sp { flex:1; }
.zlb-modal label { display:block; font-size:12px; color:var(--mut); margin-bottom:10px; font-weight:500; }
.zlb-modal input, .zlb-modal select, .zlb-modal textarea { width:100%; font:inherit; color:var(--ink); background:var(--bg); border:1px solid var(--ln); border-radius:var(--radius-sm); padding:7px 9px; margin-top:4px; }
.zlb-modal input:hover, .zlb-modal select:hover, .zlb-modal textarea:hover { border-color:var(--mut); }
.zlb-modal input:focus, .zlb-modal select:focus, .zlb-modal textarea:focus, .zlb-modal button:focus-visible { outline:2px solid var(--ac); outline-offset:1px; }
.zlb-modal textarea { resize:vertical; min-height:48px; }
.zlb-sect { font-size:11px; margin:14px 0 8px; padding:0; text-transform:uppercase; letter-spacing:.06em; color:var(--mut); font-weight:700; }
.zlb-sect:first-of-type { margin-top:0; }
.zlb-mopts { display:grid; grid-template-columns:1fr 1fr; gap:10px; margin-bottom:14px; padding-bottom:14px; border-bottom:1px solid var(--ln); }
.zlb-modal ::-webkit-scrollbar { width:8px; height:8px; }
.zlb-modal ::-webkit-scrollbar-thumb { background:var(--ln); border-radius:4px; }
.zlb-modal ::-webkit-scrollbar-thumb:hover { background:var(--ac); }
.zlb-modal ::-webkit-scrollbar-track { background:transparent; }
.zlb-mopts label { margin:0; }
.zlb-hint { font-size:11px; color:var(--mut); margin:-6px 0 12px; }
.zlb-fields { border:0; padding:0; margin:0; display:grid; grid-template-columns:1fr 1fr; gap:0 12px; }
.zlb-fields label { margin-bottom:10px; }
.zlb-mono { font-family:ui-monospace,Consolas,monospace; }
.zlb-upper { text-transform:uppercase; }
.zlb-seg { display:flex; border:1px solid var(--ln); border-radius:var(--radius-sm); overflow:hidden; margin-top:4px; }
.zlb-seg button { flex:1; padding:7px 10px; font:inherit; font-size:12px; font-weight:600; color:var(--mut); background:var(--bg); border:0; cursor:pointer; }
.zlb-seg button.on { background:var(--ac-soft); color:var(--ac); }
.zlb-alert-warn { font-size:12px; font-weight:600; color:var(--warn); background:var(--err-soft); border:1px solid var(--warn); border-radius:var(--radius-sm); padding:8px 10px; margin:0 0 12px; }
.zlb-btn { font:inherit; font-size:12px; color:var(--ink); background:var(--pn); border:1px solid var(--ln); border-radius:var(--radius-sm); padding:7px 12px; cursor:pointer; line-height:1.2; box-shadow:0 1px 0 rgba(255,255,255,.04); }
.zlb-btn:hover { border-color:var(--ac); background:var(--ac-soft); }
.zlb-btn:disabled { opacity:.5; cursor:not-allowed; }
.zlb-btn-pri { background:linear-gradient(180deg,var(--ac),var(--ac2)); color:var(--onac); border-color:transparent; font-weight:600; }
.zlb-btn-pri:hover { filter:brightness(1.06); background:linear-gradient(180deg,var(--ac),var(--ac2)); }
.zlb-btn-ghost { background:transparent; }
</style>
