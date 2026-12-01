<template>
  <Teleport to="body">
    <div v-if="show && uld" class="zlb-editor-mask" @click.self="$emit('close')">
      <div class="zlb-editor" role="dialog" aria-modal="true" :style="editorStyle">
        <!-- Header -->
        <header class="zlb-appbar">
          <div class="brand">
            <div class="logo" aria-hidden="true">Z</div>
            <h1>{{ t('ulds.labelEditor.title') }}<span>Pallet Tag · {{ currentTemplate?.name || '—' }} · {{ uld.uldNumber || '—' }}</span></h1>
          </div>
          <div class="sp"></div>
          <div class="actions">
            <button type="button" class="zlb-btn" :disabled="!canEdit || !hist.length" :title="t('ulds.labelEditor.undo')" @click="undo">&#8630; {{ t('ulds.labelEditor.undo') }}</button>
            <button type="button" class="zlb-btn" :disabled="!canEdit || !fut.length" :title="t('ulds.labelEditor.redo')" @click="redo">&#8631; {{ t('ulds.labelEditor.redo') }}</button>
            <button type="button" class="zlb-btn zlb-eraser" :class="{ on: eraser }" :disabled="!canEdit" :aria-pressed="eraser" :title="t('ulds.labelEditor.eraserHint')" @click="toggleEraser">
              <component :is="icons.Eraser" :size="14" :stroke-width="2" /> {{ t('ulds.labelEditor.eraser') }}
            </button>
            <button type="button" class="zlb-btn zlb-btn-pri" @click="onPrint">&#128424; {{ t('ulds.labelEditor.print') }}</button>
            <button type="button" class="zlb-btn zlb-icon-btn" :title="editorMaximized ? t('ulds.labelEditor.restore') : t('ulds.labelEditor.maximize')" :aria-label="editorMaximized ? t('ulds.labelEditor.restore') : t('ulds.labelEditor.maximize')" @click="toggleMaximize">{{ editorMaximized ? '\u2921' : '\u2922' }}</button>
            <button type="button" class="zlb-btn zlb-btn-ghost" @click="$emit('close')">{{ t('common.close') }}</button>
          </div>
        </header>

        <div class="zlb-main">
          <!-- Columna izquierda -->
          <aside class="col">
            <details class="pn" open>
              <summary>{{ t('ulds.labelEditor.labelSize') }}</summary>
              <div class="body">
                <label>{{ t('ulds.labelEditor.sizePreset') }}
                  <select v-model="sizePreset" :disabled="!canEdit">
                    <option value="custom">{{ t('ulds.labelEditor.custom') }}</option>
                    <option v-for="s in SIZE_PRESETS" :key="s.name" :value="s.name">{{ s.name }}</option>
                  </select>
                </label>
                <div class="g2">
                  <label>{{ t('ulds.labelEditor.widthMm') }}<input v-model.number="labelW" type="number" step="0.1" min="10" :disabled="!canEdit" @change="onSizeChange" /></label>
                  <label>{{ t('ulds.labelEditor.heightMm') }}<input v-model.number="labelH" type="number" step="0.1" min="10" :disabled="!canEdit" @change="onSizeChange" /></label>
                </div>
                <label>{{ t('ulds.labelEditor.dpi') }}
                  <select v-model.number="dpi" :disabled="!canEdit">
                    <option :value="203">203 dpi (ZD421)</option>
                    <option :value="300">300 dpi</option>
                  </select>
                </label>
                <p class="size-in" aria-live="polite">{{ sizeInches }}</p>
                <label class="ck"><input v-model="snap" type="checkbox" :disabled="!canEdit" /> {{ t('ulds.labelEditor.snapGrid') }}</label>
                <label>{{ t('ulds.labelEditor.guides') }}
                  <select v-model.number="guideTolerance" :disabled="!canEdit">
                    <option :value="0">{{ t('ulds.labelEditor.guidesOff') }}</option>
                    <option :value="3">3 px</option>
                    <option :value="5">5 px</option>
                    <option :value="8">8 px</option>
                  </select>
                </label>
                <label v-if="snap">{{ t('ulds.labelEditor.snapStep') }}
                  <select v-model.number="snapStep" :disabled="!canEdit">
                    <option :value="0.125">1/8 in · 3.2 mm</option>
                    <option :value="0.25">1/4 in · 6.4 mm</option>
                    <option :value="0.5">1/2 in · 12.7 mm</option>
                    <option :value="1">1 in · 25.4 mm</option>
                  </select>
                </label>
              </div>
            </details>

            <details v-if="canEdit" class="pn" open>
              <summary>{{ t('ulds.labelEditor.insertEl') }}</summary>
              <div class="body">
                <div class="g2">
                  <button type="button" @click="add('text')">{{ t('ulds.labelEditor.elText') }}</button>
                  <button type="button" @click="add('bar')">{{ t('ulds.labelEditor.elBar') }}</button>
                  <button type="button" @click="add('qr')">{{ t('ulds.labelEditor.elQr') }}</button>
                  <button type="button" @click="add('line')">{{ t('ulds.labelEditor.elLineH') }}</button>
                  <button type="button" @click="add('vline')">{{ t('ulds.labelEditor.elLineV') }}</button>
                  <button type="button" @click="add('rect')">{{ t('ulds.labelEditor.elRect') }}</button>
                  <button type="button" @click="add('ellipse')">{{ t('ulds.labelEditor.elEllipse') }}</button>
                  <button type="button" @click="pickImage">{{ t('ulds.labelEditor.elImage') }}</button>
                </div>
                <input ref="imgFile" type="file" accept="image/*" class="zlb-hidden" />
                <p class="help">{{ t('ulds.labelEditor.insertHelp') }}</p>
              </div>
            </details>

            <details class="pn" open>
              <summary>{{ t('ulds.labelEditor.templates') }}</summary>
              <div class="body">
                <label>{{ t('ulds.labelEditor.template') }}
                  <select v-model="selectedTemplateId" :disabled="!templates.length" @change="onTemplateChange">
                    <option v-for="tpl in templates" :key="tpl.id" :value="tpl.id">
                      {{ tpl.name }}{{ tpl.isDefault ? ' ⭐' : '' }}
                    </option>
                  </select>
                </label>
                <template v-if="canEdit">
                  <div class="g2">
                    <button type="button" class="zlb-btn-pri" @click="onNewTemplate">{{ t('ulds.labelEditor.newTemplate') }}</button>
                    <button type="button" @click="onDeleteTemplate">{{ t('ulds.labelEditor.deleteTemplate') }}</button>
                  </div>
                  <button type="button" class="zlb-btn" style="width:100%;margin-top:6px" @click="onToggleDefault">{{ t('ulds.labelEditor.setDefault') }}</button>
                  <hr class="sep">
                  <label>{{ t('ulds.labelEditor.name') }}<input v-model="tplName" type="text" /></label>
                  <button type="button" class="zlb-btn-pri" style="width:100%" :disabled="savingTpl" @click="onSaveTemplate">
                    {{ savingTpl ? t('ulds.labelEditor.generating') : t('ulds.labelEditor.saveTemplate') }}
                  </button>
                </template>
                <p v-if="templatesError" class="help zlb-err">{{ templatesError }}</p>
                <p v-else-if="!templates.length && !loadingTemplates" class="help">{{ t('ulds.labelEditor.noTemplate') }}</p>
              </div>
            </details>
          </aside>

          <!-- Centro: canvas -->
          <section class="workspace">
            <div class="zoombar">
              <span class="zlabel">{{ t('ulds.labelEditor.zoom') }}</span>
              <button type="button" class="zlb-btn zstep" :title="t('ulds.labelEditor.zoomOut')" :aria-label="t('ulds.labelEditor.zoomOut')" @click="zoomBy(-0.1)">&minus;</button>
              <input v-model.number="zoom" class="zoom-range" type="range" min="0.2" max="4" step="0.05" :aria-label="t('ulds.labelEditor.zoom')" />
              <button type="button" class="zlb-btn zstep" :title="t('ulds.labelEditor.zoomIn')" :aria-label="t('ulds.labelEditor.zoomIn')" @click="zoomBy(0.1)">+</button>
              <span class="zoom-pct">{{ zoomPct }}%</span>
              <button type="button" class="zlb-btn" :title="t('ulds.labelEditor.fitHint')" @click="fitToView">{{ t('ulds.labelEditor.fit') }}</button>
              <button type="button" class="zlb-btn" :title="t('ulds.labelEditor.resetZoomHint')" @click="zoom = 1.8">{{ t('ulds.labelEditor.resetZoom') }}</button>
            </div>
            <p class="shortcuts">{{ t('ulds.labelEditor.shortcutsHint') }}</p>
            <div class="zlb-status" :class="statusKind" aria-live="polite">
              <span class="status-main">{{ statusText }}</span>
              <span v-if="dragInfo" class="status-drag">
                X {{ mmToIn(dragInfo.x) }}" · Y {{ mmToIn(dragInfo.y) }}" · {{ mmToIn(dragInfo.w) }}" × {{ mmToIn(dragInfo.h) }}"
                <template v-if="dragInfo.gx"> · {{ t('ulds.labelEditor.guideActive') }} X</template>
                <template v-if="dragInfo.gy"> · {{ t('ulds.labelEditor.guideActive') }} Y</template>
              </span>
              <span v-else-if="cursorIn" class="status-cursor">X {{ cursorIn.x }}" · Y {{ cursorIn.y }}"</span>
            </div>
            <div ref="scrollEl" class="scrollarea">
              <div class="canvas-wrap" :style="{ width: stageW + 26 + 'px', height: stageH + 26 + 'px' }">
                <div class="ruler-h" :style="{ '--inch': inchPx, '--quarter': quarterPx, '--eighth': eighthPx, width: stageW + 'px' }">
                  <span v-for="i in rulerHLabels" :key="'h' + i" :style="{ left: (i * pxPerInch) + 'px' }">{{ i }}"</span>
                </div>
                <div class="ruler-v" :style="{ '--inch': inchPx, '--quarter': quarterPx, '--eighth': eighthPx, height: stageH + 'px' }">
                  <span v-for="i in rulerVLabels" :key="'v' + i" :style="{ top: (i * pxPerInch) + 'px' }">{{ i }}"</span>
                </div>
                <div class="ruler-corner" aria-hidden="true">{{ t('ulds.labelEditor.inches') }}</div>
                <div class="stage" :style="{ width: stageW + 'px', height: stageH + 'px' }">
                <div ref="labelEl" class="label" :class="{ grid: snap, eraser }" :style="[labelStyle, gridStyle]" @pointerdown="onCanvasDown" @pointermove="onLabelMove" @pointerleave="cursorIn = null">
                  <div class="guides" aria-hidden="true">
                    <i v-for="(gx, i) in guides.x" :key="'gx' + i" class="guide gx" :style="{ left: gx + 'mm' }"></i>
                    <i v-for="(gy, i) in guides.y" :key="'gy' + i" class="guide gy" :style="{ top: gy + 'mm' }"></i>
                  </div>
                  <div v-for="e in els" :key="e._id" :data-id="e._id" class="el" :class="[e.t, { sel: selIds.includes(e._id) }]" :style="elStyle(e)" @pointerdown.stop="onElDown($event, e)">
                    <template v-if="e.t === 'text'">
                      <span :style="textStyle(e)">{{ resolveText(e) }}</span>
                    </template>
                    <template v-else-if="e.t === 'bar'">
                      <div class="barstripes" :style="{ height: e.hr ? '80%' : '100%', background: barStripes(e) }"></div>
                      <div v-if="e.hr" class="bartext">{{ resolveBar(e) }}</div>
                    </template>
                    <template v-else-if="e.t === 'rect'">
                      <div class="shapebox" :style="{ border: (e.th || 0.7) + 'mm ' + lineStyle(e.ls) + ' #000', borderRadius: (e.radius || 0) + 'mm', background: e.fill ? '#000' : 'transparent' }"></div>
                    </template>
                    <template v-else-if="e.t === 'ellipse'">
                      <div class="shapebox" :style="{ border: (e.th || 0.7) + 'mm ' + lineStyle(e.ls) + ' #000', borderRadius: '50%', background: e.fill ? '#000' : 'transparent' }"></div>
                    </template>
                    <template v-else-if="e.t === 'image'">
                      <img v-if="e.src" :src="e.src" :alt="e.name || ''" draggable="false" />
                      <div v-else class="imgempty">{{ t('ulds.labelEditor.noImage') }}</div>
                    </template>
                    <template v-else-if="e.t === 'line'">
                      <div class="linebox" :style="lineStyleFor(e)"></div>
                    </template>
                    <i v-if="canEdit && e._id === selId" class="hd" @pointerdown.stop="onHandleDown($event, e)"></i>
                  </div>
                </div>
                </div>
              </div>
            </div>
          </section>

          <!-- Columna derecha -->
          <aside class="col">
            <details class="pn" open>
              <summary>{{ t('ulds.labelEditor.dataFields') }}</summary>
              <div class="body">
                <p v-if="!boundEls.length" class="mut">{{ t('ulds.labelEditor.noBoundFields') }}</p>
                <div v-for="e in boundEls" :key="e._id" class="dataitem">
                  <span class="mut">{{ fieldLabel(e) }}</span>
                  <strong :class="{ empty: !String(resolveText(e) || '').trim() }">{{ resolveText(e) || '—' }}</strong>
                </div>
                <p v-if="emptyBound.length" class="zlb-alert-warn">{{ t('ulds.labelEditor.emptyFields', { fields: emptyBound.join(', ') }) }}</p>
              </div>
            </details>

            <details v-if="canEdit" class="pn" open>
              <summary>{{ t('ulds.labelEditor.props') }}</summary>
              <div class="body">
                <p v-if="!selEl" class="mut">{{ t('ulds.labelEditor.selectEl') }}</p>
                <template v-else-if="selEl">
                  <div class="g2">
                    <label>X<input v-model.number="selEl.x" type="number" step="0.5" @change="pushHist" /></label>
                    <label>Y<input v-model.number="selEl.y" type="number" step="0.5" @change="pushHist" /></label>
                    <label>{{ t('ulds.labelEditor.widthMm').split(' ')[0] }}<input v-model.number="selEl.w" type="number" step="0.5" @change="pushHist" /></label>
                    <label>{{ t('ulds.labelEditor.heightMm').split(' ')[0] }}<input v-model.number="selEl.h" type="number" step="0.5" @change="pushHist" /></label>
                  </div>
                  <p class="size-in">{{ selInches }}</p>
                  <template v-if="selEl.t === 'text'">
                    <label>{{ t('ulds.labelEditor.elementTxt') }}<textarea v-model="selEl.txt" rows="2" @change="pushHist"></textarea></label>
                    <label>{{ t('ulds.labelEditor.font') }}
                      <select v-model="selEl.f">
                        <option v-for="fn in FONT_LIST" :key="fn[0]" :value="fn[0]">{{ fn[1] }}</option>
                      </select>
                    </label>
                    <label>{{ t('ulds.labelEditor.wrapMode') }}
                      <select v-model="selEl.wr">
                        <option value="wrap">{{ t('ulds.labelEditor.wrWrap') }}</option>
                        <option value="fit">{{ t('ulds.labelEditor.wrFit') }}</option>
                        <option value="grow">{{ t('ulds.labelEditor.wrGrow') }}</option>
                        <option value="one">{{ t('ulds.labelEditor.wrOne') }}</option>
                      </select>
                    </label>
                    <div class="g2">
                      <label>pt<input v-model.number="selEl.pt" type="number" step="0.5" /></label>
                      <label>{{ t('ulds.labelEditor.align') }}
                        <select v-model="selEl.al">
                          <option value="l">{{ t('ulds.labelEditor.alignL') }}</option>
                          <option value="c">{{ t('ulds.labelEditor.alignC') }}</option>
                          <option value="r">{{ t('ulds.labelEditor.alignR') }}</option>
                        </select>
                      </label>
                    </div>
                    <div class="g2">
                      <label class="ck"><input v-model="selEl.b" type="checkbox" /> {{ t('ulds.labelEditor.bold') }}</label>
                      <label class="ck"><input v-model="selEl.i" type="checkbox" /> {{ t('ulds.labelEditor.italic') }}</label>
                      <label class="ck"><input v-model="selEl.u" type="checkbox" /> {{ t('ulds.labelEditor.underline') }}</label>
                      <label class="ck"><input v-model="selEl.field" type="checkbox" :checked="!!selEl.field" @change="toggleField" /> {{ t('ulds.labelEditor.varField') }}</label>
                    </div>
                    <label v-if="selEl.field">{{ t('ulds.labelEditor.elementField') }}
                      <select v-model="selEl.field">
                        <option v-for="k in DATA_KEYS" :key="k" :value="k">{{ k }}</option>
                      </select>
                    </label>
                    <label v-if="selEl.field">{{ t('ulds.labelEditor.name') }}<input v-model="selEl.name" type="text" /></label>
                    <label v-if="selEl.field">{{ t('ulds.labelEditor.fieldType') }}
                      <select v-model="selEl.ftype">
                        <option value="text">{{ t('ulds.labelEditor.typeText') }}</option>
                        <option value="letters">{{ t('ulds.labelEditor.typeLetters') }}</option>
                        <option value="digits">{{ t('ulds.labelEditor.typeDigits') }}</option>
                        <option value="float">{{ t('ulds.labelEditor.typeFloat') }}</option>
                        <option value="formula">{{ t('ulds.labelEditor.typeFormula') }}</option>
                        <option value="date">{{ t('ulds.labelEditor.typeDate') }}</option>
                      </select>
                    </label>
                    <label v-if="selEl.field && selEl.ftype === 'formula'">{{ t('ulds.labelEditor.formulaLabel') }}
                      <input v-model="selEl.formula" type="text" :placeholder="t('ulds.labelEditor.formulaPlaceholder')" />
                      <p class="help">{{ t('ulds.labelEditor.formulaHint') }}</p>
                    </label>
                    <template v-if="selEl.field && selEl.ftype === 'date'">
                      <label>{{ t('ulds.labelEditor.dateMode') }}
                        <select v-model="selEl.dateAuto">
                          <option value="today">{{ t('ulds.labelEditor.dateToday') }}</option>
                          <option value="now">{{ t('ulds.labelEditor.dateNow') }}</option>
                          <option value="none">{{ t('ulds.labelEditor.dateManual') }}</option>
                        </select>
                      </label>
                      <label v-if="selEl.dateAuto !== 'none'">{{ t('ulds.labelEditor.dateFormat') }}
                        <select v-model="selEl.dateFmt">
                          <option v-for="f in DATE_FORMATS" :key="f" :value="f">{{ f }}</option>
                        </select>
                      </label>
                    </template>
                  </template>
                  <template v-else-if="selEl.t === 'bar'">
                    <label>{{ t('ulds.labelEditor.barFormat') }}
                      <select v-model="selEl.barFormat">
                        <option value="CODE128">CODE128</option>
                        <option value="QR">QR</option>
                      </select>
                    </label>
                    <label>{{ t('ulds.labelEditor.barSource') }}
                      <select v-model="selEl.barSource">
                        <option value="fixed">{{ t('ulds.labelEditor.fixedText') }}</option>
                        <option value="field">{{ t('ulds.labelEditor.varField') }}</option>
                      </select>
                    </label>
                    <label v-if="selEl.barSource !== 'field'">{{ t('ulds.labelEditor.elementTxt') }}<input v-model="selEl.txt" type="text" /></label>
                    <label v-else>{{ t('ulds.labelEditor.elementField') }}
                      <select v-model="selEl.barField">
                        <option v-for="k in DATA_KEYS" :key="k" :value="k">{{ k }}</option>
                      </select>
                    </label>
                    <label class="ck"><input v-model="selEl.hr" type="checkbox" /> {{ t('ulds.labelEditor.barTextBelow') }}</label>
                  </template>
                  <template v-else-if="selEl.t === 'line' || selEl.t === 'rect' || selEl.t === 'ellipse'">
                    <label>{{ t('ulds.labelEditor.thickness') }}<input v-model.number="selEl.th" type="number" step="0.1" min="0.2" /></label>
                    <label v-if="selEl.t !== 'line'">{{ t('ulds.labelEditor.lineStyle') }}
                      <select v-model="selEl.ls">
                        <option value="solid">{{ t('ulds.labelEditor.lsSolid') }}</option>
                        <option value="dashed">{{ t('ulds.labelEditor.lsDashed') }}</option>
                        <option value="dotted">{{ t('ulds.labelEditor.lsDotted') }}</option>
                      </select>
                    </label>
                    <label v-if="selEl.t === 'rect'">{{ t('ulds.labelEditor.radius') }}<input v-model.number="selEl.radius" type="number" step="0.5" min="0" /></label>
                    <label v-if="selEl.t !== 'line'" class="ck"><input v-model="selEl.fill" type="checkbox" /> {{ t('ulds.labelEditor.fill') }}</label>
                  </template>
                  <template v-else-if="selEl.t === 'image'">
                    <button type="button" class="zlb-btn" style="width:100%" @click="pickImage">{{ t('ulds.labelEditor.pickImage') }}</button>
                    <p v-if="selEl.src" class="help">{{ t('ulds.labelEditor.imageLoaded', { n: Math.round((selEl.src.length * 0.75) / 1024) }) }}</p>
                  </template>
                  <div class="tb">
                    <button type="button" @click="duplicateSel">{{ t('ulds.labelEditor.duplicate') }}</button>
                    <button type="button" @click="deleteSel">{{ t('ulds.labelEditor.deleteEl') }}</button>
                  </div>
                  <div class="tb">
                    <button type="button" @click="act('al')" :title="t('ulds.labelEditor.alignL')">&#10226;</button>
                    <button type="button" @click="act('ac')" :title="t('ulds.labelEditor.alignC')">&#10227;</button>
                    <button type="button" @click="act('ar')" :title="t('ulds.labelEditor.alignR')">&#10228;</button>
                    <button type="button" @click="act('at')" :title="t('ulds.labelEditor.alignT')">&#10713;</button>
                    <button type="button" @click="act('am')" :title="t('ulds.labelEditor.alignM')">&#10152;</button>
                    <button type="button" @click="act('ab')" :title="t('ulds.labelEditor.alignB')">&#10715;</button>
                  </div>
                  <div class="tb">
                    <button type="button" @click="act('sameW')" :title="t('ulds.labelEditor.sameWidth')">&#8596; W</button>
                    <button type="button" @click="act('sameH')" :title="t('ulds.labelEditor.sameHeight')">&#8597; H</button>
                    <button type="button" @click="act('distH')" :title="t('ulds.labelEditor.distH')">Spread H</button>
                    <button type="button" @click="act('distV')" :title="t('ulds.labelEditor.distV')">Spread V</button>
                  </div>
                  <p class="help">{{ t('ulds.labelEditor.alignHelp') }}</p>
                </template>
              </div>
            </details>

            <details class="pn" open>
              <summary>{{ t('ulds.labelEditor.elements') }}</summary>
              <div class="body">
                <ul class="el-list">
                  <li v-for="e in els" :key="e._id">
                    <button type="button" :class="{ on: selIds.includes(e._id) }" @click="pickEl(e._id, $event)">
                      #{{ e._id }} {{ typeLabel(e.t) }} · {{ e.field || e.txt || '—' }}
                    </button>
                  </li>
                </ul>
              </div>
            </details>
          </aside>
        </div>
        <div class="zlb-resize" :title="t('ulds.labelEditor.resizeHint')" @pointerdown="startEditorResize" @dblclick="resetEditorSize"></div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { useI18n } from 'vue-i18n'
