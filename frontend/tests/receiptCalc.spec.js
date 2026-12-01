import { describe, it, expect } from 'vitest'
import {
  DEFAULT_DIM_FACTOR_KG,
  DEFAULT_DIM_FACTOR_LBS,
  LB_PER_KG,
  applyMinimum,
  computePieceWeights,
  normMethod,
  numOr,
  pieceTotals,
  pieceVolumeIn3,
  roundUpTo,
  sumField,
} from '../src/utils/receiptCalc'

/* El cálculo del recibo se movió fuera de la vista (F-01). Este contrato fija
 * las reglas que el backend implementa en `ChargeableCalculator`, para que un
 * cambio silencioso en uno de los dos lados se note aquí. */

const piece = (over = {}) => ({
  lengthIn: 24,
  widthIn: 20,
  heightIn: 12,
  pieces: 1,
  scaleWeightLbs: 0,
  ...over,
})

describe('pieceVolumeIn3', () => {
  it('multiplica dimensiones por la cantidad de piezas', () => {
    expect(pieceVolumeIn3({ lengthIn: 10, widthIn: 10, heightIn: 10, pieces: 3 })).toBe(3000)
  })

  it('trata dimensiones vacías como 0 y cantidad vacía como 1', () => {
    expect(pieceVolumeIn3({ lengthIn: null, widthIn: 4, heightIn: 5, pieces: null })).toBe(0)
    expect(pieceVolumeIn3({ lengthIn: 2, widthIn: 3, heightIn: 4 })).toBe(24)
  })
})

describe('numOr / normMethod / roundUpTo / applyMinimum', () => {
  it('numOr conserva 0 y cae al default con null, vacío o NaN', () => {
    expect(numOr(0, 5)).toBe(0)
    expect(numOr(null, 5)).toBe(5)
    expect(numOr('', 5)).toBe(5)
    expect(numOr('abc', 5)).toBe(5)
    expect(numOr('12.5', 0)).toBe(12.5)
  })

  it('normMethod acepta los cuatro métodos sin distinguir mayúsculas', () => {
    expect(normMethod('sum')).toBe('SUM')
    expect(normMethod('DIM')).toBe('DIM')
    expect(normMethod('otro')).toBe('MAX')
    expect(normMethod(null)).toBe('MAX')
  })

  it('roundUpTo redondea hacia arriba y no toca el valor sin escalón', () => {
    expect(roundUpTo(10.2, 0.5)).toBe(10.5)
    expect(roundUpTo(10, 0.5)).toBe(10)
    expect(roundUpTo(10.2, 0)).toBe(10.2)
    expect(roundUpTo(10.2, -1)).toBe(10.2)
  })

  it('applyMinimum sólo aplica mínimos positivos', () => {
    expect(applyMinimum(4, 10)).toBe(10)
    expect(applyMinimum(14, 10)).toBe(14)
    expect(applyMinimum(4, 0)).toBe(4)
  })
})

