import { Link } from 'react-router-dom'

const FEATURES = [
  { icon: '🎙️', title: 'Voice & text order intake', desc: 'Shopkeepers restock in their own words — "50kg cheeni aur 20L tel" — parsed into structured orders.' },
  { icon: '🤝', title: 'Agent-to-agent pooling', desc: 'Nearby shops’ orders pool automatically until the volume unlocks wholesale pricing.' },
  { icon: '💬', title: 'Automated negotiation', desc: 'A buying agent negotiates live with competing wholesaler agents and awards the best deal.' },
  { icon: '⭐', title: 'Fulfilment-based trust', desc: 'Reliability scoring replaces credit history, setting fair commitment limits per shop.' },
  { icon: '💳', title: 'UPI split payments', desc: 'One pooled invoice, split per shop, collected over UPI via Razorpay.' },
  { icon: '🚚', title: 'Consolidated delivery', desc: 'A single delivery run serves the whole pool, with proof-of-delivery capture.' },
]

const DEMO = [
  ['Shop owner', 'anand@sajhastock.in', 'shop123'],
  ['Wholesaler', 'mahalaxmi@sajhastock.in', 'whole123'],
  ['Admin', 'admin@sajhastock.in', 'admin123'],
  ['Delivery', 'delivery@sajhastock.in', 'delivery123'],
]

export default function Landing() {
  return (
    <div className="min-h-screen bg-gradient-to-b from-brand-800 via-brand-800 to-brand-900 text-white">
      <header className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
        <div className="flex items-center gap-2 text-xl font-extrabold">
          <span className="text-2xl">🛒</span> SajhaStock
        </div>
        <div className="flex items-center gap-3">
          <Link to="/login" className="text-sm font-semibold text-brand-100 hover:text-white">Log in</Link>
          <Link to="/register" className="btn-accent">Get started</Link>
        </div>
      </header>

      <section className="mx-auto max-w-6xl px-6 pb-8 pt-10 text-center">
        <span className="chip bg-brand-600 text-brand-50">AI agent-to-agent group buying</span>
        <h1 className="mx-auto mt-5 max-w-3xl text-4xl font-extrabold leading-tight sm:text-5xl">
          Small shops buy together, <span className="text-accent-400">pay wholesale.</span>
        </h1>
        <p className="mx-auto mt-4 max-w-2xl text-lg text-brand-100">
          SajhaStock lets kirana stores place restocking orders by voice or text, pools matching
          orders from nearby shops through AI agent-to-agent negotiation, unlocks bulk-discount
          pricing, and coordinates UPI split payments and delivery — no credit history required.
        </p>
        <div className="mt-7 flex justify-center gap-3">
          <Link to="/register" className="btn-accent px-6 py-3 text-base">Create an account</Link>
          <Link to="/login" className="btn-ghost px-6 py-3 text-base text-slate-800">Try the demo</Link>
        </div>
      </section>

      <section className="mx-auto max-w-6xl px-6 py-10">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {FEATURES.map((f) => (
            <div key={f.title} className="rounded-2xl bg-white/5 p-5 ring-1 ring-white/10">
              <div className="text-3xl">{f.icon}</div>
              <div className="mt-3 font-bold">{f.title}</div>
              <div className="mt-1 text-sm text-brand-100">{f.desc}</div>
            </div>
          ))}
        </div>
      </section>

      <section className="mx-auto max-w-3xl px-6 pb-16">
        <div className="rounded-2xl bg-white/10 p-6 ring-1 ring-white/15">
          <div className="mb-3 text-center text-sm font-semibold uppercase tracking-wide text-brand-200">
            Demo logins (seeded automatically)
          </div>
          <div className="grid gap-2 sm:grid-cols-2">
            {DEMO.map(([role, email, pass]) => (
              <div key={email} className="rounded-lg bg-black/20 px-4 py-3 text-sm">
                <div className="font-semibold text-accent-400">{role}</div>
                <div className="text-brand-50">{email}</div>
                <div className="text-brand-200">password: {pass}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      <footer className="border-t border-white/10 py-6 text-center text-sm text-brand-200">
        Built with React + Spring Boot · Razorpay UPI · PostgreSQL
      </footer>
    </div>
  )
}
