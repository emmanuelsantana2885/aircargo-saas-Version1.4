/* Cálculo de pesos del recibo de bodega (Fase 4 / F-01).
 *
 * Estas funciones vivían dentro de `WarehouseReceiptsView.vue` mezcladas con el
 * estado reactivo, el DOM y las llamadas al API, así que no había forma de
 * probarlas ni de reutilizarlas. Son puras: reciben una pieza y los parámetros
 * de cálculo ya resueltos para la aerolínea y devuelven números.
 *
 * El espejo autoritativo está en el backend
 * (`warehouseservice/calc/ChargeableCalculator`): mismos métodos, mismo orden
 * (mínimo → redondeo) y misma derivación de KGS a partir de LBS cuando el
 * método es SCALE.
 */

export const LB_PER_KG = 2.20462
export const DEFAULT_DIM_FACTOR_KG = 366
export const DEFAULT_DIM_FACTOR_LBS = 194
export const CHARGEABLE_METHODS = Object.freeze(['MAX', 'SUM', 'SCALE', 'DIM'])

/** Número finito o el valor por defecto (null/''/NaN → dflt). */
export function numOr(v, dflt) {
  if (v === null || v === undefined || v === '') return dflt
  const n = Number(v)
  return Number.isFinite(n) ? n : dflt
}

/** Método de cálculo normalizado; cualquier valor desconocido cae a MAX. */
export function normMethod(v) {
  const m = String(v || 'MAX').toUpperCase()
  return CHARGEABLE_METHODS.includes(m) ? m : 'MAX'
}

/** Redondeo hacia arriba a un escalón; un escalón 0 o negativo no cambia nada. */
export function roundUpTo(value, step) {
  const s = numOr(step, 0)
  return s > 0 ? Math.ceil(value / s) * s : value
}

/** Aplica el mínimo cobrable sólo si es positivo (0 = sin mínimo). */
export function applyMinimum(value, min) {
  const m = numOr(min, 0)
  return m > 0 ? Math.max(value, m) : value
}

/** Volumen total de la pieza en pulgadas cúbicas (dimensiones × cantidad). */
export function pieceVolumeIn3(piece) {
  const p = piece || {}
  const l = Number(p.lengthIn) || 0
  const w = Number(p.widthIn) || 0
  const h = Number(p.heightIn) || 0
  const qty = Number(p.pieces) || 1
  return l * w * h * qty
}

/**
 * Pesos de una pieza según el perfil de cálculo de la aerolínea.
 *
 * @param {object} piece  { lengthIn, widthIn, heightIn, pieces, scaleWeightLbs }
 * @param {object} config { dimFactorKg, dimFactorLbs, chargeableMethod,
 *                          roundUpKg, roundUpLbs, minChargeableKg, minChargeableLbs }
 * @returns {{dimWeightKg:number, dimWeightLbs:number, scaleWeightKg:number,
 *            chargeableKg:number, chargeableLbs:number, method:string}}
 */
export function computePieceWeights(piece, config) {
  const p = piece || {}
  const cfg = config || {}
  const method = normMethod(cfg.chargeableMethod)

  const vol = pieceVolumeIn3(p)
  const dimFactorKg = numOr(cfg.dimFactorKg, 0) || DEFAULT_DIM_FACTOR_KG
  const dimFactorLbs = numOr(cfg.dimFactorLbs, 0) || DEFAULT_DIM_FACTOR_LBS
  const dimWeightKg = vol > 0 ? vol / dimFactorKg : 0
  const dimWeightLbs = vol > 0 ? vol / dimFactorLbs : 0

  const scaleLbs = Number(p.scaleWeightLbs) || 0
  const scaleWeightKg = scaleLbs ? scaleLbs / LB_PER_KG : 0

  let baseLbs = Math.max(scaleLbs, dimWeightLbs)
  let baseKg = Math.max(scaleWeightKg, dimWeightKg)
  if (method === 'SUM') {
    baseLbs = scaleLbs + dimWeightLbs
    baseKg = scaleWeightKg + dimWeightKg
  } else if (method === 'SCALE') {
    baseLbs = scaleLbs
    baseKg = scaleWeightKg
  } else if (method === 'DIM') {
    baseLbs = dimWeightLbs
    baseKg = dimWeightKg
  }

  // Orden fijado por el backend: primero el mínimo, después el redondeo.
  let chargeableLbs = roundUpTo(applyMinimum(baseLbs, cfg.minChargeableLbs), cfg.roundUpLbs)
  let chargeableKg = roundUpTo(applyMinimum(baseKg, cfg.minChargeableKg), cfg.roundUpKg)

  if (method === 'SCALE') {
    // Báscula en ambos ejes: los KGS se derivan del valor ya redondeado en LBS
    // para que ambos números cuenten la misma historia.
    chargeableKg = chargeableLbs / LB_PER_KG
  }

  return { dimWeightKg, dimWeightLbs, scaleWeightKg, chargeableKg, chargeableLbs, method }
}

/** Suma un campo numérico de una lista de piezas (null/NaN cuentan como 0). */
export function sumField(pieces, field) {
  return (pieces || []).reduce((s, p) => s + (Number(p?.[field]) || 0), 0)
}

/** Totales de un conjunto de piezas (MAWB completa o las de una HAWB). */
export function pieceTotals(pieces) {
  const list = pieces || []
  return {
    pieces: list.reduce((s, p) => s + (Number(p?.pieces) || 1), 0),
    dimWeight: sumField(list, 'dimWeight'),
    dimWeightLbs: sumField(list, 'dimWeightLbs'),
    dimWeightKg: sumField(list, 'dimWeightKg'),
    scaleWeightLbs: sumField(list, 'scaleWeightLbs'),
    scaleWeightKg: sumField(list, 'scaleWeightKg'),
    chargeableLbs: sumField(list, 'chargeableLbs'),
    chargeableKg: sumField(list, 'chargeableKg'),
  }
}