import { useToastStore } from '../stores/toast'
import { useAuthStore } from '../stores/auth'
import { useConfirm } from '../composables/useConfirm'
import { useIcons } from '../composables/useIcons'
import { extractError } from '../utils/error'
import { labelTemplatesApi } from '../api/labels'

const props = defineProps({
  show: { type: Boolean, default: false },
  uld: { type: Object, default: null },
})

const emit = defineEmits(['close', 'open-print'])

const { t } = useI18n()
const toast = useToastStore()
const auth = useAuthStore()
const { confirm } = useConfirm()
const icons = useIcons()

const canEdit = computed(() => ['SUPER_USER', 'ADMIN'].includes(auth.role))

const MM = 96 / 25.4
const INCH_MM = 25.4
const INCH_PX = 96
const MIN_EDITOR_W = 720
const MIN_EDITOR_H = 480
const EDITOR_SIZE_KEY = 'aircargo_uld_label_editor_size'
const EDITOR_PREFS_KEY = 'aircargo_uld_label_editor_prefs'
const SNAP_STEPS = [0.125, 0.25, 0.5, 1]
// Tolerancia de las guías en píxeles de pantalla; 0 = guías desactivadas.
const GUIDE_TOLERANCES = [0, 3, 5, 8]
const GUIDE_TOLERANCE_DEFAULT = 5
// La cuadrícula del lienzo y las subdivisiones de las reglas se dibujan siempre a
// un octavo de pulgada, que es la unidad con la que se leen las coordenadas.
const GRID_INCH = 0.125
// Ctrl/Cmd + flechas mueve exactamente una celda de cuadrícula (1/8"), sin
// depender del paso del imán que tenga elegido el operador.
const GRID_NUDGE_MM = GRID_INCH * INCH_MM
const hasWindow = typeof window !== 'undefined'
const vpW = ref(hasWindow ? window.innerWidth : 1440)
const vpH = ref(hasWindow ? window.innerHeight : 900)

