import { useEffect, useState } from 'react'
import { Bar, Doughnut } from 'react-chartjs-2'
import {
  Chart as ChartJS, ArcElement, BarElement, CategoryScale, LinearScale, Tooltip, Legend,
} from 'chart.js'
import { api } from '../api/client'
import { Loader, Empty, StatCard, SectionTitle } from '../components/ui'
import { inr, num, pct } from '../utils/format'

ChartJS.register(ArcElement, BarElement, CategoryScale, LinearScale, Tooltip, Legend)

const TIER_COLORS = { TRUSTED: '#22733d', RELIABLE: '#4ea968', PROBATION: '#ef8f22', FLAGGED: '#e11d48' }

export default function AnalyticsDashboard() {
  const [a, setA] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => { api.platformAnalytics().then(setA).catch((e) => setError(e.message)) }, [])

  if (error) return <Empty title="Couldn't load analytics" hint={error} icon="⚠️" />
  if (!a) return <Loader />

  const savingsEntries = Object.entries(a.savingsByProduct || {})
  const trustEntries = Object.entries(a.trustDistribution || {})

  const savingsData = {
    labels: savingsEntries.map(([k]) => k),
    datasets: [{
      label: 'Savings (₹)',
      data: savingsEntries.map(([, v]) => v),
      backgroundColor: '#2f8f4e',
      borderRadius: 6,
    }],
  }

  const trustData = {
    labels: trustEntries.map(([k]) => k),
    datasets: [{
      data: trustEntries.map(([, v]) => v),
      backgroundColor: trustEntries.map(([k]) => TIER_COLORS[k] || '#94a3b8'),
      borderWidth: 0,
    }],
  }

  const regionData = {
    labels: a.regionalDemand.map((r) => r.city),
    datasets: [{
      label: 'Orders',
      data: a.regionalDemand.map((r) => r.orderCount),
      backgroundColor: '#ef8f22',
      borderRadius: 6,
    }],
  }

  const opts = { plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true } } }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">Platform analytics</h1>
        <p className="text-sm text-slate-500">Pooling, savings and reliability across SajhaStock.</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Total savings unlocked" value={inr(a.totalSavings)} accent icon="💰" />
        <StatCard label="Pool formation rate" value={pct(a.poolFormationRate)} sub={`${num(a.totalPools)} pools`} icon="🤝" />
        <StatCard label="Avg discount / pool" value={pct(a.avgDiscountPct)} icon="📉" />
        <StatCard label="Wholesaler participation" value={pct(a.wholesalerParticipationRate)} sub={`${num(a.totalWholesalers)} wholesalers`} icon="🏬" />
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard label="Shops" value={num(a.totalShops)} icon="🏪" />
        <StatCard label="Orders" value={num(a.totalOrders)} icon="📦" />
        <StatCard label="Wholesalers" value={num(a.totalWholesalers)} icon="🏬" />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <div className="card">
          <SectionTitle>Savings by product</SectionTitle>
          {savingsEntries.length ? <Bar data={savingsData} options={opts} /> : <Empty title="No savings yet" icon="📊" />}
        </div>
        <div className="card">
          <SectionTitle>Trust score distribution</SectionTitle>
          {trustEntries.length ? (
            <div className="mx-auto max-w-xs"><Doughnut data={trustData} /></div>
          ) : <Empty title="No shops yet" icon="📊" />}
        </div>
      </div>

      <div className="card">
        <SectionTitle>Regional demand</SectionTitle>
        {a.regionalDemand.length ? <Bar data={regionData} options={opts} /> : <Empty title="No demand yet" icon="🗺️" />}
      </div>
    </div>
  )
}
