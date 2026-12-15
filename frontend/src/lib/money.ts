import Decimal from 'decimal.js'

// Los montos viajan como string ("50.00"). El backend es quien valida escala y reglas;
// aquí solo se usa Decimal para mostrar totales en vivo, nunca para decidir ni redondear.

/** Interpreta lo que escribió el usuario; null si no es un número positivo. */
export function parseAmount(value: string): Decimal | null {
  const text = value.trim()
  if (!/^\d+(\.\d+)?$/.test(text)) return null
  const d = new Decimal(text)
  return d.gt(0) ? d : null
}

export { Decimal }