function readEditorPrefs() {
  if (!hasWindow) return {}
  try { return JSON.parse(window.localStorage.getItem(EDITOR_PREFS_KEY) || '{}') || {} } catch { return {} }
}

function clampEditorSize(size) {
  const maxW = Math.max(MIN_EDITOR_W, vpW.value - 20)
  const maxH = Math.max(MIN_EDITOR_H, vpH.value - 20)
  return {
    w: Math.min(Math.max(Math.round(Number(size?.w)) || MIN_EDITOR_W, MIN_EDITOR_W), maxW),
    h: Math.min(Math.max(Math.round(Number(size?.h)) || MIN_EDITOR_H, MIN_EDITOR_H), maxH),
  }
}

function defaultEditorSize() {
  return clampEditorSize({ w: Math.min(1280, vpW.value - 20), h: Math.round(vpH.value * 0.94) })
}

function readEditorSize() {
  if (!hasWindow) return defaultEditorSize()
  try {
    const saved = JSON.parse(window.localStorage.getItem(EDITOR_SIZE_KEY) || 'null')
    if (saved && Number.isFinite(saved.w) && Number.isFinite(saved.h)) return clampEditorSize(saved)
  } catch { /* preferencias corruptas: usar tamaño por defecto */ }
  return defaultEditorSize()
}

function rulerLabels(mm) {
  const count = Math.max(1, Math.floor((Math.max(Number(mm) || 0, 1) - 2) / INCH_MM) + 1)
  return Array.from({ length: count }, (_, i) => i)
}

function mmToIn(v) { return ((Number(v) || 0) / INCH_MM).toFixed(2) }
const DATA_KEYS = ['ULD_NUMBER', 'ULD_TYPE', 'POSITION', 'CONFIG', 'SEAL', 'STATUS', 'DESTINATION', 'LOADED_BY', 'WEIGHED_BY', 'CONFIRMED_WITH', 'GROSS_LBS', 'TARE_LBS', 'NET_LBS', 'GROSS_KG', 'TARE_KG', 'NET_KG', 'AIRLINE', 'AIRLINE_CODE', 'FLIGHT_NUMBER', 'FLIGHT_DATE', 'FLIGHT_ROUTE', 'ORIGIN', 'PIECES', 'MAWBS_COUNT']

const FONT_LIST = [
  ['sans', 'Arial'], ['mono', 'Courier'], ['cond', 'Arial Narrow'], ['impact', 'Impact'],
  ['arialblack', 'Arial Black'], ['verdana', 'Verdana'], ['tahoma', 'Tahoma'], ['trebuchet', 'Trebuchet'],
  ['segoe', 'Segoe UI'], ['calibri', 'Calibri'], ['lucida', 'Lucida'], ['consolas', 'Consolas'],
  ['times', 'Times'], ['georgia', 'Georgia'], ['cambria', 'Cambria'],
]
const FONTS = {
  sans: 'Arial,Helvetica,sans-serif', mono: '"Courier New",Consolas,monospace', cond: '"Arial Narrow",Impact,sans-serif',
  impact: 'Impact,"Arial Black",sans-serif', arialblack: '"Arial Black",Impact,sans-serif', verdana: 'Verdana,sans-serif',
  tahoma: 'Tahoma,sans-serif', trebuchet: '"Trebuchet MS",sans-serif', segoe: '"Segoe UI",system-ui,sans-serif',
  calibri: 'Calibri,sans-serif', lucida: '"Lucida Console",monospace', consolas: 'Consolas,monospace',
  times: '"Times New Roman",serif', georgia: 'Georgia,serif', cambria: 'Cambria,serif',
}

const SIZE_PRESETS = [
  { name: '4 × 6 in (101.6 × 152.4 mm)', w: 101.6, h: 152.4 },
  { name: '4 × 4 in', w: 101.6, h: 101.6 },
  { name: '4 × 3 in', w: 101.6, h: 76.2 },
  { name: '4 × 2 in', w: 101.6, h: 50.8 },
  { name: '3 × 2 in', w: 76.2, h: 50.8 },
  { name: '100 × 150 mm', w: 100, h: 150 },
  { name: '100 × 100 mm', w: 100, h: 100 },
]

const templates = ref([])
const templatesError = ref('')
const loadingTemplates = ref(true)
const selectedTemplateId = ref(null)
const tplName = ref('')
const savingTpl = ref(false)

const els = ref([])
const selIds = ref([]) // selección en grupo (Shift+clic); el último es el primario
const selId = computed(() => selIds.value[selIds.value.length - 1] ?? null)
const eraser = ref(false)
const nextId = ref(1)
const labelW = ref(101.6)
const labelH = ref(152.4)
const dpi = ref(203)
const zoom = ref(1.8)
const editorPrefs = readEditorPrefs()
const snap = ref(editorPrefs.snap !== false)
const snapStep = ref(SNAP_STEPS.includes(Number(editorPrefs.snapStep)) ? Number(editorPrefs.snapStep) : GRID_INCH)
const guideTolerance = ref(GUIDE_TOLERANCES.includes(Number(editorPrefs.guideTolerance)) ? Number(editorPrefs.guideTolerance) : GUIDE_TOLERANCE_DEFAULT)
const sizePreset = ref('custom')
const editorSize = ref(readEditorSize())
const editorMaximized = ref(false)
const cursorIn = ref(null)
const scrollEl = ref(null)
const labelEl = ref(null)
// Guías de alineación que se muestran mientras se arrastra (posición en mm).
const guides = ref({ x: [], y: [] })
// Lectura en pulgadas del elemento mientras se mueve o redimensiona.
const dragInfo = ref(null)

const hist = ref([])
const fut = ref([])

const currentTemplate = computed(() => templates.value.find(tp => tp.id === selectedTemplateId.value) || null)
const selEl = computed(() => els.value.find(e => e._id === selId.value) || null)
const boundEls = computed(() => els.value.filter(e => e.field))

const stageW = computed(() => Math.round(labelW.value * MM * zoom.value))
const stageH = computed(() => Math.round(labelH.value * MM * zoom.value))
const pxPerInch = computed(() => INCH_PX * zoom.value)
const inchPx = computed(() => pxPerInch.value.toFixed(2) + 'px')
const quarterPx = computed(() => (pxPerInch.value / 4).toFixed(2) + 'px')
const eighthPx = computed(() => (pxPerInch.value / 8).toFixed(2) + 'px')
const rulerHLabels = computed(() => rulerLabels(labelW.value))
const rulerVLabels = computed(() => rulerLabels(labelH.value))
const zoomPct = computed(() => Math.round(zoom.value * 100))
const sizeInches = computed(() => `${(labelW.value / INCH_MM).toFixed(2)} × ${(labelH.value / INCH_MM).toFixed(2)} in`)
const selInches = computed(() => {
  const e = selEl.value
  if (!e) return ''
  return `X ${mmToIn(e.x)}" · Y ${mmToIn(e.y)}" · ${mmToIn(e.w)}" × ${mmToIn(e.h)}"`
})
const labelStyle = computed(() => ({
  width: labelW.value + 'mm',
  height: labelH.value + 'mm',
  transform: `scale(${zoom.value})`,
}))
const gridStyle = computed(() => {
  if (!snap.value) return {}
  const minor = (GRID_INCH * INCH_MM).toFixed(2) + 'mm'
  const major = INCH_MM.toFixed(2) + 'mm'
  const line = 'var(--ac-soft) 1px, transparent 1px'
  const strong = 'color-mix(in srgb, var(--ac) 45%, transparent) 1px, transparent 1px'
  // La primera capa de background-image queda encima: las líneas de 1" van
  // primero para que las de 1/8 no las tapen en su misma posición.
  return {
    backgroundImage: `linear-gradient(${strong}), linear-gradient(90deg, ${strong}), linear-gradient(${line}), linear-gradient(90deg, ${line})`,
    backgroundSize: `${major} ${major}, ${major} ${major}, ${minor} ${minor}, ${minor} ${minor}`,
  }
})
const editorStyle = computed(() => {
  if (editorMaximized.value) {
    return { width: Math.max(MIN_EDITOR_W, vpW.value - 20) + 'px', height: Math.max(MIN_EDITOR_H, vpH.value - 20) + 'px' }
  }
  return { width: editorSize.value.w + 'px', height: editorSize.value.h + 'px' }
})

