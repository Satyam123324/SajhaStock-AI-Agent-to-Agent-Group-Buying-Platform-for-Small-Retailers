import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../api/client'
import { useToast } from '../components/Toast'
import { SectionTitle, Chip, Loader } from '../components/ui'
import { num } from '../utils/format'

const EXAMPLES = ['50kg sugar and 20L cooking oil', '2 peti biscuits', '30kg chawal aur 10kg atta', '100 packets biscuits']

export default function OrderIntake() {
  const toast = useToast()
  const navigate = useNavigate()
  const [tab, setTab] = useState('voice')
  const [products, setProducts] = useState([])

  // voice state
  const [transcript, setTranscript] = useState('')
  const [parsed, setParsed] = useState(null)
  const [previewing, setPreviewing] = useState(false)
  const [listening, setListening] = useState(false)

  // text state
  const [text, setText] = useState({ productName: '', quantity: '', neededByDays: 5, notes: '' })
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api.products().then(setProducts).catch(() => {})
  }, [])

  // Optional: use the browser Web Speech API if available for real voice capture.
  const startListening = () => {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition
    if (!SR) return toast.info('Voice capture not supported in this browser — type the transcript instead.')
    const rec = new SR()
    rec.lang = 'hi-IN'
    rec.interimResults = false
    rec.onresult = (e) => {
      const said = Array.from(e.results).map((r) => r[0].transcript).join(' ')
      setTranscript((t) => (t ? t + ' ' : '') + said)
    }
    rec.onend = () => setListening(false)
    rec.onerror = () => setListening(false)
    setListening(true)
    rec.start()
  }

  const preview = async () => {
    if (!transcript.trim()) return
    setPreviewing(true)
    try {
      const res = await api.previewVoice({ transcript })
      setParsed(res.lines)
    } catch (e) {
      toast.error(e.message)
    } finally {
      setPreviewing(false)
    }
  }

  const confirmVoice = async () => {
    setBusy(true)
    try {
      const orders = await api.createVoiceOrder({ transcript, neededByDays: 5 })
      toast.success(`Created ${orders.length} order(s) and matched into pools`)
      navigate('/app/pools')
    } catch (e) {
      toast.error(e.message)
    } finally {
      setBusy(false)
    }
  }

  const submitText = async (e) => {
    e.preventDefault()
    setBusy(true)
    try {
      await api.createTextOrder({
        productName: text.productName,
        quantity: Number(text.quantity),
        neededByDays: Number(text.neededByDays),
        notes: text.notes,
      })
      toast.success('Order placed and matched into a pool')
      navigate('/app/pools')
    } catch (err) {
      toast.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto max-w-2xl space-y-5">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-800">New restock order</h1>
        <p className="text-sm text-slate-500">Order in your own words, or pick a product. We’ll pool it with nearby shops.</p>
      </div>

      <div className="flex gap-2">
        <button onClick={() => setTab('voice')} className={`btn ${tab === 'voice' ? 'btn-primary' : 'btn-ghost'}`}>🎙️ Voice / vernacular</button>
        <button onClick={() => setTab('text')} className={`btn ${tab === 'text' ? 'btn-primary' : 'btn-ghost'}`}>⌨️ Text</button>
      </div>

      {tab === 'voice' ? (
        <div className="card space-y-4">
          <div>
            <label className="label">Say or type your order</label>
            <textarea
              className="input min-h-[90px]"
              value={transcript}
              onChange={(e) => { setTranscript(e.target.value); setParsed(null) }}
              placeholder='e.g. "50kg sugar and 20L cooking oil"'
            />
          </div>
          <div className="flex flex-wrap gap-2">
            {EXAMPLES.map((ex) => (
              <button key={ex} onClick={() => { setTranscript(ex); setParsed(null) }} className="chip bg-slate-100 text-slate-600 hover:bg-slate-200">
                {ex}
              </button>
            ))}
          </div>
          <div className="flex gap-2">
            <button onClick={startListening} className={`btn-ghost ${listening ? 'ring-brand-400' : ''}`}>
              {listening ? '● Listening…' : '🎤 Speak'}
            </button>
            <button onClick={preview} className="btn-ghost" disabled={previewing || !transcript.trim()}>
              {previewing ? 'Parsing…' : '👁️ Preview'}
            </button>
            <button onClick={confirmVoice} className="btn-primary ml-auto" disabled={busy || !transcript.trim()}>
              {busy ? 'Placing…' : 'Place order'}
            </button>
          </div>

          {parsed && (
            <div className="rounded-xl bg-slate-50 p-4">
              <div className="mb-2 text-sm font-semibold text-slate-600">We understood:</div>
              <div className="space-y-2">
                {parsed.map((l, i) => (
                  <div key={i} className="flex items-center justify-between rounded-lg bg-white px-3 py-2 text-sm shadow-sm">
                    <div className="font-medium text-slate-700">
                      {l.recognized ? `${num(l.quantity)} ${l.unit} ${l.matchedProduct}` : l.productName}
                    </div>
                    {l.recognized
                      ? <Chip className="bg-brand-100 text-brand-700">Recognised</Chip>
                      : <Chip className="bg-amber-100 text-amber-700">Not in catalog</Chip>}
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      ) : (
        <form onSubmit={submitText} className="card space-y-4">
          <div>
            <label className="label">Product</label>
            <select className="input" required value={text.productName} onChange={(e) => setText({ ...text, productName: e.target.value })}>
              <option value="">Select a product…</option>
              {products.map((p) => (
                <option key={p.id} value={p.name}>{p.name} ({p.unit}) · ~₹{p.indicativeRetailPrice}/{p.unit} retail</option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="label">Quantity</label>
              <input className="input" type="number" min="1" step="any" required value={text.quantity} onChange={(e) => setText({ ...text, quantity: e.target.value })} />
            </div>
            <div>
              <label className="label">Needed within (days)</label>
              <input className="input" type="number" min="1" value={text.neededByDays} onChange={(e) => setText({ ...text, neededByDays: e.target.value })} />
            </div>
          </div>
          <div>
            <label className="label">Notes (optional)</label>
            <input className="input" value={text.notes} onChange={(e) => setText({ ...text, notes: e.target.value })} />
          </div>
          <button className="btn-primary w-full" disabled={busy}>{busy ? 'Placing…' : 'Place order'}</button>
        </form>
      )}

      {products.length === 0 && <Loader label="Loading catalog…" />}
    </div>
  )
}
