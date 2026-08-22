import { useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { api } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/Toast'
import { Loader, Empty, StatusChip, ProgressBar, TrustBadge, SectionTitle, Chip } from '../components/ui'
import { inr, num, pct, dateTime } from '../utils/format'

function TranscriptTurn({ turn }) {
  const isPool = turn.actor === 'POOL_AGENT'
  return (
    <div className={`flex ${isPool ? 'justify-start' : 'justify-end'}`}>
      <div className={`max-w-[80%] rounded-2xl px-4 py-3 text-sm shadow-sm ${
        isPool ? 'bg-brand-600 text-white' : 'bg-white text-slate-700 ring-1 ring-slate-200'
      }`}>
        <div className="mb-1 flex items-center gap-2 text-[11px] font-semibold uppercase tracking-wide opacity-80">
          {isPool ? '🛒 Pool agent' : '🏬 Wholesaler agent'} · Round {turn.roundNo}
        </div>
        <div>{turn.rationale}</div>
        <div className={`mt-1.5 text-xs font-bold ${isPool ? 'text-brand-100' : 'text-brand-700'}`}>
          {inr(turn.proposedUnitPrice)}/unit · {pct(turn.proposedDiscountPct)} off
        </div>
      </div>
    </div>
  )
}

export default function PoolDetail() {
  const { id } = useParams()
  const { user } = useAuth()
  const toast = useToast()
  const [pool, setPool] = useState(null)
  const [negs, setNegs] = useState([])
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const [active, setActive] = useState(0)

  const load = async () => {
    try {
      const [p, n] = await Promise.all([api.pool(id), api.negotiations(id)])
      setPool(p)
      setNegs(n)
    } catch (e) {
      setError(e.message)
    }
  }
  useEffect(() => { load() }, [id])

  const negotiate = async () => {
    setBusy(true)
    try {
      const res = await api.negotiate(id)
      toast.success(res.awardedWholesalerName
        ? `Deal awarded to ${res.awardedWholesalerName} at ${pct(res.discountPct)} off`
        : 'Negotiation ran — no deal this round')
      await load()
    } catch (e) {
      toast.error(e.message)
    } finally {
      setBusy(false)
    }
  }

  if (error) return <Empty title="Couldn't load pool" hint={error} icon="⚠️" />
  if (!pool) return <Loader />

  const canNegotiate = ['OPEN', 'THRESHOLD_MET'].includes(pool.status)
  const winner = negs.find((n) => n.wholesalerName === pool.awardedWholesalerName && n.status === 'ACCEPTED')
  const current = negs[active]

  return (
    <div className="space-y-6">
      <Link to="/app/pools" className="text-sm font-semibold text-brand-600">← All pools</Link>

      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-800">{pool.productName} pool</h1>
          <div className="mt-1 flex items-center gap-2 text-sm text-slate-500">
            <StatusChip status={pool.status} /> · {pool.memberCount} shops · closes {dateTime(pool.closesAt)}
          </div>
        </div>
        {canNegotiate && (
          <button onClick={negotiate} className="btn-accent" disabled={busy}>
            {busy ? 'Negotiating…' : '⚡ Run agent negotiation'}
          </button>
        )}
      </div>

      {/* progress + outcome */}
      <div className="grid gap-4 lg:grid-cols-3">
        <div className="card lg:col-span-2">
          <div className="mb-2 flex justify-between text-sm text-slate-500">
            <span>Pooled volume</span>
            <span>{num(pool.totalQuantity)} / {num(pool.discountThreshold)} {pool.unit} ({num(pool.progressPct)}%)</span>
          </div>
          <ProgressBar value={pool.progressPct} />
          <div className="mt-4 grid grid-cols-2 gap-4 sm:grid-cols-4">
            <div>
              <div className="text-xs text-slate-400">List price</div>
              <div className="font-bold text-slate-700">{pool.baseUnitPrice ? inr(pool.baseUnitPrice) : '—'}</div>
            </div>
            <div>
              <div className="text-xs text-slate-400">Agreed price</div>
              <div className="font-bold text-brand-700">{pool.agreedUnitPrice ? inr(pool.agreedUnitPrice) : '—'}</div>
            </div>
            <div>
              <div className="text-xs text-slate-400">Discount</div>
              <div className="font-bold text-brand-700">{pct(pool.discountPct)}</div>
            </div>
            <div>
              <div className="text-xs text-slate-400">Total saved</div>
              <div className="font-bold text-accent-600">{inr(pool.totalSavings)}</div>
            </div>
          </div>
          {pool.awardedWholesalerName && (
            <div className="mt-4 rounded-lg bg-brand-50 px-3 py-2 text-sm text-brand-700">
              🏆 Awarded to <b>{pool.awardedWholesalerName}</b>
            </div>
          )}
        </div>

        <div className="card">
          <div className="mb-2 text-sm font-semibold text-slate-600">Members</div>
          <div className="space-y-2">
            {pool.members.map((m) => (
              <div key={m.shopId} className="flex items-center justify-between text-sm">
                <span className="text-slate-700">{m.shopName}</span>
                <span className="flex items-center gap-2 text-slate-400">
                  {num(m.quantity)} {pool.unit}
                  <TrustBadge tier={m.trustTier} />
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* negotiation transcripts */}
      <div>
        <SectionTitle>Agent-to-agent negotiation</SectionTitle>
        {negs.length === 0 ? (
          <Empty title="No negotiation yet"
            hint={canNegotiate ? 'Run the negotiation to see competing wholesaler agents bid.' : 'This pool is still collecting orders.'}
            icon="💬" />
        ) : (
          <div className="card">
            {/* bid selector */}
            <div className="mb-4 flex flex-wrap gap-2">
              {negs.map((n, i) => (
                <button key={n.id} onClick={() => setActive(i)}
                  className={`rounded-lg px-3 py-2 text-left text-sm transition ${
                    i === active ? 'bg-brand-600 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                  }`}>
                  <div className="font-semibold">{n.wholesalerName}</div>
                  <div className="text-xs opacity-90">
                    {n.finalUnitPrice ? `${inr(n.finalUnitPrice)} · ${pct(n.finalDiscountPct)}` : 'no deal'}
                    {n.wholesalerName === pool.awardedWholesalerName && ' 🏆'}
                  </div>
                </button>
              ))}
            </div>

            {current && (
              <div className="space-y-3">
                <div className="flex items-center justify-between text-sm">
                  <span className="font-semibold text-slate-700">{current.wholesalerName}</span>
                  <Chip className={current.status === 'ACCEPTED' ? 'bg-brand-100 text-brand-700' : 'bg-rose-100 text-rose-700'}>
                    {current.status} · {current.rounds} rounds
                  </Chip>
                </div>
                <div className="flex flex-col gap-2">
                  {current.messages.map((m, i) => <TranscriptTurn key={i} turn={m} />)}
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      {/* invoice link */}
      {['INVOICED', 'CONFIRMED', 'COMPLETED'].includes(pool.status) && user?.role === 'SHOP_OWNER' && (
        <Link to="/app/payments" className="btn-primary">💳 Go to payments to pay your split</Link>
      )}
    </div>
  )
}
