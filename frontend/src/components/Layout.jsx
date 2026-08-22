import { useEffect, useState } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { api } from '../api/client'

const NAV = {
  SHOP_OWNER: [
    { to: '/app', label: 'Dashboard', icon: '🏠', end: true },
    { to: '/app/order', label: 'New Order', icon: '🎙️' },
    { to: '/app/pools', label: 'Pools', icon: '🤝' },
    { to: '/app/payments', label: 'Payments', icon: '💳' },
    { to: '/app/trust', label: 'Trust Score', icon: '⭐' },
    { to: '/app/notifications', label: 'Alerts', icon: '🔔' },
  ],
  WHOLESALER: [
    { to: '/app', label: 'Overview', icon: '📊', end: true },
    { to: '/app/pools', label: 'Pools', icon: '🤝' },
    { to: '/app/wholesalers', label: 'Directory', icon: '🏬' },
    { to: '/app/notifications', label: 'Alerts', icon: '🔔' },
  ],
  DELIVERY_PARTNER: [
    { to: '/app', label: 'Deliveries', icon: '🚚', end: true },
    { to: '/app/notifications', label: 'Alerts', icon: '🔔' },
  ],
  ADMIN: [
    { to: '/app', label: 'Analytics', icon: '📊', end: true },
    { to: '/app/pools', label: 'Pools', icon: '🤝' },
    { to: '/app/wholesalers', label: 'Wholesalers', icon: '🏬' },
    { to: '/app/notifications', label: 'Alerts', icon: '🔔' },
  ],
}

export default function Layout({ children }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [unread, setUnread] = useState(0)
  const [open, setOpen] = useState(false)
  const nav = NAV[user?.role] || []

  useEffect(() => {
    let alive = true
    const load = () => api.unreadCount().then((r) => alive && setUnread(r.count)).catch(() => {})
    load()
    const t = setInterval(load, 15000)
    return () => {
      alive = false
      clearInterval(t)
    }
  }, [])

  const roleLabel = {
    SHOP_OWNER: 'Shop Owner',
    WHOLESALER: 'Wholesaler',
    DELIVERY_PARTNER: 'Delivery Partner',
    ADMIN: 'Administrator',
  }[user?.role]

  return (
    <div className="flex min-h-screen bg-slate-50">
      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-40 w-64 transform bg-brand-800 text-brand-50 transition-transform lg:static lg:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex items-center gap-2 px-5 py-5">
          <span className="text-2xl">🛒</span>
          <div>
            <div className="text-lg font-extrabold leading-none">SajhaStock</div>
            <div className="text-[11px] text-brand-200">Group buying, smarter</div>
          </div>
        </div>
        <nav className="mt-2 flex flex-col gap-1 px-3">
          {nav.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              onClick={() => setOpen(false)}
              className={({ isActive }) =>
                `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
                  isActive ? 'bg-brand-600 text-white' : 'text-brand-100 hover:bg-brand-700'
                }`
              }
            >
              <span>{item.icon}</span>
              <span>{item.label}</span>
              {item.label === 'Alerts' && unread > 0 && (
                <span className="ml-auto rounded-full bg-accent-500 px-1.5 text-[11px] font-bold text-white">
                  {unread}
                </span>
              )}
            </NavLink>
          ))}
        </nav>
        <div className="absolute bottom-0 w-full px-3 pb-4">
          <button onClick={() => { logout(); navigate('/login') }} className="w-full rounded-lg px-3 py-2 text-left text-sm text-brand-100 hover:bg-brand-700">
            ↩︎ Sign out
          </button>
        </div>
      </aside>

      {open && <div className="fixed inset-0 z-30 bg-black/30 lg:hidden" onClick={() => setOpen(false)} />}

      {/* Main */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex items-center justify-between border-b border-slate-200 bg-white/80 px-5 py-3 backdrop-blur">
          <button className="lg:hidden" onClick={() => setOpen(true)}>☰</button>
          <div className="hidden text-sm text-slate-400 lg:block">
            AI agent-to-agent group buying for small retailers
          </div>
          <div className="flex items-center gap-3">
            <NavLink to="/app/notifications" className="relative text-xl">
              🔔
              {unread > 0 && (
                <span className="absolute -right-1 -top-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-accent-500 px-1 text-[10px] font-bold text-white">
                  {unread}
                </span>
              )}
            </NavLink>
            <div className="flex items-center gap-2">
              <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-100 font-bold text-brand-700">
                {user?.fullName?.[0]?.toUpperCase()}
              </div>
              <div className="hidden sm:block">
                <div className="text-sm font-semibold leading-none text-slate-700">{user?.fullName}</div>
                <div className="text-[11px] text-slate-400">{roleLabel}</div>
              </div>
            </div>
          </div>
        </header>

        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 sm:px-6">{children}</main>
      </div>
    </div>
  )
}
