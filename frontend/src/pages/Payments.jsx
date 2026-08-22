import { useEffect, useState } from 'react'
import { api } from '../api/client'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/Toast'
import { Loader, Empty, StatusChip, SectionTitle, Chip } from '../components/ui'
import { inr, num, dateTime } from '../utils/format'

// Loads the Razorpay checkout script once (used only in live mode).
function loadRazorpay() {
  return new Promise((resolve) => {
    if (window.Razorpay) return resolve(true)
    const s = document.createElement('script')
    s.src = 'https://checkout.razorpay.com/v1/checkout.js'
    s.onload = () => resolve(true)
    s.onerror = () => resolve(false)
    document.body.appendChild(s)
  })
}

export default function Payments() {
  const { user } = useAuth()
  const toast = useToast()
  const [bills, setBills] = useState(null)
  const [payments, setPayments] = useState([])
  const [error, setError] = useState(null)
  const [payingId, setPayingId] = useState(null)

  const load = async () => {
    try {
      const [pools, myPayments] = await Promise.all([api.pools(), api.myPayments()])
      setPayments(myPayments)
      // Collect this shop's invoice lines from invoiced pools.
      const invoiced = pools.filter(
        (p) => p.members.some((m) => m.shopId === user.shopId) &&
          ['INVOICED', 'COMPLETED'].includes(p.status)
      )
      const rows = []
      for (const pool of invoiced) {
        try {
          const inv = await api.invoiceForPool(pool.id)
          const line = inv.lines.find((l) => l.shopId === user.shopId)
          if (line) rows.push({ pool, invoice: inv, line })
        } catch { /* invoice may not exist yet */ }
      }
      setBills(rows)
    } catch (e) {
      setError(e.message)
    }
  }

  useEffect(() => { load() }, [])

  const pay = async (line) => {
    setPayingId(line.id)
    try {
      const session = await api.checkout(line.id)
      if (session.mock) {
        // Mock mode: no live gateway — simulate a successful UPI collect.
        toast.info('Mock UPI collect sent — auto-confirming (no live Razorpay keys configured)')
        await api.simulatePayment(session.paymentId)
        toast.success(`Paid ${inr(session.amount)} via UPI (mock)`)
        await load()
      } else {
        const ok = await loadRazorpay()
        if (!ok) return toast.error('Could not load Razorpay checkout')
        const rzp = new window.Razorpay({
          key: session.keyId,
          amount: session.amountPaise,
          currency: session.currency,
          name: 'SajhaStock',
          description: `${session.productName} — pooled order`,
          order_id: session.razorpayOrderId,
          prefill: { name: session.shopName },
          theme: { color: '#22733d' },
          handler: async (resp) => {
            try {
              await api.verifyPayment({
                razorpayOrderId: resp.razorpay_order_id,
                razorpayPaymentId: resp.razorpay_payment_id,
                razorpaySignature: resp.razorpay_signature,
              })
              toast.success('Payment successful!')
              await load()
            } catch (e) {
              toast.error(e.message)
            }
          },
        })
        rzp.open()
      }
    } catch (e) {
      toast.error(e.message)
    } finally {
      setPayingId(null)
    }
  }

  if (error) return <Empty title="Couldn't load payments" hint={error} icon="⚠️" />
  if (!bills) return <Loader />

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">Payments</h1>
        <p className="text-sm text-slate-500">Your share of each pooled invoice, collected over UPI.</p>
      </div>

      <SectionTitle>Bills to pay</SectionTitle>
      {bills.length === 0 ? (
        <Empty title="No pending bills" hint="When a pool you’re in gets confirmed, your split invoice appears here." icon="🧾" />
      ) : (
        <div className="grid gap-4 sm:grid-cols-2">
          {bills.map(({ pool, line }) => {
            const isPaid = line.payment?.status === 'PAID'
            return (
              <div key={line.id} className="card">
                {/* Pictorial, low-literacy-friendly summary */}
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-brand-50 text-2xl">📦</div>
                    <div>
                      <div className="font-bold text-slate-800">{pool.productName}</div>
                      <div className="text-xs text-slate-400">{num(line.quantity)} {pool.unit} · {inr(line.unitPrice)}/{pool.unit}</div>
                    </div>
                  </div>
                  {isPaid ? <Chip className="bg-emerald-100 text-emerald-700">Paid ✓</Chip> : <StatusChip status={line.payment?.status || 'PENDING'} />}
                </div>

                <div className="mt-4 flex items-end justify-between">
                  <div>
                    <div className="text-xs text-slate-400">You pay</div>
                    <div className="text-2xl font-extrabold text-slate-800">{inr(line.amount)}</div>
                    <div className="text-xs font-semibold text-brand-600">saved {inr(line.savings)} vs buying alone</div>
                  </div>
                  {isPaid ? (
                    <span className="text-sm text-slate-400">{dateTime(line.payment.paidAt)}</span>
                  ) : (
                    <button onClick={() => pay(line)} className="btn-primary" disabled={payingId === line.id}>
                      {payingId === line.id ? 'Processing…' : '💳 Pay via UPI'}
                    </button>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      )}

      <SectionTitle>Payment history</SectionTitle>
      {payments.length === 0 ? (
        <Empty title="No payments yet" icon="💳" />
      ) : (
        <div className="card overflow-x-auto p-0">
          <table className="w-full text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-400">
              <tr>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Razorpay order</th>
                <th className="px-4 py-3">Mode</th>
                <th className="px-4 py-3">Date</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {payments.map((p) => (
                <tr key={p.id}>
                  <td className="px-4 py-3 font-semibold">{inr(p.amount)}</td>
                  <td className="px-4 py-3"><StatusChip status={p.status} /></td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-500">{p.razorpayOrderId}</td>
                  <td className="px-4 py-3">{p.mock ? <Chip className="bg-slate-100 text-slate-500">mock</Chip> : <Chip className="bg-brand-100 text-brand-700">live</Chip>}</td>
                  <td className="px-4 py-3 text-slate-400">{dateTime(p.paidAt || p.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