const statusText = computed(() => {
  // El borrador es un modo: mientras está activo, la barra recuerda qué hace
  // cada gesto (clic = elemento completo, arrastre sobre texto = letras).
  if (eraser.value) return t('ulds.labelEditor.eraserHint')
  const e = selEl.value
  const base = `${sizeInches.value} · ${els.value.length} · ${t('ulds.labelEditor.zoom')}: ${zoomPct.value}%`
  if (selIds.value.length > 1) return `${selIds.value.length} · ${base}`
  if (!e) return base
  return `${typeLabel(e.t)} · X ${mmToIn(e.x)}" · Y ${mmToIn(e.y)}" · ${mmToIn(e.w)}" × ${mmToIn(e.h)}"`
})
const statusKind = ref('')

// Vista previa con valores reales del ULD
const previewData = computed(() => {
  const u = props.uld || {}
  const origin = /^([A-Za-z]{3})\b/.exec(String(u.route || '').trim())?.[1]?.toUpperCase() || ''
  const pieces = (u.mawbs || []).reduce((s, m) => s + (Number(m.pieces) || 0), 0)
  const fmt = (v) => { const n = Number(v) || 0; return n ? String(Math.round(n * 10) / 10) : '' }
  return {
    ULD_NUMBER: u.uldNumber || '', ULD_TYPE: u.uldType || '', POSITION: u.position || '',
    SEAL: u.sealNumber || '', STATUS: u.status || '', DESTINATION: u.destination || '',
    LOADED_BY: u.loadedBy || '', WEIGHED_BY: u.weighedBy || '', CONFIRMED_WITH: u.confirmedWith || '',
    GROSS_LBS: fmt(u.grossWeightLbs), ORIGIN: origin,
    FLIGHT_ROUTE: String(u.route || '').replace(' -> ', '-'),
    PIECES: pieces ? String(pieces) : '', MAWBS_COUNT: (u.mawbs || []).length ? String(u.mawbs.length) : '',
  }
})

const emptyBound = computed(() => boundEls.value.filter(e => !String(resolveText(e) || '').trim()).map(e => fieldLabel(e)))

function fieldLabel(e) {
  return e.name || e.field || '—'
}

const DATE_FORMATS = ['DD - MM - YYYY', 'DD/MM/YYYY', 'DD-MM-YYYY', 'YYYY-MM-DD', 'MM/DD/YYYY', 'DD/MM/YY', 'YYYYMMDD', 'DD MMM YYYY', 'DD-MM-YYYY HH:mm', 'YYYY-MM-DD HH:mm']

function formatNow(fmt) {
  const d = new Date()
  const dd = String(d.getDate()).padStart(2, '0')
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const yyyy = String(d.getFullYear())
  const yy = yyyy.slice(-2)
  const HH = String(d.getHours()).padStart(2, '0')
  const MI = String(d.getMinutes()).padStart(2, '0')
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
  const map = {
    'DD - MM - YYYY': `${dd} - ${mm} - ${yyyy}`,
    'DD/MM/YYYY': `${dd}/${mm}/${yyyy}`,
    'DD-MM-YYYY': `${dd}-${mm}-${yyyy}`,
    'YYYY-MM-DD': `${yyyy}-${mm}-${dd}`,
    'MM/DD/YYYY': `${mm}/${dd}/${yyyy}`,
    'DD/MM/YY': `${dd}/${mm}/${yy}`,
    'YYYYMMDD': `${yyyy}${mm}${dd}`,
    'DD MMM YYYY': `${dd} ${months[d.getMonth()]} ${yyyy}`,
    'DD-MM-YYYY HH:mm': `${dd}-${mm}-${yyyy} ${HH}:${MI}`,
    'YYYY-MM-DD HH:mm': `${yyyy}-${mm}-${dd} ${HH}:${MI}`,
  }
  return map[fmt] || map['DD - MM - YYYY']
}

function filterFloat(v) {
  const out = []
  let dot = false
  for (const c of String(v)) {
    if (/\d/.test(c)) out.push(c)
    else if (c === '.' && !dot) { out.push(c); dot = true }
    else if (c === '-' && out.length === 0) out.push(c)
  }
  return out.join('')
}

function evalFormula(expr, values) {
  let s = String(expr || '')
  const rep = (_, n) => {
    const v = values[n.trim()]
    if (v === undefined || v === null || String(v).trim() === '') throw new Error('falta ' + n)
    const num = Number(String(v).replace(',', '.'))
    if (!Number.isFinite(num)) throw new Error('no numérico ' + n)
    return String(num)
  }
  s = s.replace(/\{([^}]+)\}/g, rep).replace(/\[([^\]]+)\]/g, rep)
  if (!/^[\d\s+\-*/().]+$/.test(s)) throw new Error('Fórmula no permitida')
  const r = Function(`"use strict";return(${s});`)()
  if (typeof r !== 'number' || !Number.isFinite(r)) throw new Error('resultado')
  return Number.isInteger(r) ? String(r) : String(+r.toFixed(4))
}

function resolveText(e) {
  // Fecha automática (campo variable tipo fecha): hoy / ahora con formato
  if (e.field && e.ftype === 'date' && (e.dateAuto === 'today' || e.dateAuto === 'now')) {
    return formatNow(e.dateFmt)
  }
  // Campo fórmula matemática sobre los datos del ULD
  if (e.field && e.ftype === 'formula' && String(e.formula || '').trim()) {
    try { return evalFormula(e.formula, previewData.value) } catch { return '' }
  }
  let value = e.txt || ''
  if (e.field && previewData.value[e.field] != null) value = previewData.value[e.field]
  for (const [k, v] of Object.entries(previewData.value)) {
    value = String(value).replaceAll(`{${k}}`, v).replaceAll(`{{${k}}}`, v)
  }
  // Discriminación del valor recibido (base de datos / listado / formulario)
  if (e.field) {
    if (e.ftype === 'letters') value = String(value).replace(/[^\p{L} ]/gu, '')
    else if (e.ftype === 'digits') value = String(value).replace(/[^\d]/g, '')
    else if (e.ftype === 'float') value = filterFloat(value)
  }
  return value
}

function resolveBar(e) {
  if (e.barSource === 'field' && e.barField) return previewData.value[e.barField] || ''
  return String(e.txt || '')
}

function typeLabel(tp) {
  return { text: t('ulds.labelEditor.elText'), bar: t('ulds.labelEditor.elBar'), line: t('ulds.labelEditor.elLineH'), rect: t('ulds.labelEditor.elRect'), ellipse: t('ulds.labelEditor.elEllipse'), image: t('ulds.labelEditor.elImage') }[tp] || tp
}

function lineStyle(ls) {
  return ls === 'dashed' ? 'dashed' : ls === 'dotted' ? 'dotted' : 'solid'
}

function lineStyleFor(e) {
  const th = e.th || 0.5
  if (e.w >= e.h) {
    return e.ls && e.ls !== 'solid'
      ? { position: 'absolute', left: '0', right: '0', top: '0', borderTop: `${th}mm ${lineStyle(e.ls)} #000` }
      : { position: 'absolute', left: '0', right: '0', top: '0', height: th + 'mm', background: '#000' }
  }
  return e.ls && e.ls !== 'solid'
    ? { position: 'absolute', top: '0', bottom: '0', left: '0', borderLeft: `${th}mm ${lineStyle(e.ls)} #000` }
    : { position: 'absolute', top: '0', bottom: '0', left: '0', width: th + 'mm', background: '#000' }
}

function barStripes(e) {
  const data = resolveBar(e)
  const seed = data ? [...data].reduce((s, c) => s + c.charCodeAt(0), 0) : 7
  const parts = []
  let x = seed
  for (let i = 0; i < 40; i++) {
    x = (x * 31 + i * 7) % 5
    parts.push(`${x + 1}px`)
  }
  const stops = []
  let acc = 0
  for (let i = 0; i < parts.length; i++) {
    const wpx = parseInt(parts[i], 10)
    stops.push(`#000 ${acc}px ${acc + Math.ceil(wpx / 2)}px`)
    acc += wpx
    stops.push(`#fff ${acc - Math.ceil(wpx / 2)}px ${acc}px`)
  }
  return `repeating-linear-gradient(90deg, ${stops.join(', ')})`
}

// Medición con canvas 2D para los modos fit/grow (igual que el editor de referencia)
let measureCtx = null
function measureWidth(e, pt) {
  try {
    if (!measureCtx && typeof document !== 'undefined') {
      measureCtx = document.createElement('canvas').getContext('2d', { willReadFrequently: true })
    }
    if (!measureCtx) return 0
    measureCtx.font = `${e.b ? 'bold ' : ''}${(pt * 96 / 72).toFixed(1)}px ${FONTS[e.f] || FONTS.sans}`
    return measureCtx.measureText(resolveText(e) || ' ').width
  } catch { return 0 }
}

function wrapMode(e) {
  const m = e.wr
  if (m === true) return 'wrap' // compatibilidad: plantillas con wr booleano
  return m || 'wrap'
}

function textStyle(e) {
  const mode = wrapMode(e)
  let pt = e.pt || 10
  let whiteSpace = 'pre-wrap'
  if (mode === 'one') {
    whiteSpace = 'nowrap'
  } else if (mode === 'fit') {
    // Reducir: achicar la fuente hasta que el contenido quepa en la caja
    const m = measureWidth(e, pt)
    const availW = Math.max(0.5, e.w || 1) * 96 / 25.4
    const availH = Math.max(0.5, e.h || 1) * 96 / 25.4
    const lines = m > 0 ? Math.max(1, Math.ceil(m / availW)) : 1
    const needH = lines * pt * (e.lh || 1.1) * 96 / 72
    const s = Math.min(1, m > 0 ? availW / m : 1, needH > 0 ? availH / needH : 1)
    pt = Math.max(4, Math.round(pt * s * 10) / 10)
  }
  return {
    fontFamily: FONTS[e.f] || FONTS.sans,
    fontSize: pt + 'pt',
    fontWeight: e.b ? 700 : 400,
    fontStyle: e.i ? 'italic' : 'normal',
    textDecoration: [e.u ? 'underline' : '', e.s ? 'line-through' : ''].filter(Boolean).join(' ') || 'none',
    textAlign: { l: 'left', c: 'center', r: 'right', j: 'justify' }[e.al] || 'left',
    lineHeight: e.lh || 1.1,
    whiteSpace,
    overflowWrap: whiteSpace === 'nowrap' ? 'normal' : 'break-word',
    color: '#000',
    display: 'block',
    width: '100%',
  }
}

function elStyle(e) {
  let h = Math.max(0.5, e.h)
  if (e.t === 'text' && wrapMode(e) === 'grow') {
    // Crecer: la caja se estira al alto necesario para el contenido
    const pt = e.pt || 10
    const m = measureWidth(e, pt)
    const availW = Math.max(0.5, e.w || 1) * 96 / 25.4
    const lines = m > 0 ? Math.max(1, Math.ceil(m / availW)) : 1
    h = Math.max(h, Math.round(lines * pt * (e.lh || 1.1) * 25.4 / 72 * 10) / 10)
  }
  return { left: e.x + 'mm', top: e.y + 'mm', width: Math.max(0.5, e.w) + 'mm', height: h + 'mm' }
}

