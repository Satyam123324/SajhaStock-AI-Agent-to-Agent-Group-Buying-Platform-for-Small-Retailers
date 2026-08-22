import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { Loader, Empty, StatusChip, ProgressBar, SectionTitle } from '../components/ui'
import { inr, num, pct, timeAgo } from '../utils/format'

export default function Pools() {
  const [pools, setPools] = useState(null)
  const [error, setError] = useState(null)

  const load = () => api.pools().then(setPools).catch((e) => setError(e.message))
  useEffect(() => {
    load()
    const t = setInterval(load, 10000)
    return () => clearInterval(t)
  }, [])

  if (error) return <Empty title="Couldn't load pools" hint={error} icon="⚠️" />
  if (!pools) return <Loader />

  return (
    <div className="space-y-4">
      <SectionTitle right={<span className="text-xs text-slate-400">auto-refreshing</span>}>
        Order pools
      </SectionTitle>
      {pools.length === 0 ? (
        <Empty title="No pools yet" hint="Place an order to start or join a pool." icon="🤝" />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {pools.map((p) => (
            <Link key={p.id} to={`/app/pools/${p.id}`} className="card block transition hover:shadow-soft">
              <div className="flex items-start justify-between">
                <div>
                  <div className="text-lg font-bold text-slate-800">{p.productName}</div>
                  <div className="text-xs text-slate-400">
                    {p.memberCount} shop(s) · {timeAgo(p.createdAt)}
                  </div>
                </div>
                <StatusChip status={p.status} />
              </div>

              <div className="mt-4">
                <div className="mb-1 flex justify-between text-xs text-slate-500">
                  <span>{num(p.totalQuantity)} / {num(p.discountThreshold)} {p.unit}</span>
                  <span>{num(p.progressPct)}%</span>
                </div>
                <ProgressBar value={p.progressPct} />
              </div>

              {p.agreedUnitPrice ? (
                <div className="mt-4 flex items-center justify-between rounded-lg bg-brand-50 px-3 py-2 text-sm">
                  <span className="font-semibold text-brand-700">
                    {pct(p.discountPct)} off · {inr(p.agreedUnitPrice)}/{p.unit}
                  </span>
                  <span className="text-brand-600">Saved {inr(p.totalSavings)}</span>
                </div>
              ) : (
                <div className="mt-4 text-sm text-slate-400">Collecting orders to unlock a bulk discount…</div>
              )}
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
