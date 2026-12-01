#!/usr/bin/env node
/**
 * check-sfc-refs.mjs
 *
 * Guard estático anti-runtime-errors para SFC Vue (script setup).
 * Detecta la clase de bug "identificador usado pero nunca definido":
 *   - referencias a refs/funciones en <template> que no existen en <script setup>
 *   - llamadas a funciones inexistentes dentro del propio <script setup>
 *     (caso real: loadConfirmedWithOptions() eliminada pero seguía llamada en watch/onMounted)
 *
 * Sin dependencias (Node >= 14). Uso: node scripts/check-sfc-refs.mjs
 * Exit 1 si hay referencias no resueltas (para integrarlo en lint/CI).
 */
import { readFileSync, readdirSync, statSync } from 'node:fs'
import { resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { join, extname } from 'node:path'

const ROOT = join(import.meta.dirname, '..')
const SRC_DIR = join(ROOT, 'src')

const JS_KEYWORDS = new Set([
  'as', 'async', 'await', 'break', 'case', 'catch', 'class', 'const', 'continue',
  'debugger', 'default', 'delete', 'do', 'else', 'enum', 'export', 'extends', 'false',
  'finally', 'for', 'from', 'function', 'get', 'if', 'import', 'in', 'instanceof',
  'let', 'new', 'null', 'of', 'return', 'set', 'static', 'super', 'switch', 'this',
  'throw', 'true', 'try', 'typeof', 'undefined', 'var', 'void', 'while', 'with', 'yield',
])

const GLOBALS = new Set([
  // literales numéricos / valores
  'NaN', 'Infinity',
  // tipos / constructores
  'Number', 'String', 'Boolean', 'Object', 'Array', 'Function', 'RegExp', 'Date',
  'Map', 'Set', 'WeakMap', 'WeakSet', 'Promise', 'Symbol', 'BigInt', 'Error',
  'TypeError', 'RangeError', 'ReferenceError', 'SyntaxError', 'URIError',
  'ArrayBuffer', 'SharedArrayBuffer', 'DataView', 'Uint8Array', 'Uint16Array',
  'Uint32Array', 'Int8Array', 'Int16Array', 'Int32Array', 'Float32Array',
  'Float64Array', 'BigInt64Array', 'BigUint64Array',
  // funciones globales
  'parseInt', 'parseFloat', 'isNaN', 'isFinite', 'decodeURI', 'decodeURIComponent',
  'encodeURI', 'encodeURIComponent', 'escape', 'unescape', 'eval', 'globalThis',
  'setTimeout', 'clearTimeout', 'setInterval', 'clearInterval', 'queueMicrotask',
  'structuredClone', 'atob', 'btoa', 'requestAnimationFrame', 'cancelAnimationFrame',
  'fetch', 'import', 'Intl', 'JSON', 'Math', 'Reflect', 'Proxy',
  // browser / DOM / APIs
  'window', 'document', 'navigator', 'location', 'history', 'screen', 'localStorage',
  'sessionStorage', 'crypto', 'performance', 'console', 'URL', 'URLSearchParams',
  'Blob', 'File', 'FileReader', 'FormData', 'Headers', 'Request', 'Response',
  'AbortController', 'AbortSignal', 'Event', 'CustomEvent', 'KeyboardEvent',
  'MouseEvent', 'PointerEvent', 'InputEvent', 'FocusEvent', 'ClipboardEvent',
  'SubmitEvent', 'TextEncoder', 'TextDecoder', 'Notification', 'Audio', 'Image',
  'WebSocket', 'EventSource', 'Worker', 'IntersectionObserver', 'ResizeObserver',
  'MutationObserver', 'DOMParser', 'XMLHttpRequest', 'DOMException', 'Node',
  'Element', 'HTMLElement', 'HTMLInputElement', 'SVGElement', 'getComputedStyle',
  'matchMedia', 'requestIdleCallback', 'cancelIdleCallback', 'getSelection',
  'CSS', 'import.meta', 'BarcodeDetector', 'XMLSerializer',
  'ImageData', 'Uint8ClampedArray', 'OffscreenCanvas', 'createImageBitmap',
])

// Macros de compilación de Vue (no requieren import)
const VUE_MACROS = new Set([
  'defineProps', 'defineEmits', 'defineExpose', 'defineModel', 'defineSlots',
  'defineOptions', 'defineComponent', 'defineAsyncComponent', 'withDefaults',
])

/**
 * Reemplaza literales de string por espacios (conserva offsets) pero CONSERVA
 * las expresiones `${…}` de los template literals.
 *
 * Antes se descartaba el template entero, así que una referencia usada dentro
 * de `${…}` no se validaba (falso negativo real: un `t` tapado por un
 * `forEach(t => …)` anidado en CameraCapture.vue llegó a producción).
 *
 * Contextos: código normal, dentro de un template (texto literal → espacios) y
 * dentro de `${…}` (código → se conserva). Las llaves anidadas y los templates
 * anidados se rastrean con una pila.
 */
export function stripStrings(code) {
  let out = ''
  let i = 0
  const stack = [{ type: 'code' }]
  let string = null

  const blank = (ch) => (ch === '\n' ? '\n' : ' ')
  const top = () => stack[stack.length - 1]

  while (i < code.length) {
    const c = code[i]

    if (string) {
      if (c === '\\') {
        out += blank(c) + blank(code[i + 1] ?? ' ')
        i += 2
        continue
      }
      if (c === string) {
        string = null
        out += ' '
        i++
        continue
      }
      out += blank(c)
      i++
      continue
    }

    if (top().type === 'template') {
      if (c === '\\') {
        out += '  '
        i += 2
        continue
      }
      if (c === '`') {
        stack.pop()
        out += ' '
        i++
        continue
      }
      if (c === '$' && code[i + 1] === '{') {
        out += '${'
        stack.push({ type: 'expr', depth: 0 })
        i += 2
        continue
      }
      out += blank(c)
      i++
      continue
    }

    if (c === "'" || c === '"') {
      string = c
      out += ' '
      i++
      continue
    }
    if (c === '`') {
      stack.push({ type: 'template' })
      out += ' '
      i++
      continue
    }
    const current = top()
    if (current.type === 'expr') {
      if (c === '{') {
        current.depth++
        out += c
        i++
        continue
      }
      if (c === '}') {
        if (current.depth === 0) {
          stack.pop()
          out += '}'
          i++
          continue
        }
        current.depth--
      }
    }
    out += c
    i++
  }
  return out
}

/** Quita literales regex (/.../flags) conservando offsets. Heurística: un `/` tras operador/inicio es regex. */
function stripRegexLiterals(code) {
  let out = ''
  let i = 0
  const prevSignificant = (j) => {
    while (j >= 0 && /\s/.test(code[j])) j--
    return j >= 0 ? code[j] : ''
  }
  while (i < code.length) {
    const c = code[i]
    if (c === '/' && code[i + 1] !== '/' && code[i + 1] !== '*') {
      const p = prevSignificant(i - 1)
      const startsRegex = p === '' || '([{=,:;!&|?+-*%^~<>'.includes(p)
      if (startsRegex) {
        out += ' '
        i++
        let inClass = false
        while (i < code.length) {
          if (code[i] === '\\') { out += '  '; i += 2; continue }
          if (code[i] === '[') { inClass = true; out += ' '; i++; continue }
          if (code[i] === ']' && inClass) { inClass = false; out += ' '; i++; continue }
          if (code[i] === '\n') { out += '\n'; i++; continue }
          if (code[i] === '/' && !inClass) { out += ' '; i++; break }
          out += ' ';
          i++
        }
        while (i < code.length && /[A-Za-z]/.test(code[i])) { out += ' '; i++ }
        continue
      }
    }
    out += c
    i++
  }
  return out
}

/** Quita comentarios de línea (//) y de bloque (/* \*\/) conservando offsets. Respeta strings. */
function stripComments(code) {
  let out = ''
  let i = 0
  let quote = null
  while (i < code.length) {
    const c = code[i]
    if (quote === null) {
      if (c === "'" || c === '"' || c === '`') {
        quote = c
        out += c
        i++
        continue
      }
      if (c === '/' && code[i + 1] === '/') {
        while (i < code.length && code[i] !== '\n') { out += ' '; i++ }
        continue
      }
      if (c === '/' && code[i + 1] === '*') {
        out += '  '
        i += 2
        while (i < code.length) {
          if (code[i] === '*' && code[i + 1] === '/') { out += '  '; i += 2; break }
          out += code[i] === '\n' ? '\n' : ' '
          i++
        }
        continue
      }
      out += c
      i++
      continue
    }
    // dentro de string: solo importa el cierre, respeta escapes
    if (c === '\\') {
      out += c + (code[i + 1] ?? '')
      i += 2
      continue
    }
    if (c === quote) {
      quote = null
      out += c
    } else {
      out += c
    }
    i++
  }
  return out
}

function isPropertyPosition(code, idx) {
  let j = idx - 1
  while (j >= 0 && /\s/.test(code[j])) j--
  return j >= 0 && code[j] === '.'
}

function isObjectKey(code, idx) {
  let j = idx - 1
  while (j >= 0 && /\s/.test(code[j])) j--
  if (j >= 0 && (code[j] === '{' || code[j] === ',')) {
    let k = idx
    while (k < code.length && /[A-Za-z0-9_$]/.test(code[k])) k++
    while (k < code.length && /\s/.test(code[k])) k++
    return k < code.length && code[k] === ':'
  }
  return false
}

/** Todos los identificadores candidatos de un texto (tras limpiar strings). No position props ni object keys. */
function candidates(code) {
  const out = []
  const re = /[A-Za-z_$][A-Za-z0-9_$]*/g
  let m
  while ((m = re.exec(code))) {
    const token = m[0]
    if (isPropertyPosition(code, m.index)) continue
    if (isObjectKey(code, m.index)) continue
    out.push({ name: token, index: m.index })
  }
  return out
}

/**
 * Blanquea las sentencias `import ... from '...'` (y `import '...'`) del codigo
 * que se va a escanear en busca de REFERENCIAS sin resolver.
 *
 * Los nombres de un import estan definidos por definicion: solo hace falta
 * registrarlos como definicion (ver `extractDefinitions`). Contarlos ademas como
 * referencias produce falsos positivos con los alias:
 * `import { normalizeAwb as normAwb }` define `normAwb`, pero el texto tambien
 * contiene `normalizeAwb`, y ese token se reportaba como "simbolo no definido"
 * aunque jamas se use en el archivo.
 *
 * Se reemplazan los caracteres por espacios en vez de borrar el texto para
 * conservar los offsets y los saltos de linea (los numeros de linea que reporta
 * el guard siguen siendo correctos).
 */
function stripImports(code) {
  const blank = (m) => m.replace(/[^\n]/g, ' ')
  return code
    .replace(/\bimport\b[\s\S]*?\bfrom\s*(['"])[^'"]*\1/g, blank)
    .replace(/\bimport\s*(['"])[^'"]*\1/g, blank)
}

/** Nombres definidos a partir del código de <script setup>. */
/**
 * Mapa de profundidad de llaves por indice (profundidad ANTES del caracter).
 * Se usa para aceptar solo declaraciones de nivel superior: un `const x`
 * dentro del cuerpo de una funcion no es visible desde el template, igual que
 * un parametro de arrow (`x => ...` no abre llave, asi que la profundidad por
 * si sola no alcanza para ese caso: ver mas abajo).
 */
function braceDepthMap(code) {
  const depth = new Int32Array(code.length)
  let d = 0
  for (let i = 0; i < code.length; i++) {
    depth[i] = d
    const c = code[i]
    if (c === '{') d++
    else if (c === '}') d = d > 0 ? d - 1 : 0
  }
  return depth
}

export function extractDefinitions(script) {
  // Dos conjuntos con requisitos OPUESTOS:
  //  - `topLevel`: lo que un <template> puede ver (bindings de primer nivel).
  //  - `lenient` : ademas incluye params de arrow/function, `catch (e)` y
  //                variables de `for`, que SI son ambito valido dentro del script.
  // Mezclarlos tapaba bugs reales: `t` en el template de CameraCapture.vue se
  // daba por definido porque existia un `forEach(t => t.stop())` anidado, y el
  // componente reventaba en runtime con `_ctx.t is not a function`.
  const depth = braceDepthMap(script)
  const topLevel = new Set()
  const lenient = new Set()
  const add = (name) => { topLevel.add(name); lenient.add(name) }
  const addLenientOnly = (name) => { lenient.add(name) }
  const defs = topLevel
  // Solo las declaraciones de nivel superior alimentan el template. Los params
  // de arrow/function, los `catch (e)` y las variables de `for` viven en su
  // propio ambito y NUNCA son visibles desde el template: registrarlos como
  // definiciones tapa bugs reales (CameraCapture.vue usaba `t` en el template
  // thinking que venía de useI18n, cuando lo unico que existia era el arrow
  // param `t => t.stop()` de un forEach).
  // Ojo: `declRe` empieza su match en el `}` o `;` previo, que pertenece al
  // scope que acaba de cerrar; hay que medir en la palabra clave (const/let/
  // var/function), que si es de nivel superior.
  const keywordIdx = (start, text) => {
    const km = text.match(/(?:const|let|var|function)\b/)
    return km ? start + km.index : start
  }
  // Se acepta el nivel superior si el indice es 0 en el mapa CRUDO **o** en el
  // stripped. Ningun stripper es perfecto: una llave dentro de un literal rompe
  // el crudo (falso positivo en ExportsView.vue) y un backtick/apostrofe puede
  // romper el stripped (falso positivo en WarehouseReceiptsView.vue). OR cubre
  // ambos casos. Esto NO debilita la deteccion de `t`: los params de arrow nunca
  // entran en `topLevel`, independientemente del depth map.
  const depthStripped = braceDepthMap(stripStrings(stripComments(stripRegexLiterals(script))))
  const isTopLevel = (index) => (depth[index] ?? 0) === 0 || (depthStripped[index] ?? 0) === 0
  const declIsTopLevel = (m) => isTopLevel(keywordIdx(m.index, m[0]))

  // imports — parser por formas (soporta saltos de línea dentro de los { })
  // 1) import { a, b as c } from 'x'   2) import d, { e } from 'x'
  // 3) import * as ns from 'x'          4) import 'x'  (sin bindings)
  const fromRe = /\s*from\s*['"][^'"]+['"]/g
  const importRe = /\bimport\b/g
  let m
  while ((m = importRe.exec(script))) {
    const rest = script.slice(m.index + 'import'.length)
    // side-effect: import 'x.css'
    const bare = rest.match(/^\s*['"]/)
    if (bare) continue
    // namespace: import * as ns
    const ns = rest.match(/^\s*\*\s+as\s+([A-Za-z_$][A-Za-z0-9_$]*)/)
    if (ns) { add(ns[1]); continue }
    // localiza el `from '...'` que cierra este import (sin cruzar otro import)
    fromRe.lastIndex = 0
    let f
    let fromAt = -1
    while ((f = fromRe.exec(rest))) {
      const between = rest.slice(0, f.index)
      if (/\bimport\b/.test(between)) break // es otro import: fin
      fromAt = f.index
      break
    }
    if (fromAt === -1) continue
    const spec = rest.slice(0, fromAt)
    // recoge nombres: los del bloque { } y el default previo a la coma
    const braced = spec.match(/\{([\s\S]*?)\}/)
    if (braced) {
      for (const p of braced[1].split(',')) {
        const name = p.split(/\s+as\s+/).pop().trim()
        if (name && /^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) add(name)
      }
    }
    const beforeBrace = braced ? spec.slice(0, spec.indexOf('{')) : spec
    for (const d of beforeBrace.split(',')) {
      const name = d.trim()
      if (name && /^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) add(name)
    }
  }

  // declaraciones simples y destructuring, SIN saltar líneas ni comas del cuerpo:
  // const a = .. , const {b} = .. , let c .. , let d, e = ..
  const declRe = /(?:^|[\n;}])\s*(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*|\{[^}]*\}|\[[^\]]*\])\s*/g
  while ((m = declRe.exec(script))) {
    for (const name of destructureNames(m[1])) {
      if (declIsTopLevel(m)) add(name); else addLenientOnly(name)
    }
  }
  // declaradores múltiples en una misma sentencia: let pcs = 0, gross = 0, tare = 0
  // `let a = 1, b = 2`: la coma es el punto de medicion. Las claves de objeto
  // (`{ a: 1, b: 2 }`) no llegan aqui porque no llevan `=`, asi que un objeto
  // de primer nivel no falsea la profundidad.
  const multiDeclRe = /,\s*([A-Za-z_$][A-Za-z0-9_$]*|\{[^}]*\}|\[[^\]]*\])\s*=(?!=)/g
  while ((m = multiDeclRe.exec(script))) {
    const target = isTopLevel(m.index) ? add : addLenientOnly
    for (const name of destructureNames(m[1])) target(name)
  }
  // declaraciones tras for/while/catch/function( y operadores
  const declRe2 = /\b(?:const|let|var)\s+([A-Za-z_$][A-Za-z0-9_$]*|\{[^}]*\}|\[[^\]]*\])\s*(?==|[;,]\s*$|[;,]\s*(?:const|let|var|undefined|`))/g
  while ((m = declRe2.exec(script))) {
    // m.index cae en la palabra clave (const/let/var): se mide ahi.
    const target = isTopLevel(m.index) ? add : addLenientOnly
    for (const name of destructureNames(m[1])) target(name)
  }

  // destructuring sin declarador: ({ a } = x) /  [a] = x
  const destrRe = /\b\s*(\{[^}]*\}\s*=\s*[^;]|\[[^\]]*\]\s*=\s*[^;])\b/g
  while ((m = destrRe.exec(script))) {
    if (!declIsTopLevel(m)) continue
    const head = m[1].split('=')[0].trim()
    for (const name of destructureNames(head)) add(name)
  }

  // props de defineProps({...}): claves de objeto de nivel superior + params de callback
  // Se extrae el cuerpo con balanceo de paréntesis (soporta defaults `() => []`
  // que romperían un regex no-greedy que corta en el primer `)`).
  const propsCalls = [...script.matchAll(/defineProps\s*\(/g)]
  for (const call of propsCalls) {
    const body = matchBalancedParens(script, call.index + call[0].length - 1)
    if (body === null) continue
    const inner = body.inner
    if (inner.trim().startsWith('[')) {
      // forma array: defineProps(['a','b','c'])
      for (const q of inner.matchAll(/'([^']+)'|"([^"]+)"/g)) {
        if (q[1]) add(q[1])
      }
    } else {
      for (const k of topLevelObjectKeys(inner)) add(k)
    }
  }

  // Nota: los params de arrow (a, b) => y de function foo(a, b) NO se registran.
  // Son ambito propio y el template no los ve. Registrarlos fue la causa de un
  // falso negativo real: `t` en el template de CameraCapture.vue se daba por
  // definido por un `forEach(t => t.stop())` anidado.
  // function declarations (nombre) — el nombre SI es de nivel superior
  const fnRe = /\bfunction\s+([A-Za-z_$][A-Za-z0-9_$]*)\s*\(/g
  while ((m = fnRe.exec(script))) {
    // Una `function` nombrada anidada (p.ej. splitLine dentro de parseCsv) es
    // valida en su ambito aunque no sea visible desde el template: sin la rama
    // else sus propios usos se reportaban como simbolos inexistentes.
    if (declIsTopLevel(m)) add(m[1])
    else addLenientOnly(m[1])
  }
  // Params y variables de ambito propio: validos DENTRO del script, invisibles
  // para el template. Solo alimentan el conjunto `lenient`.
  const paramsRe = /\(([^()]*)\)\s*=>/g
  while ((m = paramsRe.exec(script))) {
    for (const p of splitParams(m[1])) addLenientOnly(p)
  }
  const declParamsRe = /\bfunction\s+[A-Za-z_$][\w$]*\s*\(([^()]*)\)/g
  while ((m = declParamsRe.exec(script))) {
    for (const p of splitParams(m[1])) addLenientOnly(p)
  }
  const oneParamRe = /\b([A-Za-z_$][A-Za-z0-9_$]*)\s*=>/g
  while ((m = oneParamRe.exec(script))) {
    let j = m.index - 1
    while (j >= 0 && /\s/.test(script[j])) j--
    const prev = script[j] ?? ''
    if (!/[a-zA-Z0-9_$.]/.test(prev)) addLenientOnly(m[1])
  }
  const catchRe = /\bcatch\s*\(([^)]+)\)/g
  while ((m = catchRe.exec(script))) {
    const p = m[1].trim()
    if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(p)) addLenientOnly(p)
  }
  const forRe = /\bfor\s*\((?:(?:const|let|var)\s+)?([A-Za-z_$][A-Za-z0-9_$]*|\{[^}]*\}|\[[^\]]*\])\s*(?:in|of|=)/g
  while ((m = forRe.exec(script))) {
    for (const name of destructureNames(m[1])) addLenientOnly(name)
  }

  return { topLevel, lenient }
}

/** Nombres de una parte destructural: "{a, b}" / "[a, b]" / "a" -> Set de nombres. */
function destructureNames(part) {
  const names = []
  const inner = part.trim()
  const body = inner.startsWith('{') || inner.startsWith('[') ? inner.slice(1, -1) : inner
  for (const seg of body.split(',')) {
    const raw = seg.trim()
    if (!raw) continue
    let name = raw
    if (raw.startsWith('...')) {
      name = raw.slice(3)
    } else {
      const colon = name.split(':')
      name = colon.length > 1 ? colon[colon.length - 1] : name
    }
    name = name.split(/[=:]/)[0].trim().trim().replace(/\s+as\s+.*$/, '')
    if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) names.push(name)
  }
  return names
}

/** Params de una lista "(a, b = 1, {c}, [d], e: f)" -> nombres definidos. */
function splitParams(list) {
  // dividir por top-level (respeta {..} [..] anidados): (a, {b}, [c, d]) => ...
  const names = []
  let parts = [list]
  const nested = /[{[]/.test(list)
  if (!nested) parts = list.split(',')
  for (const p of nested ? splitTopLevelCommas(list) : parts) {
    const raw = p.trim()
    if (!raw) continue
    if (raw.startsWith('{') || raw.startsWith('[')) {
      for (const n of destructureNames(raw)) if (n && !names.includes(n)) names.push(n)
    } else {
      const name = raw.split(/[=:]/)[0].trim().replace(/^\.{3}/, '')
      if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name) && !names.includes(name)) names.push(name)
    }
  }
  return names
}

/** Divide por comas de nivel superior (no dentro de {..} [..] (..)) conservando "@" de decorators TS.*/
function splitTopLevelCommas(list) {
  const out = []
  let depth = 0, cur = '', quote = null
  for (let i = 0; i < list.length; i++) {
    const c = list[i]
    if (quote) {
      cur += c
      if (c === quote) quote = null
      continue
    }
    if (c === "'" || c === '"' || c === '`') { quote = c; cur += c; continue }
    if (c === '{' || c === '[' || c === '(') depth++
    if (c === '}' || c === ']' || c === ')') depth--
    if (c === ',' && depth === 0) { out.push(cur); cur = ''; continue }
    cur += c
  }
  if (cur.trim()) out.push(cur)
  return out
}

/** Claves de nivel superior de un objeto literal (defineProps / defineEmits).
 *  El body viene como "{\n  prop: {...}," y las claves están a depth===1
 *  (tras el brace de apertura). Ignora quotes y claves anidadas.
 */
function topLevelObjectKeys(body) {
  const keys = []
  let depth = 0
  let i = 0
  // saltar el brace de apertura (el body empieza con "{")
  while (i < body.length) {
    const c = body[i]
    if (c === '{') { depth++; i++; break }
    if (!/\s/.test(c)) break // no empieza con {: devolver vacío
    i++
  }
  if (depth === 0) return keys
  while (i < body.length) {
    const c = body[i]
    if (c === "'" || c === '"' || c === '`') {
      const q = c
      i++
      while (i < body.length && body[i] !== q) { if (body[i] === '\\') i++; i++ }
      i++
      continue
    }
    if (c === '{') depth++
    else if (c === '}') depth--
    else if (depth === 1 && /[A-Za-z_$]/.test(c)) {
      let start = i
      while (i < body.length && /[A-Za-z0-9_$]/.test(body[i])) i++
      const key = body.slice(start, i)
      let j = i
      while (j < body.length && /\s/.test(body[j])) j++
      if (body[j] === ':' && !keys.includes(key)) keys.push(key)
    }
    i++
  }
  return keys
}

/** Desde el índice del `(` inicial, devuelve {inner, end} del cuerpo de defineProps
 *  balanceando paréntesis (soporta `default: () => [...]`, strings con `)`/`(`, etc.).
 *  Devuelve null si no hay cierre. `openIdx` apunta al carácter `(`. */
function matchBalancedParens(text, openIdx) {
  let depth = 0
  let i = openIdx
  const n = text.length
  while (i < n) {
    const c = text[i]
    if (c === "'" || c === '"' || c === '`') {
      const q = c
      i++
      while (i < n && text[i] !== q) { if (text[i] === '\\') i++; i++ }
      i++
      continue
    }
    if (c === '(') depth++
    else if (c === ')') { depth--; if (depth === 0) break }
    i++
  }
  if (depth !== 0) return null
  return { inner: text.slice(openIdx + 1, i), end: i }
}

/** Nombres permitidos dentro de <template> (v-for, v-slot, $refs..., macros). */
function templateScope(template) {
  const scope = new Set()
  const forRe = /\bv-for\s*=\s*["']([^"']*)["']/g
  let m
  while ((m = forRe.exec(template))) {
    const expr = m[1]
    const inIdx = expr.search(/\sin\s|\sof\s/)
    if (inIdx === -1) continue
    const left = expr.slice(0, inIdx).trim()
    // "(uld, index)" o "uld" o "(m, idx)"
    for (const name of left.replace(/^\(|\)$/g, '').split(',').map(s => s.trim().split('=')[0].trim())) {
      if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) scope.add(name)
    }
  }
  // v-slot / #slot con o sin nombre: #default="{ row }", #cell-method="{ row, value }"
  const slotRe = /\bv-slot(?:[:\s][^\s=]*)?\s*=\s*["']\{?([^"']*)\}?["']|\#[\w-]+\s*=\s*["']\{?([^"']*)\}?["']/g
  while ((m = slotRe.exec(template))) {
    const content = m[1] || m[2] || ''
    for (const raw of content.split(',')) {
      // "(a, b)" / "{ a }" / "{ a = x }" → solo el identificador
      const name = raw.trim().split('=')[0].trim().replace(/^\.{3}/, '').match(/^[A-Za-z_$][A-Za-z0-9_$]*/)?.[0]
      if (name) scope.add(name)
    }
  }
  return scope
}

/** Params de arrow functions dentro de una expresión de plantilla: (e) => ... o e => ... */
function arrowParams(expr) {
  const locals = new Set()
  const multiRe = /\(([^()]*)\)\s*=>/g
  let m
  while ((m = multiRe.exec(expr))) {
    for (const p of m[1].split(',')) {
      const name = p.trim().split(/[=:]/)[0].trim().replace(/^\.{3}/, '')
      if (/^[A-Za-z_$][A-Za-z0-9_$]*$/.test(name)) locals.add(name)
    }
  }
  const oneRe = /\b([A-Za-z_$][A-Za-z0-9_$]*)\s*=>/g
  while ((m = oneRe.exec(expr))) {
    if (!/[a-zA-Z0-9_$.]/.test(expr[m.index - 1] ?? '')) locals.add(m[1])
  }
  return locals
}

function lineOf(code, globalStart, idx) {
  const upTo = code.slice(0, idx)
  const lines = upTo.split('\n').length
  return lines + globalStart // approx: +0 (block offset added by caller)
}

/**
 * Extrae el <template> RAÍZ respetando los <template> anidados de los slots
 * (#cell-x, v-slot, <template v-for>). Un regex no-greedy cortaría en el primer
 * </template> —el de un slot— y dejaría sin analizar media vista.
 */
function extractRootTemplate(src) {
  const open = /<template(?:\s[^>]*)?>/i.exec(src)
  if (!open) return null
  const contentStart = open.index + open[0].length
  const tagRe = /<template(?:\s[^>]*)?>|<\/template>/gi
  tagRe.lastIndex = contentStart
  let depth = 1
  let m
  while ((m = tagRe.exec(src))) {
    if (m[0].startsWith('</')) {
      depth--
      if (depth === 0) return { content: src.slice(contentStart, m.index), start: contentStart }
    } else {
      depth++
    }
  }
  return null
}

function analyseFile(file) {
  const src = readFileSync(file, 'utf8')
  const issues = []
  const globalBases = new Set([...GLOBALS, ...VUE_MACROS, ...JS_KEYWORDS])

  const tpl = extractRootTemplate(src)
  const setupMatches = [...src.matchAll(/<script\b([^>]*)>([\s\S]*?)<\/script>/gi)]
  const setupBlock = setupMatches.find(([, attrs]) => attrs.includes('setup'))
  if (!setupBlock) return issues // no setup, no guard

  const setupCode = setupBlock[2]
  const setupStart = src.indexOf(setupCode)
  const { topLevel: definedTop, lenient: definedLenient } = extractDefinitions(setupCode)

  // --- 1) referencias dentro del propio <script setup> ---
  // OJO: los imports se eliminan ANTES de quitar los strings, porque el patron
  // necesita las comillas del specifier (`from '...'`). `stripImports` solo
  // cambia los caracteres por espacios, asi que los offsets no se mueven y los
  // numeros de linea que reporta el guard siguen siendo exactos.
  const setupNoImports = stripImports(setupCode)
  const cleanSetup = stripStrings(stripComments(stripRegexLiterals(setupNoImports)))
  const setupStartLine = src.slice(0, setupStart).split('\n').length
  const setupCands = candidates(cleanSetup)
  for (const cand of setupCands) {
    if (!definedLenient.has(cand.name) && !globalBases.has(cand.name) && !cand.name.startsWith('$')) {
      const line = lineOf(cleanSetup, setupStartLine, cand.index)
      issues.push({ file, line, kind: 'setup', symbol: cand.name })
    }
  }

  // --- 2) referencias del <template> ---
  if (tpl) {
    const template = tpl.content
    const templateStart = tpl.start
    const allowed = new Set([...definedTop, ...templateScope(template), ...globalBases])

    // mustache {{ ... }}
    const muRe = /{{([\s\S]*?)}}/g
    let mm
    while ((mm = muRe.exec(template))) {
      const clean = stripStrings(stripComments(mm[1]))
      const exprLocals = arrowParams(clean)
      for (const cand of candidates(clean)) {
        if (!allowed.has(cand.name) && !exprLocals.has(cand.name) && !cand.name.startsWith('$')) {
          const line = src.slice(0, templateStart + mm.index).split('\n').length
          issues.push({ file, line, kind: 'template', symbol: cand.name })
        }
      }
    }

    // atributos reactivos: :prop=".." @evt=".." v-*=".."
    // El nombre del binding va pegado al prefijo (sin espacios); así v-else/v-if
    // sin valor NO capturan el siguiente atributo estático class="..." .
    const attrRe = /(?:@[^\s=]*|:[^\s=]*|v-[^\s=]*)\s*=\s*"([^"]*)"/g
    while ((mm = attrRe.exec(template))) {
      const clean = stripStrings(stripComments(mm[1]))
      const exprLocals = arrowParams(clean)
      for (const cand of candidates(clean)) {
        if (!allowed.has(cand.name) && !exprLocals.has(cand.name) && !cand.name.startsWith('$')) {
          const line = src.slice(0, templateStart + mm.index).split('\n').length
          issues.push({ file, line, kind: 'template', symbol: cand.name })
        }
      }
    }
  }

  return issues
}

function walk(dir, files = []) {
  for (const name of readdirSync(dir)) {
    const p = join(dir, name)
    if (statSync(p).isDirectory()) {
      walk(p, files)
    } else if (extname(p) === '.vue') {
      files.push(p)
    }
  }
  return files
}

/* Solo se escanea cuando el archivo se ejecuta como CLI. Importarlo desde un
 * test (p.ej. tests/sfcRefGuard.spec.js) debe limitarse a exponer las funciones
 * sin lanzar el escaneo de src/ ni tocar process.exit. */
const isCli = process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)

if (isCli) {
  const files = walk(SRC_DIR)
  let totalIssues = 0
  for (const f of files) {
    const issues = analyseFile(f)
    for (const i of issues) {
      totalIssues++
      console.log(`${i.file}:${i.line}  [${i.kind}]  símbolo no definido: ${i.symbol}`)
    }
  }

  if (totalIssues === 0) {
    console.log(`\ncheck-sfc-refs ✓ ${files.length} SFC analizados, 0 referencias no resueltas.`)
  } else {
    console.log(`\ncheck-sfc-refs ✗ ${totalIssues} referencia(s) no resuelta(s) en ${files.length} SFC.`)
    process.exit(1)
  }
}