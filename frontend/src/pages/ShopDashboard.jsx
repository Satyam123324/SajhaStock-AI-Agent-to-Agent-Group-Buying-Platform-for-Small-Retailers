import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import { StatCard, TrustBadge, Loader, SectionTitle, StatusChip, Empty } from '../components/ui'
import { inr, num, dateTime } from '../utils/format'

export default function ShopDashboard() {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    api.shopDashboard().then(setData).catch((e) => setError(e.message))
  }, [])

  if (error) return <Empty title="Couldn't load dashboard" hint={error} icon="⚠️" />
  if (!data) return <Loader />

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-800">{data.shopName}</h1>
          <div className="mt-1 flex items-center gap-2 text-sm text-slate-500">
            Trust tier <TrustBadge tier={data.trustTier} label={data.tierLabel} />
          </div>
        </div>
        <Link to="/app/order" className="btn-primary">🎙️ New restock order</Link>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total savings" value={inr(data.totalSavings)} sub="vs buying alone" accent icon="💰" />
        <StatCard label="Active orders" value={num(data.activeOrders)} icon="📦" />
        <StatCard label="Pools joined" value={num(data.poolsJoined)} icon="🤝" />
        <StatCard label="Commitment limit" value={inr(data.commitmentLimit)} sub={`Trust score ${num(data.trustScore)}/100`} icon="⭐" />
      </div>

      <div>
        <SectionTitle right={<Link to="/app/pools" className="text-sm font-semibold text-brand-600">View pools →</Link>}>
          Recent orders
        </SectionTitle>
        {data.recentOrders.length === 0 ? (
          <Empty title="No orders yet" hint="Place your first restock order by voice or text." icon="🎙️" />
        ) : (
          <div className="card overflow-x-auto p-0">
            <table className="w-full text-sm">
              <thead className="bg-slate-50 text-left text-xs uppercase text-slate-400">
                <tr>
                  <th className="px-4 py-3">Product</th>
                  <th className="px-4 py-3">Qty</th>
                  <th className="px-4 py-3">Source</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Price</th>
                  <th className="px-4 py-3">Placed</th>
                  <th className="px-4 py-3"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.recentOrders.map((o) => (
                  <tr key={o.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-medium text-slate-700">{o.productName}</td>
                    <td className="px-4 py-3">{num(o.quantity)} {o.unit}</td>
                    <td className="px-4 py-3">{o.source === 'VOICE' ? '🎙️ Voice' : '⌨️ Text'}</td>
                    <td className="px-4 py-3"><StatusChip status={o.status} /></td>
                    <td className="px-4 py-3">{o.confirmedUnitPrice ? inr(o.confirmedUnitPrice) + '/' + o.unit : '—'}</td>
                    <td className="px-4 py-3 text-slate-400">{dateTime(o.createdAt)}</td>
                    <td className="px-4 py-3">
                      {o.poolId && <Link to={`/app/pools/${o.poolId}`} className="text-sm font-semibold text-brand-600">Pool →</Link>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}
