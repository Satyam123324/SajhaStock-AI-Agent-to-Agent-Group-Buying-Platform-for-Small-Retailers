import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { useToast } from '../components/Toast'

const ROLES = [
  { value: 'SHOP_OWNER', label: 'Shop owner', icon: '🏪' },
  { value: 'WHOLESALER', label: 'Wholesaler', icon: '🏬' },
]

export default function Register() {
  const { register } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [busy, setBusy] = useState(false)
  const [form, setForm] = useState({
    role: 'SHOP_OWNER',
    fullName: '',
    email: '',
    phone: '',
    password: '',
    shopName: '',
    businessName: '',
    city: 'Jaipur',
    interests: 'Staples,FMCG',
    latitude: 26.9124,
    longitude: 75.7873,
  })

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const useMyLocation = () => {
    if (!navigator.geolocation) return toast.error('Geolocation not available')
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setForm((f) => ({ ...f, latitude: pos.coords.latitude, longitude: pos.coords.longitude }))
        toast.success('Location captured')
      },
      () => toast.error('Could not get location')
    )
  }

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    try {
      await register({
        ...form,
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
      })
      toast.success('Account created!')
      navigate('/app')
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  const isShop = form.role === 'SHOP_OWNER'

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 px-4 py-10">
      <div className="w-full max-w-lg">
        <Link to="/" className="mb-6 flex items-center justify-center gap-2 text-xl font-extrabold text-brand-700">
          <span className="text-2xl">🛒</span> SajhaStock
        </Link>
        <form onSubmit={submit} className="card space-y-4">
          <h1 className="text-xl font-bold text-slate-800">Create your account</h1>

          <div className="grid grid-cols-2 gap-3">
            {ROLES.map((r) => (
              <button
                type="button"
                key={r.value}
                onClick={() => setForm({ ...form, role: r.value })}
                className={`rounded-xl border-2 p-3 text-left transition ${
                  form.role === r.value ? 'border-brand-500 bg-brand-50' : 'border-slate-200'
                }`}
              >
                <div className="text-2xl">{r.icon}</div>
                <div className="mt-1 font-semibold text-slate-700">{r.label}</div>
              </button>
            ))}
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="label">Full name</label>
              <input className="input" required value={form.fullName} onChange={set('fullName')} />
            </div>
            <div>
              <label className="label">Phone</label>
              <input className="input" value={form.phone} onChange={set('phone')} placeholder="+91…" />
            </div>
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="label">Email</label>
              <input className="input" type="email" required value={form.email} onChange={set('email')} />
            </div>
            <div>
              <label className="label">Password</label>
              <input className="input" type="password" required minLength={6} value={form.password} onChange={set('password')} />
            </div>
          </div>

          {isShop ? (
            <div>
              <label className="label">Shop name</label>
              <input className="input" required value={form.shopName} onChange={set('shopName')} placeholder="e.g. Anand Kirana Store" />
            </div>
          ) : (
            <div>
              <label className="label">Business name</label>
              <input className="input" required value={form.businessName} onChange={set('businessName')} placeholder="e.g. Mahalaxmi Distributors" />
            </div>
          )}

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="label">City</label>
              <input className="input" value={form.city} onChange={set('city')} />
            </div>
            {isShop && (
              <div>
                <label className="label">Interests (comma-separated)</label>
                <input className="input" value={form.interests} onChange={set('interests')} />
              </div>
            )}
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Latitude</label>
              <input className="input" value={form.latitude} onChange={set('latitude')} />
            </div>
            <div>
              <label className="label">Longitude</label>
              <input className="input" value={form.longitude} onChange={set('longitude')} />
            </div>
          </div>
          <button type="button" onClick={useMyLocation} className="text-sm font-semibold text-brand-600">
            📍 Use my current location
          </button>

          <button className="btn-primary w-full" disabled={busy}>
            {busy ? 'Creating…' : 'Create account'}
          </button>
          <div className="text-center text-sm text-slate-500">
            Already have an account? <Link to="/login" className="font-semibold text-brand-600">Log in</Link>
          </div>
        </form>
      </div>
    </div>
  )
}
