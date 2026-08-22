import { statusColor, trustColor } from '../utils/format'

export function Chip({ children, className = '' }) {
  return <span className={`chip ${className}`}>{children}</span>
}

export function StatusChip({ status }) {
  return <Chip className={statusColor(status)}>{String(status).replaceAll('_', ' ')}</Chip>
}

export function TrustBadge({ tier, label }) {
  return <Chip className={trustColor(tier)}>{label || tier}</Chip>
}

export function StatCard({ label, value, sub, accent = false, icon }) {
  return (
    <div className={`card ${accent ? 'ring-brand-200' : ''}`}>
      <div className="flex items-start justify-between">
        <div>
          <div className="text-sm font-medium text-slate-500">{label}</div>
          <div className="mt-1 text-2xl font-extrabold text-slate-800">{value}</div>
          {sub && <div className="mt-1 text-xs text-slate-400">{sub}</div>}
        </div>
        {icon && <div className="text-2xl">{icon}</div>}
      </div>
    </div>
  )
}

export function ProgressBar({ value, className = '' }) {
  const v = Math.max(0, Math.min(100, value || 0))
  return (
    <div className={`h-2.5 w-full overflow-hidden rounded-full bg-slate-100 ${className}`}>
      <div
        className="h-full rounded-full bg-gradient-to-r from-brand-400 to-brand-600 transition-all"
        style={{ width: `${v}%` }}
      />
    </div>
  )
}

export function Loader({ label = 'Loading…' }) {
  return (
    <div className="flex items-center justify-center gap-3 py-16 text-slate-400">
      <span className="h-5 w-5 animate-spin rounded-full border-2 border-slate-300 border-t-brand-500" />
      {label}
    </div>
  )
}

export function Empty({ title = 'Nothing here yet', hint, icon = '📭' }) {
  return (
    <div className="card flex flex-col items-center gap-2 py-14 text-center">
      <div className="text-4xl">{icon}</div>
      <div className="font-semibold text-slate-600">{title}</div>
      {hint && <div className="max-w-sm text-sm text-slate-400">{hint}</div>}
    </div>
  )
}

export function SectionTitle({ children, right }) {
  return (
    <div className="mb-3 flex items-center justify-between">
      <h2 className="text-lg font-bold text-slate-800">{children}</h2>
      {right}
    </div>
  )
}