describe('computePieceWeights: métodos de cobro', () => {
  it('MAX toma el mayor entre báscula y volumétrico', () => {
    // volumen 5760 in³ → 5760/194 = 29.69 lbs ; 5760/366 = 15.74 kg
    const w = computePieceWeights(piece({ scaleWeightLbs: 40 }), { chargeableMethod: 'MAX' })
    expect(w.dimWeightLbs).toBeCloseTo(5760 / 194, 6)
    expect(w.chargeableLbs).toBeCloseTo(40, 6)
    expect(w.chargeableKg).toBeCloseTo(40 / LB_PER_KG, 6)
    expect(w.method).toBe('MAX')
  })

  it('SUM suma báscula y volumétrico', () => {
    const w = computePieceWeights(piece({ scaleWeightLbs: 10 }), { chargeableMethod: 'SUM' })
    expect(w.chargeableLbs).toBeCloseTo(10 + 5760 / 194, 6)
  })

  it('SCALE ignora el volumétrico y deriva KGS del LBS ya redondeado', () => {
    const w = computePieceWeights(piece({ scaleWeightLbs: 10 }), {
      chargeableMethod: 'SCALE',
      roundUpLbs: 5,
    })
    expect(w.chargeableLbs).toBe(10) // 10 ya es múltiplo de 5
    expect(w.chargeableKg).toBeCloseTo(10 / LB_PER_KG, 6)

    const w2 = computePieceWeights(piece({ scaleWeightLbs: 12 }), {
      chargeableMethod: 'SCALE',
      roundUpLbs: 5,
    })
    expect(w2.chargeableLbs).toBe(15)
    expect(w2.chargeableKg).toBeCloseTo(15 / LB_PER_KG, 6)
  })

  it('DIM usa sólo el volumétrico aunque haya báscula', () => {
    const w = computePieceWeights(piece({ scaleWeightLbs: 999 }), { chargeableMethod: 'DIM' })
    expect(w.chargeableLbs).toBeCloseTo(5760 / 194, 6)
  })

  it('sin configuración usa los factores por defecto 366 / 194', () => {
    const w = computePieceWeights(piece())
    expect(w.dimWeightKg).toBeCloseTo(5760 / DEFAULT_DIM_FACTOR_KG, 6)
    expect(w.dimWeightLbs).toBeCloseTo(5760 / DEFAULT_DIM_FACTOR_LBS, 6)
  })

  it('un método desconocido se comporta como MAX', () => {
    const w = computePieceWeights(piece({ scaleWeightLbs: 40 }), { chargeableMethod: 'XX' })
    expect(w.method).toBe('MAX')
    expect(w.chargeableLbs).toBeCloseTo(40, 6)
  })

  it('aplica el mínimo ANTES del redondeo', () => {
    // base 2.4 lb → mínimo 3 → redondeo 0.5 → 3.0 (si se redondeara antes daría 2.5)
    const w = computePieceWeights(piece({ lengthIn: 1, widthIn: 1, heightIn: 1, scaleWeightLbs: 2.4 }), {
      chargeableMethod: 'SCALE',
      minChargeableLbs: 3,
      roundUpLbs: 0.5,
    })
    expect(w.chargeableLbs).toBe(3)
  })

  it('una pieza sin dimensiones ni peso cobra 0 (y no NaN)', () => {
    const w = computePieceWeights({}, { chargeableMethod: 'MAX' })
    expect(Number.isFinite(w.dimWeightLbs)).toBe(true)
    expect(w.dimWeightLbs).toBe(0)
    expect(w.scaleWeightKg).toBe(0)
    expect(w.chargeableLbs).toBe(0)
    expect(w.chargeableKg).toBe(0)
  })

  it('cantidad de piezas multiplica el volumétrico', () => {
    const one = computePieceWeights(piece({ pieces: 1 }), {})
    const three = computePieceWeights(piece({ pieces: 3 }), {})
    expect(three.dimWeightLbs).toBeCloseTo(one.dimWeightLbs * 3, 6)
  })
})

describe('sumField / pieceTotals', () => {
  const pieces = [
    { pieces: 2, dimWeightLbs: 10, scaleWeightLbs: 12, chargeableLbs: 12, chargeableKg: 5.4 },
    { pieces: 1, dimWeightLbs: 0, scaleWeightLbs: 8, chargeableLbs: 8, chargeableKg: 3.6 },
  ]

  it('sumField ignora los valores ausentes y no numéricos', () => {
    expect(sumField(pieces, 'chargeableLbs')).toBe(20)
    expect(sumField([{ chargeableLbs: null }, {}], 'chargeableLbs')).toBe(0)
    expect(sumField([], 'chargeableLbs')).toBe(0)
  })

  it('pieceTotals cuenta piezas por cantidad y suma los pesos', () => {
    const t = pieceTotals(pieces)
    expect(t.pieces).toBe(3)
    expect(t.chargeableLbs).toBe(20)
    expect(t.chargeableKg).toBeCloseTo(9, 6)
    expect(t.scaleWeightLbs).toBe(20)
  })

  it('pieceTotals con lista vacía devuelve ceros', () => {
    const t = pieceTotals([])
    expect(t.pieces).toBe(0)
    expect(t.chargeableLbs).toBe(0)
  })
})
