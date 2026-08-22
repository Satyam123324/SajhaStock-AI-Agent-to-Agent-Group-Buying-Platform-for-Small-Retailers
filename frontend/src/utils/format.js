export const inr = (n) =>
  n == null
    ? '—'
    : new Intl.NumberFormat('en-IN', {
        style: 'currency',
        currency: 'INR',
        maximumFractionDigits: 2,
      }).format(n)

export const pct = (fraction, digits = 1) =>
  fraction == null ? '—' : `${(fraction * 100).toFixed(digits)}%`

export const num = (n, digits = 0) =>
  n == null ? '—' : Number(n).toLocaleString('en-IN', { maximumFractionDigits: digits })

export const dateTime = (iso) =>
  iso ? new Date(iso).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' }) : '—'

export const date = (iso) =>
  iso ? new Date(iso).toLocaleDateString('en-IN', { dateStyle: 'medium' }) : '—'

export const timeAgo = (iso) => {
  if (!iso) return ''
  const s = Math.floor((Date.now() - new Date(iso).getTime()) / 1000)
  if (s < 60) return 'just now'
  if (s < 3600) return `${Math.floor(s / 60)}m ago`
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`
  return `${Math.floor(s / 86400)}d ago`
}

// Status → tailwind chip classes
export const statusColor = (status) => {
  const map = {
    OPEN: 'bg-sky-100 text-sky-700',
    THRESHOLD_MET: 'bg-amber-100 text-amber-700',
    NEGOTIATING: 'bg-violet-100 text-violet-700',
    CONFIRMED: 'bg-brand-100 text-brand-700',
    INVOICED: 'bg-indigo-100 text-indigo-700',
    COMPLETED: 'bg-emerald-100 text-emerald-700',
    EXPIRED: 'bg-slate-100 text-slate-500',
    CANCELLED: 'bg-rose-100 text-rose-700',
    PAID: 'bg-emerald-100 text-emerald-700',
    PENDING: 'bg-amber-100 text-amber-700',
    PENDING_POOL: 'bg-sky-100 text-sky-700',
    POOLED: 'bg-sky-100 text-sky-700',
    FULFILLED: 'bg-emerald-100 text-emerald-700',
    OUT_FOR_DELIVERY: 'bg-violet-100 text-violet-700',
    CREATED: 'bg-slate-100 text-slate-600',
    FAILED: 'bg-rose-100 text-rose-700',
  }
  return map[status] || 'bg-slate-100 text-slate-600'
}

export const trustColor = (tier) => {
  const map = {
    TRUSTED: 'bg-emerald-100 text-emerald-700',
    RELIABLE: 'bg-brand-100 text-brand-700',
    PROBATION: 'bg-amber-100 text-amber-700',
    FLAGGED: 'bg-rose-100 text-rose-700',
  }
  return map[tier] || 'bg-slate-100 text-slate-600'
}
