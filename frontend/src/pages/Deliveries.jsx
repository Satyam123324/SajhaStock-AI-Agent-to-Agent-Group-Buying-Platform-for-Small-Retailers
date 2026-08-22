import { useEffect, useState } from 'react'
import { api } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/Toast'
import { Loader, Empty, StatusChip, SectionTitle } from '../components/ui'
import { num, dateTime } from '../utils/format'

export default function Deliveries() {
  const { user } = useAuth()
  const toast = useToast()
  const isPartner = user?.role === 'DELIVERY_PARTNER'
  const canManage = ['ADMIN', 'WHOLESALER'].includes(user?.role)

  const [rows, setRows] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(null)

  const load = async () => {
    try {
      if (isPartner) {
        setRows((await api.myDeliveries()).map((d) => ({ delivery: d })))
        return
      }
      // Manager/shop view: confirmed pools + their delivery (if any).
      const pools = await api.pools()
      const relevant = pools.filter((p) => ['CONFIRMED', 'INVOICED', 'COMPLETED'].includes(p.status))
      const out = []
      for (const pool of relevant) {
        let delivery = null
        try { delivery = await api.deliveryForPool(pool.id) } catch { /* not scheduled yet */ }
        out.push({ pool, delivery })
      }
      setRows(out)
    } catch (e) {
      setError(e.message)
    }
  }
  useEffect(() => { load() }, [])

  const act = async (fn, ...args) => {
    setBusy(args.join('-'))
    try { await fn(...args); await load() }
    catch (e) { toast.error(e.message) }
    finally { setBusy(null) }
  }

  const schedule = (poolId) => act(async (id) => { await api.scheduleDelivery(id); toast.success('Delivery scheduled') }, poolId)
  const setStatus = (deliveryId, status) =>
    act(async (id, s) => {
      const proofRef = s === 'DELIVERED' ? `POD-${Date.now().toString().slice(-6)}` : undefined
      await api.updateDelivery(id, { status: s, proofRef })
      toast.success(`Marked ${s.replaceAll('_', ' ').toLowerCase()}`)
    }, deliveryId, status)

  if (error) return <Empty title="Couldn't load deliveries" hint={error} icon="⚠️" />
  if (!rows) return <Loader />

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">Deliveries</h1>
        <p className="text-sm text-slate-500">Consolidated delivery runs — one trip serves the whole pool.</p>
      </div>

      {rows.length === 0 ? (
        <Empty title="No deliveries" hint={isPartner ? 'No runs assigned to you yet.' : 'Confirm a pool to schedule its delivery.'} icon="🚚" />
      ) : (
        <div className="space-y-3">
          {rows.map(({ pool, delivery }, i) => (
            <div key={i} className="card flex flex-wrap items-center justify-between gap-3">
              <div>
                <div className="font-bold text-slate-800">
                  {pool?.productName || delivery?.productName} {pool && <span className="text-xs text-slate-400">· pool #{pool.id}</span>}
                </div>
                <div className="text-xs text-slate-400">
                  {delivery
                    ? <>Scheduled {dateTime(delivery.scheduledAt)}{delivery.partnerName ? ` · ${delivery.partnerName}` : ''}{delivery.proofRef ? ` · POD ${delivery.proofRef}` : ''}</>
                    : 'Not scheduled yet'}
                </div>
              </div>

              <div className="flex items-center gap-2">
                {delivery && <StatusChip status={delivery.status} />}
                {canManage && !delivery && (
                  <button onClick={() => schedule(pool.id)} className="btn-primary" disabled={busy === String(pool.id)}>
                    Schedule
                  </button>
                )}
                {(canManage || isPartner) && delivery && delivery.status !== 'DELIVERED' && (
                  <>
                    {delivery.status !== 'OUT_FOR_DELIVERY' && (
                      <button onClick={() => setStatus(delivery.id, 'OUT_FOR_DELIVERY')} className="btn-ghost" disabled={busy?.startsWith(String(delivery.id))}>
                        Out for delivery
                      </button>
                    )}
                    <button onClick={() => setStatus(delivery.id, 'DELIVERED')} className="btn-accent" disabled={busy?.startsWith(String(delivery.id))}>
                      Mark delivered
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {!isPartner && <SectionTitle><span className="text-xs text-slate-400">Managers can schedule and update runs; delivering a pool marks orders fulfilled and updates trust scores.</span></SectionTitle>}
    </div>
  )
}