// --- Carga de plantillas ---------------------------------------------------

function parseElements(configJson) {
  if (!configJson) return []
  try {
    const parsed = JSON.parse(configJson)
    return Array.isArray(parsed) ? parsed : parsed.elements || []
  } catch { return [] }
}

function loadTemplate(tpl) {
  if (!tpl) return
  els.value = parseElements(tpl.configJson).map((e, i) => ({ ...e, _id: i + 1 }))
  nextId.value = els.value.length + 1
  labelW.value = Math.round((Number(tpl.widthInches || 4) * 25.4) * 10) / 10
  labelH.value = Math.round((Number(tpl.heightInches || 6) * 25.4) * 10) / 10
  dpi.value = tpl.dpi || 203
  selIds.value = els.value[0] ? [els.value[0]._id] : []
  tplName.value = tpl.name || ''
  syncPreset()
  hist.value = []
  fut.value = []
}

async function loadTemplates() {
  loadingTemplates.value = true
  templatesError.value = ''
  try {
    const res = await labelTemplatesApi.getAll('PALLET')
    templates.value = Array.isArray(res.data) ? res.data : []
    const def = templates.value.find(tp => tp.isDefault) || templates.value[0]
    selectedTemplateId.value = def?.id || null
    if (def) loadTemplate(def)
  } catch (e) {
    templatesError.value = extractError(e)
  } finally {
    loadingTemplates.value = false
  }
}

function onTemplateChange() {
  const tpl = currentTemplate.value
  if (tpl) loadTemplate(tpl)
}

function syncPreset() {
  const p = SIZE_PRESETS.find(s => s.w === labelW.value && s.h === labelH.value)
  sizePreset.value = p ? p.name : 'custom'
}

function onSizeChange() {
  labelW.value = Math.max(10, Number(labelW.value) || labelW.value)
  labelH.value = Math.max(10, Number(labelH.value) || labelH.value)
  sizePreset.value = 'custom'
  pushHist()
}

watch(sizePreset, (name) => {
  const p = SIZE_PRESETS.find(s => s.name === name)
  if (p) { labelW.value = p.w; labelH.value = p.h; pushHist() }
})

watch([snap, snapStep, guideTolerance], () => {
  if (!hasWindow) return
  try {
    window.localStorage.setItem(EDITOR_PREFS_KEY, JSON.stringify({
      snap: snap.value, snapStep: snapStep.value, guideTolerance: guideTolerance.value,
    }))
  } catch { /* almacenamiento no disponible */ }
})

// --- Historial (deshacer/rehacer) -------------------------------------------

function snapshot() {
  return JSON.stringify({ els: els.value, w: labelW.value, h: labelH.value, dpi: dpi.value })
}

function pushHist(snap) {
  if (!canEdit.value) return
  // `snap` permite registrar el estado ANTERIOR a un trazo que ya mutó el
  // modelo (el borrador quita letras sobre la marcha y necesita deshacer todo
  // el trazo de una vez, no una entrada por carácter).
  hist.value.push(snap || snapshot())
  if (hist.value.length > 80) hist.value.shift()
  fut.value = []
}

function applySnapshot(s) {
  const o = JSON.parse(s)
  els.value = o.els || []
  labelW.value = o.w
  labelH.value = o.h
  dpi.value = o.dpi
  nextId.value = els.value.reduce((m, e) => Math.max(m, e._id || 0), 0) + 1
  selIds.value = els.value[0] ? [els.value[0]._id] : []
  syncPreset()
}

function undo() {
  if (!hist.value.length) return
  fut.value.push(snapshot())
  applySnapshot(hist.value.pop())
}

function redo() {
  if (!fut.value.length) return
  hist.value.push(snapshot())
  applySnapshot(fut.value.pop())
}

// --- Ventana (tamaño) y zoom ------------------------------------------------

function zoomBy(delta) {
  zoom.value = Math.max(0.2, Math.min(4, Math.round((Number(zoom.value) + delta) * 100) / 100))
}

function fitToView() {
  const el = scrollEl.value
  if (!el) return
  const availW = Math.max(40, el.clientWidth - 26 - 20)
  const availH = Math.max(40, el.clientHeight - 26 - 20)
  const fit = Math.min(availW / (labelW.value * MM), availH / (labelH.value * MM))
  zoom.value = Math.max(0.2, Math.min(4, Math.round(fit * 100) / 100))
}

function persistEditorSize() {
  if (!hasWindow) return
  try { window.localStorage.setItem(EDITOR_SIZE_KEY, JSON.stringify(editorSize.value)) } catch { /* almacenamiento no disponible */ }
}

function resetEditorSize() {
  editorSize.value = defaultEditorSize()
  persistEditorSize()
}

function startEditorResize(ev) {
  if (!ev) return
  ev.preventDefault()
  const current = editorMaximized.value
    ? { w: Math.max(MIN_EDITOR_W, vpW.value - 20), h: Math.max(MIN_EDITOR_H, vpH.value - 20) }
    : { ...editorSize.value }
  editorMaximized.value = false
  editorSize.value = clampEditorSize(current)
  const sx = ev.clientX
  const sy = ev.clientY
  const start = { w: editorSize.value.w, h: editorSize.value.h }
  const mv = (m) => {
    editorSize.value = clampEditorSize({ w: start.w + (m.clientX - sx), h: start.h + (m.clientY - sy) })
  }
  const up = () => {
    window.removeEventListener('pointermove', mv)
    window.removeEventListener('pointerup', up)
    persistEditorSize()
  }
  window.addEventListener('pointermove', mv)
  window.addEventListener('pointerup', up)
}

function toggleMaximize() {
  editorMaximized.value = !editorMaximized.value
}

function onViewportResize() {
  vpW.value = window.innerWidth
  vpH.value = window.innerHeight
  if (!editorMaximized.value) editorSize.value = clampEditorSize(editorSize.value)
}

function onLabelMove(ev) {
  const el = labelEl.value
  if (!el) { cursorIn.value = null; return }
  const rect = el.getBoundingClientRect()
  const xIn = (ev.clientX - rect.left) / zoom.value / INCH_PX
  const yIn = (ev.clientY - rect.top) / zoom.value / INCH_PX
  if (xIn < 0 || yIn < 0 || xIn * INCH_MM > labelW.value || yIn * INCH_MM > labelH.value) {
    cursorIn.value = null
    return
  }
  cursorIn.value = { x: xIn.toFixed(2), y: yIn.toFixed(2) }
}

function isTypingTarget(el) {
  const tag = el?.tagName
  return tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || !!el?.isContentEditable
}

// Una sola entrada de deshacer por movimiento continuo con las flechas.
let nudgeBurst = false

function onEditorKeyup(ev) {
  if ((ev.key || '').startsWith('Arrow')) nudgeBurst = false
}

function onEditorKeydown(ev) {
  if (!props.show || document.querySelector('.zlb-print')) return
  if (isTypingTarget(ev.target)) return
  const meta = ev.ctrlKey || ev.metaKey
  const key = ev.key || ''
  if (meta && key.toLowerCase() === 'z') {
    ev.preventDefault()
    if (ev.shiftKey) redo()
    else undo()
    return
  }
  if (meta && key.toLowerCase() === 'y') { ev.preventDefault(); redo(); return }
  if (meta && key.toLowerCase() === 'd') { ev.preventDefault(); duplicateSel(); return }
  if (meta && (key === '+' || key === '=')) { ev.preventDefault(); zoomBy(0.1); return }
  if (meta && key === '-') { ev.preventDefault(); zoomBy(-0.1); return }
  if (key === 'Delete' || key === 'Backspace') {
    if (!selIds.value.length || !canEdit.value) return
    ev.preventDefault()
    deleteSel()
    return
  }
  if (key === 'Escape') {
    if (eraser.value) eraser.value = false
    else if (selIds.value.length) selIds.value = []
    else emit('close')
    return
  }
  if (!key.startsWith('Arrow') || !selIds.value.length || !canEdit.value) return
  ev.preventDefault()
  const g = selGroup()
  if (!g.length) return
  // Ctrl/Cmd + flechas mueve una celda de la cuadrícula (1/8"); sin modificador
  // se avanza al paso del imán. Shift multiplica por 10 en ambos casos.
  const step = (meta
    ? GRID_NUDGE_MM
    : (snap.value ? snapStep.value * INCH_MM : 1)) * (ev.shiftKey ? 10 : 1)
  // Una entrada de historial por ráfaga: mantener la flecha pulsada repite el
  // evento y antes llenaba el deshacer con un paso por repetición.
  if (!nudgeBurst) {
    pushHist()
    nudgeBurst = true
  }
  const dx = key === 'ArrowLeft' ? -step : key === 'ArrowRight' ? step : 0
  const dy = key === 'ArrowUp' ? -step : key === 'ArrowDown' ? step : 0
  g.forEach(e => {
    e.x = Math.max(0, Math.round((e.x + dx) * 10) / 10)
    e.y = Math.max(0, Math.round((e.y + dy) * 10) / 10)
  })
}

// --- Manipulación de elementos ----------------------------------------------

function add(type) {
  if (!canEdit.value) return
  pushHist()
  const base = { _id: nextId.value++ }
  const map = {
    text: { ...base, t: 'text', x: 8, y: 8, w: 40, h: 8, txt: 'Texto', pt: 14, f: 'sans', b: false, i: false, u: false, s: false, al: 'l', va: 't', lh: 1.1, wr: 'wrap', ftype: 'text', dateAuto: 'none', dateFmt: 'DD - MM - YYYY', formula: '', field: '', name: '' },
    bar: { ...base, t: 'bar', x: 8, y: 8, w: 70, h: 16, txt: '123456', hr: true, barFormat: 'CODE128', barSource: 'fixed', barField: '', field: '', name: 'Código de barras' },
    qr: { ...base, t: 'bar', x: 8, y: 8, w: 25, h: 25, txt: '123456', hr: false, barFormat: 'QR', barSource: 'fixed', barField: '', field: '', name: 'QR' },
    line: { ...base, t: 'line', x: 8, y: 8, w: 60, h: 1, th: 0.5, ls: 'solid' },
    vline: { ...base, t: 'line', x: 8, y: 8, w: 1, h: 40, th: 0.5, ls: 'solid' },
    rect: { ...base, t: 'rect', x: 8, y: 8, w: 50, h: 20, th: 0.7, radius: 0, fill: false, ls: 'solid' },
    ellipse: { ...base, t: 'ellipse', x: 15, y: 15, w: 30, h: 30, th: 0.7, fill: false, ls: 'solid' },
    image: { ...base, t: 'image', x: 10, y: 10, w: 40, h: 30, src: '', name: '' },
  }
  const el = map[type]
  if (!el) return
  els.value.push(el)
  selIds.value = [el._id]
}

function pickImage() {
  const inp = document.querySelector('.zlb-editor input[type="file"]')
  if (inp) inp.click()
}

