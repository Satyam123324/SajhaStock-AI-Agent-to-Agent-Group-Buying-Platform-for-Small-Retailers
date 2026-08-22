import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { Loader, Empty, SectionTitle, Chip } from '../components/ui'
import { timeAgo } from '../utils/format'

const ICON = {
  POOL_UPDATE: '🤝',
  PAYMENT_REMINDER: '💳',
  DELIVERY_ALERT: '🚚',
  TRUST_SCORE_CHANGE: '⭐',
  WHOLESALER_DEAL: '🏆',
}

export default function Notifications() {
  const [items, setItems] = useState(null)
  const [error, setError] = useState(null)

  const load = () => api.notifications().then(setItems).catch((e) => setError(e.message))
  useEffect(() => { load() }, [])

  const markAll = async () => { await api.markAllRead(); load() }
  const markOne = async (id) => { await api.markRead(id); load() }

  if (error) return <Empty title="Couldn't load alerts" hint={error} icon="⚠️" />
  if (!items) return <Loader />

  return (
    <div className="space-y-4">
      <SectionTitle right={<button onClick={markAll} className="text-sm font-semibold text-brand-600">Mark all read</button>}>
        Alerts
      </SectionTitle>
      {items.length === 0 ? (
        <Empty title="No alerts yet" hint="Pool, payment and delivery updates will appear here." icon="🔔" />
      ) : (
        <div className="space-y-2">
          {items.map((n) => (
            <div key={n.id} onClick={() => !n.read && markOne(n.id)}
              className={`card flex items-start gap-3 ${n.read ? 'opacity-70' : 'ring-brand-200'}`}>
              <div className="text-2xl">{ICON[n.type] || '🔔'}</div>
              <div className="flex-1">
                <div className="text-sm text-slate-700">{n.message}</div>
                <div className="mt-1 flex items-center gap-2 text-xs text-slate-400">
                  <Chip className="bg-slate-100 text-slate-500">via {n.channel}</Chip>
                  {timeAgo(n.createdAt)}
                  {n.link && <Link to={`/app${n.link}`.replace('/app/app', '/app')} className="font-semibold text-brand-600">Open →</Link>}
                </div>
              </div>
              {!n.read && <span className="mt-1 h-2 w-2 rounded-full bg-accent-500" />}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
