import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/Toast'

export default function Login() {
  const { login } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '' })
  const [busy, setBusy] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    try {
      await login(form)
      toast.success('Welcome back!')
      navigate('/app')
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  const quick = (email, password) => setForm({ email, password })

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4">
      <div className="w-full max-w-md">
        <Link to="/" className="mb-6 flex items-center justify-center gap-2 text-xl font-extrabold text-brand-700">
          <span className="text-2xl">🛒</span> SajhaStock
        </Link>
        <form onSubmit={submit} className="card space-y-4">
          <div>
            <h1 className="text-xl font-bold text-slate-800">Log in</h1>
            <p className="text-sm text-slate-500">Access your shop, pools and payments.</p>
          </div>
          <div>
            <label className="label">Email</label>
            <input className="input" type="email" required value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="you@shop.in" />
          </div>
          <div>
            <label className="label">Password</label>
            <input className="input" type="password" required value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })} placeholder="••••••" />
          </div>
          <button className="btn-primary w-full" disabled={busy}>
            {busy ? 'Signing in…' : 'Log in'}
          </button>
          <div className="text-center text-sm text-slate-500">
            New here? <Link to="/register" className="font-semibold text-brand-600">Create an account</Link>
          </div>

          <div className="rounded-lg bg-slate-50 p-3 text-xs text-slate-500">
            <div className="mb-1 font-semibold text-slate-600">Quick demo logins</div>
            <div className="flex flex-wrap gap-2">
              <button type="button" onClick={() => quick('anand@sajhastock.in', 'shop123')} className="chip bg-brand-100 text-brand-700">Shop</button>
              <button type="button" onClick={() => quick('mahalaxmi@sajhastock.in', 'whole123')} className="chip bg-accent-500 text-white">Wholesaler</button>
              <button type="button" onClick={() => quick('admin@sajhastock.in', 'admin123')} className="chip bg-slate-700 text-white">Admin</button>
              <button type="button" onClick={() => quick('delivery@sajhastock.in', 'delivery123')} className="chip bg-violet-500 text-white">Delivery</button>
            </div>
          </div>
        </form>
      </div>
    </div>
  )
}