function onImageFile(ev) {
  const file = ev.target.files?.[0]
  ev.target.value = ''
  if (!file || !canEdit.value) return
  if (file.size > 2.5 * 1024 * 1024) { toast.error(t('ulds.labelEditor.imageTooBig')); return }
  const reader = new FileReader()
  reader.onload = () => {
    pushHist()
    const target = selEl.value?.t === 'image' ? selEl.value : null
    if (target) {
      target.src = reader.result
      target.name = file.name
    } else {
      const el = { _id: nextId.value++, t: 'image', x: 10, y: 10, w: 40, h: 30, src: reader.result, name: file.name }
      els.value.push(el)
      selIds.value = [el._id]
    }
    toast.success(t('ulds.labelEditor.saved'))
  }
  reader.readAsDataURL(file)
}

function toggleField(ev) {
  const e = selEl.value
  if (!e) return
  pushHist()
  e.field = ev.target.checked ? (e.field || 'ULD_NUMBER') : ''
}

function selGroup() {
  const g = els.value.filter(e => selIds.value.includes(e._id))
  if (g.length) return g
  return selEl.value ? [selEl.value] : []
}

function pickEl(id, ev) {
  if (ev?.shiftKey) {
    const i = selIds.value.indexOf(id)
    if (i >= 0) selIds.value.splice(i, 1)
    else selIds.value.push(id)
  } else {
    selIds.value = [id]
  }
}

// Alineación y distribución (grupo completo; con uno solo alinea contra la etiqueta)
function act(a) {
  const g = selGroup()
  if (!g.length || !canEdit.value) return
  pushHist()
  const r2 = (v) => Math.round(v * 10) / 10
  if (a === 'al') { const x = g.length > 1 ? Math.min(...g.map(e => e.x)) : 3; g.forEach(e => { e.x = x }) }
  else if (a === 'ar') { if (g.length > 1) { const r = Math.max(...g.map(e => e.x + e.w)); g.forEach(e => { e.x = r2(r - e.w) }) } else g[0].x = r2(labelW.value - g[0].w - 3) }
  else if (a === 'ac') { if (g.length > 1) { const mid = (Math.min(...g.map(e => e.x)) + Math.max(...g.map(e => e.x + e.w))) / 2; g.forEach(e => { e.x = r2(mid - e.w / 2) }) } else g[0].x = r2((labelW.value - g[0].w) / 2) }
  else if (a === 'at') { const y = g.length > 1 ? Math.min(...g.map(e => e.y)) : 3; g.forEach(e => { e.y = y }) }
  else if (a === 'ab') { if (g.length > 1) { const b = Math.max(...g.map(e => e.y + e.h)); g.forEach(e => { e.y = r2(b - e.h) }) } else g[0].y = r2(labelH.value - g[0].h - 3) }
  else if (a === 'am') { if (g.length > 1) { const mid = (Math.min(...g.map(e => e.y)) + Math.max(...g.map(e => e.y + e.h))) / 2; g.forEach(e => { e.y = r2(mid - e.h / 2) }) } else g[0].y = r2((labelH.value - g[0].h) / 2) }
  else if (a === 'sameW' && g.length > 1) { const w = g[0].w; g.forEach(e => { e.w = w }) }
  else if (a === 'sameH' && g.length > 1) { const h = g[0].h; g.forEach(e => { e.h = h }) }
  else if (a === 'distH' && g.length > 2) { const s = [...g].sort((a2, b2) => a2.x - b2.x); const left = s[0].x; const right = s[s.length - 1].x + s[s.length - 1].w; const total = s.reduce((sum, e) => sum + e.w, 0); const gap = (right - left - total) / (s.length - 1); let x = left; s.forEach(e => { e.x = r2(x); x += e.w + gap }) }
  else if (a === 'distV' && g.length > 2) { const s = [...g].sort((a2, b2) => a2.y - b2.y); const top = s[0].y; const bot = s[s.length - 1].y + s[s.length - 1].h; const total = s.reduce((sum, e) => sum + e.h, 0); const gap = (bot - top - total) / (s.length - 1); let y = top; s.forEach(e => { e.y = r2(y); y += e.h + gap }) }
}

function deleteSel() {
  const g = selGroup()
  if (!g.length) return
  pushHist()
  const ids = new Set(g.map(e => e._id))
  els.value = els.value.filter(e => !ids.has(e._id))
  selIds.value = selIds.value.filter(s => !ids.has(s))
}

function duplicateSel() {
  const g = selGroup()
  if (!g.length) return
  pushHist()
  const copies = g.map(e => ({ ...e, _id: nextId.value++, x: r2x(e.x) + 3, y: r2x(e.y) + 3 }))
  els.value.push(...copies)
  selIds.value = copies.map(e => e._id)
  function r2x(v) { return Math.round((Number(v) || 0) * 10) / 10 }
}

// --- Arrastrar / redimensionar ----------------------------------------------

function onCanvasDown(ev) {
  if (eraser.value) { startErase(ev); return }
  if (ev.target === ev.currentTarget) selIds.value = []
}

function onElDown(ev, e) {
  if (eraser.value) { startErase(ev); return }
  if (!canEdit.value) { selIds.value = [e._id]; return }
  pushHist()
  if (ev.shiftKey) {
    const i = selIds.value.indexOf(e._id)
    if (i >= 0) selIds.value.splice(i, 1)
    else selIds.value.push(e._id)
  } else {
    selIds.value = [e._id]
  }
  drag(ev, e, false)
}

// --- Borrador (estilo Paint) -------------------------------------------------
// Dos gestos, los mismos que en un editor de imágenes:
//   · CLIC sobre un elemento   → lo elimina completo (como pasar la goma por
//     encima del objeto cuando no hay nada más que borrar de él).
//   · ARRASTRE sobre un texto  → borra las letras que van quedando bajo el
//     pincel, dejando el resto del texto vivo y editable en Propiedades.
// Los elementos vectoriales (código de barras, QR, línea, caja, imagen) no
// tienen "partes" borrables en un tag imprimible: se borran enteros con clic.
// Los campos de datos ({ULD_NUMBER}, fecha, fórmula) no se parten: su texto lo
// produce el backend, así que también se borran enteros con clic.

function toggleEraser() {
  eraser.value = !eraser.value
  if (eraser.value) selIds.value = []
}

/** Elemento del lienzo bajo un punto de pantalla. */
function elUnderPoint(x, y) {
  const host = document.elementFromPoint(x, y)?.closest?.('.el')
  if (!host) return null
  const id = Number(host.getAttribute('data-id'))
  if (!Number.isFinite(id)) return null
  return els.value.find(v => v._id === id) || null
}

/** Posición del cursor de texto bajo el puntero, en el nodo de texto pintado. */
function caretAtPoint(x, y) {
  let range = null
  if (typeof document.caretRangeFromPoint === 'function') {
    range = document.caretRangeFromPoint(x, y)
  } else if (typeof document.caretPositionFromPoint === 'function') {
    const pos = document.caretPositionFromPoint(x, y)
    if (!pos) return null
    range = document.createRange()
    try { range.setStart(pos.offsetNode, pos.offset) } catch { return null }
  }
  if (!range) return null
  const node = range.startContainer
  // Solo sirve si el puntero está DENTRO del texto (nodo de texto del .el).
  if (!node || node.nodeType !== 3) return null
  if (!node.parentElement?.closest('.el')) return null
  return { offset: range.startOffset, text: node.textContent || '' }
}

/** Borra el carácter bajo el puntero. Devuelve true si cambió algo. */
function eraseCharAt(x, y) {
  const e = elUnderPoint(x, y)
  if (!e || e.t !== 'text' || e.field) return false
  const txt = e.txt || ''
  if (!txt) return false
  // Los placeholders ({ULD_NUMBER}) y las fechas cambian el texto pintado: el
  // índice del cursor ya no corresponde a e.txt, así que no se parte el texto.
  if (resolveText(e) !== txt) return false
  const caret = caretAtPoint(x, y)
  if (!caret || caret.text !== txt) return false
  const idx = Math.min(caret.offset, txt.length - 1)
  if (idx < 0) return false
  e.txt = txt.slice(0, idx) + txt.slice(idx + 1)
  return true
}

function startErase(ev) {
  if (!canEdit.value) return
  const startX = ev.clientX
  const startY = ev.clientY
  const before = snapshot()
  let moved = false
  let touched = false
  let lastX = startX
  let lastY = startY
  // Un solo paso de historial por trazo: deshacer revierte el gesto completo.
  const history = () => {
    if (touched) return
    touched = true
    pushHist(before)
  }
  const move = (m) => {
    if (!moved && Math.abs(m.clientX - startX) + Math.abs(m.clientY - startY) > 4) moved = true
    if (!moved) return
    // Con el puntero quieto el navegador repite pointermove en las mismas
    // coordenadas; sin este filtro se borrarían letras en cadena.
    if (m.clientX === lastX && m.clientY === lastY) return
    lastX = m.clientX
    lastY = m.clientY
    if (eraseCharAt(m.clientX, m.clientY)) history()
  }
  const up = () => {
    window.removeEventListener('pointermove', move)
    window.removeEventListener('pointerup', up)
    if (moved) return
    const e = elUnderPoint(startX, startY)
    if (!e) return
    history()
    els.value = els.value.filter(v => v._id !== e._id)
    selIds.value = selIds.value.filter(s => s !== e._id)
  }
  window.addEventListener('pointermove', move)
  window.addEventListener('pointerup', up)
  ev.preventDefault()
}

function onHandleDown(ev, e) {
  if (!canEdit.value) return
  drag(ev, e, true)
}

// --- Guías de alineación (arrastre) -----------------------------------------

// Tolerancia en píxeles de pantalla: se convierte a mm con el zoom actual para
// que el "pegado" se sienta igual a cualquier escala.
// Bordes y centros del lienzo y del resto de elementos, por eje.
function guideCandidates(axis, self) {
  const size = axis === 'x' ? labelW.value : labelH.value
  const vals = [0, size / 2, size]
  for (const o of els.value) {
    if (o._id === self._id) continue
    const pos = axis === 'x' ? o.x : o.y
    const len = Math.max(0.5, axis === 'x' ? o.w : o.h)
    vals.push(pos, pos + len / 2, pos + len)
  }
  return vals.filter(v => Number.isFinite(v))
}

// Devuelve el ajuste más cercano comparando los tres anclajes del elemento
// (izquierda/centro/derecha o arriba/centro/abajo) con cada candidato.
function alignToGuides(pos, len, axis, self, tol) {
  const anchors = [pos, pos + len / 2, pos + len]
  let best = null
  for (const c of guideCandidates(axis, self)) {
    for (const a of anchors) {
      const d = Math.abs(c - a)
      if (d <= tol && (!best || d < best.d)) best = { d, value: c - (a - pos), line: c }
    }
  }
  return best
}

// Ajuste de un único borde (redimensión): el lado opuesto queda fijo.
function alignEdge(edge, axis, self, tol) {
  if (!tol) return null
  let best = null
  for (const c of guideCandidates(axis, self)) {
    const d = Math.abs(c - edge)
    if (d <= tol && (!best || d < best.d)) best = { d, line: c }
  }
  return best
}

