// Placeholder photos (public/photos, from Unsplash) for dorms that have no photo of their own.
const EXTERIORS = 8
const INTERIORS = 6

const index = (id, count) => (Math.abs(Number(id) || 0) % count) + 1

export const dormPhoto = (dorm) => dorm?.imageUrl || `/photos/exterior-${index(dorm?.dormId, EXTERIORS)}.jpg`

export const roomPhotos = (dormId, count = 3) =>
  Array.from({ length: count }, (_, offset) => `/photos/interior-${index(Number(dormId) + offset, INTERIORS)}.jpg`)

// Prices are shown in Philippine pesos. Change CURRENCY here to switch the whole app.
const CURRENCY = '₱'

export function formatPrice(value, { compact = false } = {}) {
  if (value === null || value === undefined || value === '') return 'Price on request'
  const amount = Number(value)
  if (!Number.isFinite(amount)) return 'Price on request'
  if (compact && amount >= 1000) {
    const thousands = amount / 1000
    return `${CURRENCY}${thousands % 1 === 0 ? thousands : thousands.toFixed(1)}k`
  }
  return `${CURRENCY}${amount.toLocaleString(undefined, { maximumFractionDigits: 2 })}`
}

export const NOISE_LABELS = { SILENT: 'Silent', QUIET: 'Quiet', MODERATE: 'Moderate', LOUD: 'Lively' }
export const NOISE_ICONS = { SILENT: 'mute', QUIET: 'moon', MODERATE: 'volume', LOUD: 'loud' }

export const noiseLabel = (level) => NOISE_LABELS[level?.toUpperCase?.()] ?? level ?? 'Not listed'
