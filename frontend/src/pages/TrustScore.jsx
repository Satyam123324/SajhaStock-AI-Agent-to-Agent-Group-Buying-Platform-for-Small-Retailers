import { useEffect, useState } from 'react'
import { api } from '../api/client'
import { Loader, Empty, TrustBadge, StatCard, SectionTitle } from '../components/ui'
import { inr, num, dateTime } from '../utils/format'

function Gauge({ score }) {
  const angle = (Math.min(100, Math.max(0, score)) / 100) * 180
  const color = score >= 75 ? '#22733d' : score >= 55 ? '#4ea968' : score >= 20 ? '#ef8f22' : '#e11d48'
  return (
    <div className="relative flex flex-col items-center">
      <svg viewBox="0 0 200 110" className="w-56">
        <path d="M10,100 A90,90 0 0,1 190,100" fill="none" stroke="#e2e8f0" strokeWidth="16" strokeLinecap="round" />
        <path
          d="M10,100 A90,90 0 0,1 190,100" fill="none" stroke={color} strokeWidth="16" strokeLinecap="round"
          strokeDasharray={`${(angle / 180) * 283} 283`}
        />
      </svg>
      <div className="-mt-10 text-center">
        <div className="text-4xl font-extrabold text-slate-800">{num(score)}</div>
        <div className="text-xs text-slate-400">out of 100</div>
      </div>
    </div>
  )
}

export default function TrustScore() {
  const [t, setT] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => { api.myTrust().then(setT).catch((e) => setError(e.message)) }, [])

  if (error) return <Empty title="Couldn't load trust score" hint={error} icon="⚠️" />
  if (!t) return <Loader />

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">Trust score</h1>
        <p className="text-sm text-slate-500">Fulfilment-based reliability — no credit history needed.</p>
      </div>

      <div className="grid gap-4 lg:grid-cols-3">
        <div className="card flex flex-col items-center justify-center">
          <Gauge score={t.trustScore} />
          <div className="mt-2"><TrustBadge tier={t.trustTier} label={t.tierLabel} /></div>
        </div>
        <div className="grid gap-4 lg:col-span-2 sm:grid-cols-2">
          <StatCard label="Commitment limit" value={inr(t.commitmentLimit)} sub={`×${t.commitmentMultiplier} tier multiplier`} accent icon="🎯" />
          <StatCard label="Orders fulfilled" value={num(t.fulfilledOrders)} icon="✅" />
          <StatCard label="Defaults" value={num(t.defaultedOrders)} icon="⚠️" />
          <StatCard label="Open disputes" value={num(t.disputes)} icon="⚖️" />
        </div>
      </div>

      <div className="rounded-xl bg-slate-50 p-4 text-sm text-slate-600">
        <b>How it works:</b> paying your split and taking delivery on time raises your score; defaults
        and disputes lower it. Your tier sets how much you can commit to a pool — new shops start on
        probation and earn higher limits as they build a reliable history.
      </div>

      <div>
        <SectionTitle>Score history</SectionTitle>
        {t.history.length === 0 ? (
          <Empty title="No history yet" icon="🕓" />
        ) : (
          <div className="card">
            <ol className="relative space-y-4 border-l-2 border-slate-100 pl-5">
              {t.history.map((h, i) => (
                <li key={i} className="relative">
                  <span className={`absolute -left-[27px] top-1 h-3 w-3 rounded-full ${h.delta >= 0 ? 'bg-brand-500' : 'bg-rose-500'}`} />
                  <div className="flex items-center justify-between">
                    <span className="text-sm text-slate-700">{h.reason}</span>
                    <span className={`text-sm font-bold ${h.delta >= 0 ? 'text-brand-600' : 'text-rose-600'}`}>
                      {h.delta >= 0 ? '+' : ''}{num(h.delta, 1)} → {num(h.newScore, 1)}
                    </span>
                  </div>
                  <div className="text-xs text-slate-400">{dateTime(h.createdAt)}</div>
                </li>
              ))}
            </ol>
          </div>
        )}
      </div>
    </div>
  )
}