function drag(ev, e, resize) {
  const k = MM * zoom.value
  const sx = ev.clientX
  const sy = ev.clientY
  const o = { x: e.x, y: e.y, w: e.w, h: e.h }
  const step = snapStep.value * INCH_MM
  const snapVal = (v) => (snap.value ? Math.round((Math.round(v / step) * step) * 10) / 10 : Math.round(v * 10) / 10)
  const mv = (m) => {
    const dx = (m.clientX - sx) / k
    const dy = (m.clientY - sy) / k
    // 0 = guías desactivadas para este usuario (ni siquiera la coincidencia exacta).
    const useGuides = guideTolerance.value > 0
    const tol = useGuides ? guideTolerance.value / k : 0
    let gx = null
    let gy = null
    if (resize) {
      let nw = Math.max(0.5, snapVal(o.w + dx))
      let nh = Math.max(0.5, snapVal(o.h + dy))
      // El tirador mueve el borde derecho/inferior: se alinea ese lado.
      gx = useGuides ? alignEdge(o.x + nw, 'x', e, tol) : null
      gy = useGuides ? alignEdge(o.y + nh, 'y', e, tol) : null
      if (gx) nw = Math.max(0.5, Math.round((gx.line - o.x) * 10) / 10)
      if (gy) nh = Math.max(0.5, Math.round((gy.line - o.y) * 10) / 10)
      e.w = nw
      e.h = nh
      if (e.t === 'line') e.th = Math.max(0.2, Math.min(e.w, e.h) || 0.5)
    } else {
      let nx = snapVal(o.x + dx)
      let ny = snapVal(o.y + dy)
      // La guía gana al imán: alinear con otro elemento es más útil que caer en
      // la cuadrícula cuando ambas cosas están a pocos píxeles.
      gx = useGuides ? alignToGuides(nx, e.w, 'x', e, tol) : null
      gy = useGuides ? alignToGuides(ny, e.h, 'y', e, tol) : null
      if (gx) nx = gx.value
      if (gy) ny = gy.value
      e.x = Math.max(0, Math.round(nx * 10) / 10)
      e.y = Math.max(0, Math.round(ny * 10) / 10)
    }
    guides.value = {
      x: gx ? [Math.round(gx.line * 10) / 10] : [],
      y: gy ? [Math.round(gy.line * 10) / 10] : [],
    }
    dragInfo.value = { x: e.x, y: e.y, w: e.w, h: e.h, gx: !!gx, gy: !!gy }
  }
  const up = () => {
    window.removeEventListener('pointermove', mv)
    window.removeEventListener('pointerup', up)
    guides.value = { x: [], y: [] }
    dragInfo.value = null
  }
  window.addEventListener('pointermove', mv)
  window.addEventListener('pointerup', up)
  ev.preventDefault()
}

// --- Plantillas (admin) ------------------------------------------------------

function cleanElements() {
  return els.value.map(({ _id, ...rest }) => rest)
}

function templatePayload() {
  const tpl = currentTemplate.value
  return {
    name: tplName.value || tpl?.name || 'Plantilla',
    type: 'PALLET',
    widthInches: Math.round((labelW.value / 25.4) * 10000) / 10000,
    heightInches: Math.round((labelH.value / 25.4) * 10000) / 10000,
    orientation: tpl?.orientation || 'HORIZONTAL',
    dpi: dpi.value ?? 203,
    configJson: JSON.stringify({ elements: cleanElements() }),
    isDefault: tpl?.isDefault || false,
  }
}

async function onSaveTemplate() {
  if (!currentTemplate.value) return
  if (!String(tplName.value || '').trim()) { toast.error(t('ulds.labelEditor.nameRequired')); return }
  savingTpl.value = true
  try {
    const res = await labelTemplatesApi.update(currentTemplate.value.id, templatePayload())
    const idx = templates.value.findIndex(tp => tp.id === res.data.id)
    if (idx >= 0) templates.value[idx] = { ...templates.value[idx], name: tplName.value, widthInches: res.data.widthInches, heightInches: res.data.heightInches, dpi: res.data.dpi, configJson: res.data.configJson }
    toast.success(t('ulds.labelEditor.saved'))
  } catch (e) {
    toast.error(extractError(e))
  } finally {
    savingTpl.value = false
  }
}

async function onNewTemplate() {
  const payload = templatePayload()
  payload.name = (tplName.value || 'Plantilla') + ' (copia)'
  payload.isDefault = false
  try {
    const res = await labelTemplatesApi.create(payload)
    templates.value.unshift(res.data)
    selectedTemplateId.value = res.data.id
    loadTemplate(res.data)
    toast.success(t('ulds.labelEditor.saved'))
  } catch (e) {
    toast.error(extractError(e))
  }
}

async function onDeleteTemplate() {
  const tpl = currentTemplate.value
  if (!tpl) return
  if (!(await confirm({ message: t('ulds.labelEditor.deleteConfirm', { name: tpl.name }), danger: true }))) return
  try {
    await labelTemplatesApi.remove(tpl.id)
    templates.value = templates.value.filter(tp => tp.id !== tpl.id)
    const def = templates.value.find(tp => tp.isDefault) || templates.value[0]
    selectedTemplateId.value = def?.id || null
    if (def) loadTemplate(def)
    else { els.value = []; selIds.value = [] }
    toast.success(t('ulds.labelEditor.saved'))
  } catch (e) {
    toast.error(extractError(e))
  }
}

async function onToggleDefault() {
  const tpl = currentTemplate.value
  if (!tpl) return
  try {
    const res = await labelTemplatesApi.update(tpl.id, { ...templatePayload(), isDefault: !tpl.isDefault })
    const idx = templates.value.findIndex(tp => tp.id === tpl.id)
    if (idx >= 0) templates.value[idx] = { ...templates.value[idx], isDefault: res.data.isDefault }
    templates.value.forEach((tp, i) => { if (tp.id !== tpl.id && res.data.isDefault) templates.value[i] = { ...tp, isDefault: false } })
    toast.success(t('ulds.labelEditor.saved'))
  } catch (e) {
    toast.error(extractError(e))
  }
}

// --- Impresión (popup separado) ----------------------------------------------

function onPrint() {
  emit('open-print', { templateId: selectedTemplateId.value })
}

watch(() => [props.show, props.uld?.uid], ([open]) => {
  if (!open || !props.uld) return
  cursorIn.value = null
  nextTick(() => {
    const inp = document.querySelector('.zlb-editor input[type="file"]')
    if (inp && !inp._bound) {
      inp._bound = true
      inp.addEventListener('change', onImageFile)
    }
  })
  loadTemplates().then(() => nextTick(fitToView))
})

onMounted(() => {
  window.addEventListener('keydown', onEditorKeydown)
  window.addEventListener('keyup', onEditorKeyup)
  window.addEventListener('resize', onViewportResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onEditorKeydown)
  window.removeEventListener('keyup', onEditorKeyup)
  window.removeEventListener('resize', onViewportResize)
})
</script>

<style scoped>
.zlb-editor-mask { position: fixed; inset: 0; background: rgba(10,16,22,.55); backdrop-filter: blur(4px); z-index: 110; display: flex; align-items: center; justify-content: center; padding: 10px; }
.zlb-editor { position:relative; width:100%; max-width:none; max-height:none; height:94vh; display:flex; flex-direction:column; overflow:hidden; border-radius:14px; border:1px solid var(--ln); box-shadow:var(--shadow-lg);
  --bg:#eef2f6; --bg2:#e4eaf1; --pn:#ffffff; --pn2:#f7f9fc; --ink:#0f1b24; --mut:#5c6b7a; --ln:#d5dee8; --ln2:#e8eef4;
  --ac:#0d7c86; --ac2:#0a636b; --ac-soft:rgba(13,124,134,.12); --onac:#ffffff;
  --ok:#0b7a42; --ok-soft:rgba(11,122,66,.12); --err:#c62828; --err-soft:rgba(198,40,40,.1);
  --warn:#b26a00; --shadow:0 1px 2px rgba(15,27,36,.06),0 4px 16px rgba(15,27,36,.06); --shadow-lg:0 8px 28px rgba(15,27,36,.12);
  --radius:10px; --radius-sm:7px; font:14px/1.45 system-ui,-apple-system,"Segoe UI",Roboto,"Helvetica Neue",Arial,sans-serif;
  background: var(--bg); color: var(--ink);
}
html[data-theme='tokyo'] .zlb-editor {
  --bg:#0d1318; --bg2:#111920; --pn:#171f27; --pn2:#1c2630; --ink:#e8eef4; --mut:#93a4b3; --ln:#2a3744; --ln2:#22303c;
  --ac:#3ec4d0; --ac2:#2aa8b4; --ac-soft:rgba(62,196,208,.14); --onac:#062228;
  --ok:#3dd68c; --ok-soft:rgba(61,214,140,.14); --err:#ff6b6b; --err-soft:rgba(255,107,107,.12);
  --warn:#ffb74d; --shadow:0 1px 2px rgba(0,0,0,.25),0 4px 16px rgba(0,0,0,.2); --shadow-lg:0 10px 32px rgba(0,0,0,.35);
}
.zlb-appbar { display:flex; flex-wrap:wrap; gap:10px; align-items:center; padding:10px 16px; border-bottom:1px solid var(--ln); background:linear-gradient(180deg,var(--pn) 0%,var(--pn2) 100%); box-shadow:var(--shadow); }
.zlb-appbar .brand { display:flex; align-items:center; gap:10px; min-width:0; }
.zlb-appbar .logo { width:34px; height:34px; border-radius:9px; flex-shrink:0; background:linear-gradient(135deg,var(--ac),var(--ac2)); color:var(--onac); display:grid; place-items:center; font-weight:800; font-size:13px; }
.zlb-appbar h1 { font-size:15px; margin:0; font-weight:700; white-space:nowrap; color:var(--ink); }
.zlb-appbar h1 span { display:block; font-size:11px; font-weight:500; color:var(--mut); }
.zlb-appbar .sp { flex:1; }
.zlb-appbar .actions { display:flex; flex-wrap:wrap; gap:6px; align-items:center; }
.zlb-btn { font:inherit; font-size:12px; color:var(--ink); background:var(--pn); border:1px solid var(--ln); border-radius:var(--radius-sm); padding:7px 12px; cursor:pointer; line-height:1.2; }
.zlb-btn:hover { border-color:var(--ac); background:var(--ac-soft); }
.zlb-btn:disabled { opacity:.5; cursor:not-allowed; }
.zlb-btn-pri { background:linear-gradient(180deg,var(--ac),var(--ac2)); color:var(--onac); border-color:transparent; font-weight:600; }
.zlb-btn-pri:hover { filter:brightness(1.06); background:linear-gradient(180deg,var(--ac),var(--ac2)); }
.zlb-btn-ghost { background:transparent; }
.zlb-icon-btn { padding:7px 10px; font-size:14px; line-height:1; }
.zlb-resize { position:absolute; right:0; bottom:0; width:18px; height:18px; z-index:3; cursor:nwse-resize; touch-action:none; opacity:.65;
  background:
    linear-gradient(135deg, transparent 0 8px, var(--mut) 8px 9px, transparent 9px),
    linear-gradient(135deg, transparent 0 12px, var(--mut) 12px 13px, transparent 13px),
    linear-gradient(135deg, transparent 0 16px, var(--mut) 16px 17px, transparent 17px); }
