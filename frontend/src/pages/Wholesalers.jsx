import { useEffect, useState } from 'react'
import { api } from '../api/client'
import { Loader, Empty, SectionTitle, Chip } from '../components/ui'
import { inr, pct, num } from '../utils/format'

export default function Wholesalers() {
  const [ws, setWs] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => { api.wholesalers().then(setWs).catch((e) => setError(e.message)) }, [])

  if (error) return <Empty title="Couldn't load wholesalers" hint={error} icon="⚠️" />
  if (!ws) return <Loader />

  const persona = (a) => (a >= 0.6 ? 'Firm negotiator' : a <= 0.35 ? 'Eager for volume' : 'Balanced')

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">Wholesaler directory</h1>
        <p className="text-sm text-slate-500">Competing supplier agents and their bulk offerings.</p>
      </div>
      <div className="grid gap-4 sm:grid-cols-2">
        {ws.map((w) => (
          <div key={w.id} className="card">
            <div className="flex items-start justify-between">
              <div>
                <div className="text-lg font-bold text-slate-800">{w.name}</div>
                <div className="text-xs text-slate-400">{w.city} · ⭐ {num(w.rating, 1)} · serves {num(w.serviceRadiusKm)}km</div>
              </div>
              <Chip className="bg-slate-100 text-slate-600">{persona(w.aggressiveness)}</Chip>
            </div>
            <SectionTitle>
              <span className="text-sm font-semibold text-slate-500">Catalog</span>
            </SectionTitle>
            <div className="space-y-1.5">
              {w.catalog.length === 0 && <div className="text-sm text-slate-400">No offerings listed.</div>}
              {w.catalog.map((c) => (
                <div key={c.id} className="flex items-center justify-between text-sm">
                  <span className="text-slate-700">{c.productName}</span>
                  <span className="text-slate-500">
                    {inr(c.basePricePerUnit)}/{c.unit} · up to {pct(c.maxDiscountPct, 0)} off
                  </span>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  )
}