.zlb-resize:hover { opacity:1; }
.zlb-hidden { display:none !important; }
.zlb-main { flex:1; min-height:0; display:grid; grid-template-columns:minmax(240px,264px) minmax(0,1fr) minmax(260px,296px); gap:12px; padding:12px; align-items:start; overflow:hidden; }
@media (max-width: 1200px) { .zlb-main { grid-template-columns:1fr; overflow:auto; } }
.col { display:flex; flex-direction:column; gap:10px; min-width:0; overflow:auto; max-height:100%; }
/* flex:0 0 auto — sin esto el panel se comprime dentro de .col y su
   overflow:hidden recorta el último control (el .body no encoge porque tiene
   max-height propio); el scroll queda en la columna, no en el panel. */
.pn { display:flex; flex:0 0 auto; flex-direction:column; min-height:0; background:var(--pn); border:1px solid var(--ln); border-radius:var(--radius); overflow:hidden; box-shadow:var(--shadow); }
.pn > summary { flex:0 0 auto; font-size:11px; margin:0; padding:11px 12px; text-transform:uppercase; letter-spacing:.06em; color:var(--mut); cursor:pointer; font-weight:700; list-style:none; user-select:none; background:var(--pn2); display:flex; align-items:center; gap:6px; }
.pn > summary::-webkit-details-marker { display:none; }
.pn > summary::before { content:""; width:6px; height:6px; border-right:2px solid var(--mut); border-bottom:2px solid var(--mut); transform:rotate(-45deg); transition:transform .15s; margin-right:4px; }
.pn[open] > summary::before { transform:rotate(45deg); }
.pn .body { flex:1 1 auto; min-height:0; padding:12px; max-height:clamp(160px, 42vh, 420px); overflow-y:auto; overscroll-behavior:contain; scrollbar-width:thin; scrollbar-color:var(--ln) transparent; }
.pn .body::-webkit-scrollbar { width:8px; height:8px; }
.pn .body::-webkit-scrollbar-track { background:transparent; }
.pn .body::-webkit-scrollbar-thumb { background:var(--ln); border-radius:4px; }
.pn .body::-webkit-scrollbar-thumb:hover { background:var(--mut); }
.zlb-editor label { display:block; font-size:12px; color:var(--mut); margin-bottom:8px; font-weight:500; }
.zlb-editor label.ck { display:flex; gap:8px; align-items:center; color:var(--ink); cursor:pointer; font-weight:500; }
.zlb-editor input, .zlb-editor select, .zlb-editor textarea { width:100%; font:inherit; font-size:13px; color:var(--ink); background:var(--bg); border:1px solid var(--ln); border-radius:var(--radius-sm); padding:7px 9px; margin-top:4px; }
.zlb-editor input:hover, .zlb-editor select:hover, .zlb-editor textarea:hover { border-color:var(--mut); }
.zlb-editor input[type=checkbox] { width:auto; margin:0; accent-color:var(--ac); }
.zlb-editor input[type=range] { padding:0; accent-color:var(--ac); background:transparent; border:0; }
.zlb-editor textarea { resize:vertical; min-height:40px; }
.g2 { display:grid; grid-template-columns:1fr 1fr; gap:8px; }
.g2 button, .tb button { width:100%; font:inherit; font-size:12px; color:var(--ink); background:var(--pn); border:1px solid var(--ln); border-radius:var(--radius-sm); padding:6px 9px; cursor:pointer; }
.g2 button:hover, .tb button:hover { border-color:var(--ac); background:var(--ac-soft); }
.mut { color:var(--mut); font-size:12px; }
.help { font-size:11px; color:var(--mut); line-height:1.4; margin-top:8px; }
.sep { border:none; border-top:1px solid var(--ln); margin:12px 0; }
.tb { display:flex; flex-wrap:wrap; gap:5px; margin-top:8px; }
.tb button { width:auto; }
.zlb-err { color:var(--err) !important; }
.zlb-alert-warn { font-size:11px; font-weight:600; color:var(--warn); background:var(--err-soft); border:1px solid var(--warn); border-radius:var(--radius-sm); padding:8px 10px; margin:8px 0 0; }
.workspace { min-width:0; display:flex; flex-direction:column; gap:8px; min-height:0; height:100%; }
.zoombar { display:flex; gap:8px; align-items:center; background:var(--pn); border:1px solid var(--ln); border-radius:var(--radius); padding:8px 12px; box-shadow:var(--shadow); }
.zoombar .zlabel { font-weight:600; font-size:12px; color:var(--ink); white-space:nowrap; }
.zoombar .zoom-range { flex:1; min-width:70px; width:auto; margin:0; }
.zoombar .zstep { padding:5px 9px; font-size:13px; line-height:1; }
.zoom-pct { font:12px ui-monospace,Consolas,monospace; color:var(--mut); min-width:38px; text-align:right; }
.shortcuts { margin:0; font-size:11px; color:var(--mut); line-height:1.4; padding:0 2px; }
.zlb-status { font-size:12px; color:var(--mut); min-height:20px; padding:6px 10px; border-radius:var(--radius-sm); background:var(--pn); border:1px solid var(--ln); display:flex; align-items:center; justify-content:space-between; gap:10px; }
.zlb-status .status-cursor { font:11px ui-monospace,Consolas,monospace; white-space:nowrap; color:var(--ac); }
.zlb-status .status-drag { font:11px ui-monospace,Consolas,monospace; white-space:nowrap; color:var(--ac); background:var(--ac-soft); border-radius:999px; padding:2px 8px; }
.size-in { margin:-2px 0 8px; font:12px ui-monospace,Consolas,monospace; color:var(--ac); }
.scrollarea { overflow:auto; border:1px solid var(--ln); border-radius:var(--radius); padding:10px; min-height:300px; flex:1; background: radial-gradient(circle at 1px 1px, var(--ln) 1px, transparent 0) 0 0/18px 18px, var(--bg2); box-shadow: inset 0 1px 3px rgba(0,0,0,.04); }
/* Reglas de diseño (mm) alrededor del lienzo */
.canvas-wrap { position:relative; margin:0 auto; }
.ruler-h { position:absolute; top:0; left:26px; height:22px; overflow:hidden; border-bottom:1px solid var(--ln);
  background-color:var(--pn2);
  background-image:
    repeating-linear-gradient(90deg, var(--ln) 0 1px, transparent 1px var(--eighth, 12px)),
    repeating-linear-gradient(90deg, var(--mut) 0 1px, transparent 1px var(--quarter, 24px)),
    repeating-linear-gradient(90deg, var(--mut) 0 1px, transparent 1px var(--inch, 96px));
  background-size:100% 32%, 100% 56%, 100% 100%;
  background-position:bottom left, bottom left, top left;
  background-repeat:no-repeat, no-repeat, no-repeat; }
.ruler-h span { position:absolute; top:2px; font:8px ui-monospace,Consolas,monospace; color:var(--mut); transform:translateX(2px); }
.ruler-v { position:absolute; left:0; top:26px; width:22px; overflow:hidden; border-right:1px solid var(--ln);
  background-color:var(--pn2);
  background-image:
    repeating-linear-gradient(0deg, var(--ln) 0 1px, transparent 1px var(--eighth, 12px)),
    repeating-linear-gradient(0deg, var(--mut) 0 1px, transparent 1px var(--quarter, 24px)),
    repeating-linear-gradient(0deg, var(--mut) 0 1px, transparent 1px var(--inch, 96px));
  background-size:32% 100%, 56% 100%, 100% 100%;
  background-position:top right, top right, top left;
  background-repeat:no-repeat, no-repeat, no-repeat; }
.ruler-v span { position:absolute; left:2px; font:8px ui-monospace,Consolas,monospace; color:var(--mut); }
.ruler-corner { position:absolute; left:0; top:0; width:26px; height:26px; display:grid; place-items:center; font:8px ui-monospace,Consolas,monospace; color:var(--mut); background:var(--pn2); border-right:1px solid var(--ln); border-bottom:1px solid var(--ln); z-index:1; }
.stage { position:absolute; left:26px; top:26px; box-shadow:var(--shadow-lg); background:#fff; border-radius:2px; }
.label { position:relative; background:#fff; color:#000; transform-origin:0 0; overflow:hidden; }
.label.eraser { cursor:cell; }
.label.eraser .el { cursor:cell !important; }
/* Objetivo bajo la goma: sin esta marca el clic borra "a ciegas". */
.label.eraser .el:hover { outline:1px dashed #e11d48; outline-offset:0; }
/* Barras de desplazamiento del editor y de los paneles */
.zlb-editor ::-webkit-scrollbar { width:8px; height:8px; }
.zlb-editor ::-webkit-scrollbar-thumb { background:var(--ln); border-radius:4px; }
.zlb-editor ::-webkit-scrollbar-thumb:hover { background:var(--ac); }
.zlb-editor ::-webkit-scrollbar-track { background:transparent; }
.zlb-btn.on { border-color:var(--ac); background:var(--ac-soft); color:var(--ac); font-weight:700; }
.label.grid { background-image:linear-gradient(var(--ac-soft) 1px,transparent 1px),linear-gradient(90deg,var(--ac-soft) 1px,transparent 1px); background-size:3.17mm 3.17mm; }
.guides { position:absolute; inset:0; pointer-events:none; z-index:8; }
.guides .guide { position:absolute; display:block; }
.guides .guide.gx { top:-3mm; bottom:-3mm; width:0; border-left:1px dashed #e11d48; }
.guides .guide.gy { left:-3mm; right:-3mm; height:0; border-top:1px dashed #e11d48; }
.el { position:absolute; cursor:move; overflow:hidden; line-height:1.1; user-select:none; color:#000; touch-action:none; }
.el.sel { overflow:visible; outline:2px solid var(--ac); outline-offset:1px; z-index:5; box-shadow:0 0 0 3px var(--ac-soft); }
.el .hd { position:absolute; right:-7px; bottom:-7px; width:16px; height:16px; background:var(--ac); cursor:nwse-resize; border-radius:3px; box-shadow:0 0 0 1.5px #fff; touch-action:none; }
.el .barstripes { width:100%; }
.el .bartext { text-align:center; font:2.8mm monospace; color:#000; }
.el .shapebox { width:100%; height:100%; }
.el .linebox { position:absolute; }
.el .imgempty { display:flex; align-items:center; justify-content:center; width:100%; height:100%; border:0.3mm dashed #888; color:#888; font-size:10px; }
.el img { width:100%; height:100%; object-fit:contain; display:block; pointer-events:none; }
.dataitem { display:flex; flex-direction:column; gap:1px; padding:6px 0; border-bottom:1px solid var(--ln2); }
.dataitem strong { font-size:13px; color:var(--ink); font-family:ui-monospace,Consolas,monospace; }
.dataitem strong.empty { color:var(--warn); }
.el-list { list-style:none; margin:0; padding:0; max-height:220px; overflow:auto; border:1px solid var(--ln); border-radius:var(--radius-sm); }
.el-list button { width:100%; text-align:left; padding:6px 8px; font:11px ui-monospace,Consolas,monospace; color:var(--mut); background:var(--pn); border:0; border-bottom:1px solid var(--ln2); cursor:pointer; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.el-list button.on { background:var(--ac-soft); color:var(--ac); font-weight:700; }
.el-list button:hover { background:var(--ac-soft); }
</style>
