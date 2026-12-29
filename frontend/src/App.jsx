import { useEffect, useMemo, useState } from 'react'
import { Mic, Sprout } from 'lucide-react'
import { useAuth } from './auth/AuthContext.jsx'
import AppRoutes from './AppRoutes.jsx'
import MarketplaceHub from './marketplace/MarketplaceHub.jsx'
import MatchingPage from './marketplace/MatchingPage.jsx'
import OffersPage from './offers/OffersPage.jsx'
import DealsPage from './deals/DealsPage.jsx'
import HistoryPage from './deals/HistoryPage.jsx'
import ProfilePage from './profile/ProfilePage.jsx'

// AgriConnect (working title, temporary name)
// Demo mode: runs standalone with SAMPLE data when backend is absent.
// Sample screens are only enabled by the explicit VITE_DEMO_MODE=true build flag.

const LABELS = {
  en: { listings:'Crop Listings', requirements:'Buyer Requirements', matches:'Matches', mandi:'Mandi Prices',
        deals:'Deals & Offers', farm:'Farm Records', transport:'Transport', admin:'Admin', login:'Login / Register',
        demo:'DEMO MODE - sample data only, not real farmers/prices', perQuintal:'per quintal', quintals:'quintals',
        contact:'Contact on WhatsApp', search:'Search crop or district' },
  hi: { listings:'फसल सूची', requirements:'खरीदार की मांग', matches:'मैच', mandi:'मंडी भाव',
        deals:'सौदे और ऑफर', farm:'खेत का हिसाब', transport:'परिवहन', admin:'एडमिन', login:'लॉगिन / रजिस्टर',
        demo:'डेमो मोड - केवल नमूना डेटा, असली किसान/भाव नहीं', perQuintal:'प्रति क्विंटल', quintals:'क्विंटल',
        contact:'WhatsApp पर संपर्क करें', search:'फसल या जिला खोजें' }
}

const DEMO_LISTINGS = [
  { id:1, farmer:'Demo Farmer', crop:'Soybean', qty:40, price:4600, quality:'Clean, FAQ quality', moisture:10.5, district:'Indore', village:'Demo Village', status:'AVAILABLE' },
  { id:2, farmer:'Demo Farmer', crop:'Wheat', qty:25, price:2450, quality:'Sharbati, good grain size', moisture:11, district:'Indore', village:'Demo Village', status:'AVAILABLE' },
  { id:3, farmer:'Demo Farmer', crop:'Garlic', qty:12, price:8200, quality:'Medium size bulbs', moisture:9, district:'Indore', village:'Demo Village', status:'AVAILABLE' },
]
const DEMO_REQUIREMENTS = [
  { id:1, buyer:'Demo Buyer Traders', crop:'Soybean', qty:50, targetPrice:4550, district:'Indore', status:'OPEN' },
  { id:2, buyer:'Demo Buyer Traders', crop:'Wheat', qty:30, targetPrice:2400, district:'Indore', status:'OPEN' },
]
const DEMO_MANDI = [
  { crop:'Soybean', mandi:'Indore Mandi', district:'Indore', min:4400, max:4750, modal:4580, source:'SAMPLE DATA (demo)' },
  { crop:'Wheat', mandi:'Indore Mandi', district:'Indore', min:2300, max:2560, modal:2420, source:'SAMPLE DATA (demo)' },
  { crop:'Garlic', mandi:'Mandsaur Mandi', district:'Mandsaur', min:7200, max:9100, modal:8150, source:'SAMPLE DATA (demo)' },
]
const DEMO_DEALS = [
  { id:1, crop:'Soybean', qty:20, price:4580, farmer:'Demo Farmer', buyer:'Demo Buyer Traders', paymentStatus:'PARTIALLY_PAID', status:'IN_PROGRESS' },
]
const DEMO_OFFERS = [
  { id:1, crop:'Soybean', qty:40, price:4500, from:'Demo Buyer Traders', to:'Demo Farmer', status:'PENDING' },
]
const DEMO_VEHICLES = [
  { id:1, provider:'Demo Transport', type:'Mini Truck', capacity:30, areas:'Indore, Ujjain, Dewas', ratePerKm:60 },
  { id:2, provider:'Demo Transport', type:'Pickup', capacity:12, areas:'Indore', ratePerKm:45 },
]
const DEMO_EXPENSES = [
  { category:'SEEDS', amount:18000, note:'Demo seed cost' },
  { category:'FERTILIZER', amount:14000, note:'Demo fertilizer cost' },
  { category:'LABOUR', amount:22000, note:'Demo labour cost' },
]
const DEMO_FERTILIZERS = [ { name:'DAP (demo)', qty:'2 bags', cost:2700, date:'2026-07-10', obs:'Good early growth (demo note)' } ]
const DEMO_TREATMENTS = [ { disease:'Leaf spot (demo)', treatment:'Demo fungicide spray', cost:900, date:'2026-08-05', obs:'Reduced after spray (demo note)' } ]

function matchScore(listing, req) {
  if (listing.crop.toLowerCase() !== req.crop.toLowerCase()) return { score:0, reasons:['Different crop'] }
  let score = 40; const reasons = [`Same crop: ${listing.crop}`]
  if (listing.qty >= req.qty) { score += 25; reasons.push('Quantity covers requirement') }
  else if (listing.qty * 2 >= req.qty) { score += 12; reasons.push('Partial quantity available') }
  if (listing.district === req.district) { score += 20; reasons.push(`Same district: ${listing.district}`) }
  if (listing.moisture <= 12) { score += 10; reasons.push('Moisture within buyer limit') }
  return { score: Math.min(score,100), reasons }
}

// Mirror of backend VoiceExpenseParser: parse only, confirm before saving (PDF 5.3)
function parseVoiceExpense(text) {
  const t = text.toLowerCase()
  const amountMatch = t.match(/(\d[\d,]*)/)
  const keywords = { khaad:'FERTILIZER', fertilizer:'FERTILIZER', urea:'FERTILIZER', beej:'SEEDS', seed:'SEEDS',
    dawai:'PESTICIDE', spray:'PESTICIDE', majdoor:'LABOUR', labour:'LABOUR', sinchai:'IRRIGATION',
    katai:'HARVESTING', transport:'TRANSPORT', tractor:'LAND_PREPARATION' }
  const crops = ['soybean','wheat','garlic','onion','maize','paddy','cotton','mustard','chana']
  let category = 'OTHER'
  for (const [k,v] of Object.entries(keywords)) if (t.includes(k)) { category = v; break }
  return { crop: crops.find(c => t.includes(c)) || '', category,
           amount: amountMatch ? Number(amountMatch[1].replace(/,/g,'')) : '' }
}

function DemoApp() {
  const [lang, setLang] = useState('en')
  const [tab, setTab] = useState('listings')
  const [query, setQuery] = useState('')
  const [listings, setListings] = useState(DEMO_LISTINGS)
  const [expenses, setExpenses] = useState(DEMO_EXPENSES)
  const [voiceText, setVoiceText] = useState('Aaj soybean ke liye 2000 rupaye ka khaad kharida')
  const [parsed, setParsed] = useState(null)
  const [distance, setDistance] = useState(50)
  const [vehicleType, setVehicleType] = useState('Mini Truck')
  const [message, setMessage] = useState('')
  const L = LABELS[lang]

  const filtered = listings.filter(l =>
    (l.crop + ' ' + l.district).toLowerCase().includes(query.toLowerCase()))
  const matches = useMemo(() => DEMO_REQUIREMENTS.flatMap(r =>
    listings.map(l => ({ listing:l, req:r, ...matchScore(l,r) })).filter(m => m.score > 0)
  ).sort((a,b) => b.score - a.score), [listings])
  const totalExpenses = expenses.reduce((s,e) => s + e.amount, 0)
  const estimatedRevenue = 184000
  const rates = { 'Tractor Trolley':35, 'Pickup':45, 'Mini Truck':60, 'Truck':85 }
  const estimate = rates[vehicleType] * Number(distance || 0)

  function startVoice() {
    const SR = window.SpeechRecognition || window.webkitSpeechRecognition
    if (!SR) { setMessage('Voice input not supported in this browser - type the expense instead.'); return }
    const rec = new SR(); rec.lang = lang === 'hi' ? 'hi-IN' : 'en-IN'
    rec.onresult = e => setVoiceText(e.results[0][0].transcript)
    rec.onerror = () => setMessage('Voice recognition failed - type the expense instead.')
    rec.start()
  }

  const tabs = ['listings','requirements','matches','mandi','deals','farm','transport','admin','login']

  return (
    <div className="app">
      <header>
        <div>
          <h1 className="demo-brand"><Sprout aria-hidden="true" size={28} />AgriConnect</h1>
          <p className="subtitle">Direct Farmer–Buyer Marketplace & Farm Management (working title)</p>
        </div>
        <button className="lang" onClick={() => setLang(lang === 'en' ? 'hi' : 'en')}>
          {lang === 'en' ? 'हिंदी' : 'English'}
        </button>
      </header>
      <div className="demo-banner">{L.demo}</div>
      {message && <div className="notice">{message}</div>}
      <nav>
        {tabs.map(t => (
          <button key={t} className={tab === t ? 'active' : ''} onClick={() => setTab(t)}>{L[t]}</button>
        ))}
      </nav>

      {tab === 'listings' && (
        <section>
          <input className="search" placeholder={L.search} value={query} onChange={e => setQuery(e.target.value)} />
          <div className="grid">
            {filtered.map(l => (
              <article className="card" key={l.id}>
                <h3>{l.crop}</h3>
                <p>{l.qty} {L.quintals} · ₹{l.price.toLocaleString('en-IN')} {L.perQuintal}</p>
                <p>{l.quality} · Moisture {l.moisture}%</p>
                <p>{l.village}, {l.district} · {l.farmer} · {l.status}</p>
                <a className="btn" href="https://wa.me/919876543210" target="_blank" rel="noreferrer">{L.contact} (demo)</a>
              </article>
            ))}
          </div>
          <form className="card form" onSubmit={e => {
            e.preventDefault(); const f = new FormData(e.target)
            setListings([...listings, { id: Date.now(), farmer:'You (demo)', crop:f.get('crop'),
              qty:Number(f.get('qty')), price:Number(f.get('price')), quality:f.get('quality') || '-',
              moisture:Number(f.get('moisture') || 10), district:f.get('district'), village:'-', status:'AVAILABLE' }])
            e.target.reset(); setMessage('Listing added in demo mode (not saved to server).')
          }}>
            <h3>Add crop listing (demo)</h3>
            <input name="crop" placeholder="Crop e.g. Soybean" required />
            <input name="qty" type="number" min="1" placeholder="Quantity (quintals)" required />
            <input name="price" type="number" min="0" placeholder="Expected price / quintal (optional)" />
            <input name="district" placeholder="District" required />
            <input name="quality" placeholder="Quality notes" />
            <input name="moisture" type="number" step="0.1" placeholder="Moisture %" />
            <button>Add listing</button>
          </form>
        </section>
      )}

      {tab === 'requirements' && (
        <section><div className="grid">
          {DEMO_REQUIREMENTS.map(r => (
            <article className="card" key={r.id}>
              <h3>{r.crop} needed</h3>
              <p>{r.qty} {L.quintals} · Target ₹{r.targetPrice.toLocaleString('en-IN')} {L.perQuintal}</p>
              <p>Delivery: {r.district} · {r.buyer} · {r.status}</p>
              <a className="btn" href="https://wa.me/919876543211" target="_blank" rel="noreferrer">{L.contact} (demo)</a>
            </article>
          ))}
        </div></section>
      )}

      {tab === 'matches' && (
        <section>
          <p className="hint">Rule-based matching: crop, quantity, district, moisture, dates. No AI, fully explainable.</p>
          <div className="grid">
            {matches.map((m,i) => (
              <article className="card" key={i}>
                <h3>{m.listing.crop} — Match score {m.score}/100</h3>
                <p>{m.listing.farmer} ({m.listing.qty}q, {m.listing.district}) ↔ {m.req.buyer} (needs {m.req.qty}q, {m.req.district})</p>
                <ul>{m.reasons.map(r => <li key={r}>{r}</li>)}</ul>
              </article>
            ))}
          </div>
        </section>
      )}

      {tab === 'mandi' && (
        <section>
          <p className="hint">Reference prices only, not a guaranteed price. Source + date shown on every row.
          Sample data today; Agmarknet/data.gov.in adapter ready in backend.</p>
          <div className="grid">
            {DEMO_MANDI.map((m,i) => (
              <article className="card" key={i}>
                <h3>{m.crop} — {m.mandi}</h3>
                <p>Min ₹{m.min.toLocaleString('en-IN')} · Modal ₹{m.modal.toLocaleString('en-IN')} · Max ₹{m.max.toLocaleString('en-IN')} {L.perQuintal}</p>
                <p>{m.district} · {m.source}</p>
              </article>
            ))}
          </div>
        </section>
      )}

      {tab === 'deals' && (
        <section>
          <h3>Deals (created only after both sides confirm)</h3>
          <div className="grid">
            {DEMO_DEALS.map(d => (
              <article className="card" key={d.id}>
                <h3>{d.crop} — {d.qty} {L.quintals} @ ₹{d.price.toLocaleString('en-IN')}</h3>
                <p>{d.farmer} → {d.buyer}</p>
                <p>Status: {d.status} · Payment: {d.paymentStatus}</p>
                <p className="hint">Platform records payment status only; it does not hold money.</p>
              </article>
            ))}
          </div>
          <h3>Private offers (optional negotiation, never public bidding)</h3>
          <div className="grid">
            {DEMO_OFFERS.map(o => (
              <article className="card" key={o.id}>
                <h3>{o.crop} — {o.qty} {L.quintals} @ ₹{o.price.toLocaleString('en-IN')}</h3>
                <p>{o.from} → {o.to} · {o.status}</p>
                <button onClick={() => setMessage('Demo: offer accepted. In real app this calls POST /api/offers/{id}/accept')}>Accept</button>{' '}
                <button onClick={() => setMessage('Demo: counter-offer flow calls POST /api/offers/{id}/counter')}>Counter</button>{' '}
                <button onClick={() => setMessage('Demo: offer rejected.')}>Reject</button>
              </article>
            ))}
          </div>
        </section>
      )}

      {tab === 'farm' && (
        <section>
          <article className="card">
            <h3>Soybean — Kharif 2026 (demo season)</h3>
            <p>Total expenses: ₹{totalExpenses.toLocaleString('en-IN')}</p>
            <p>Estimated revenue: ₹{estimatedRevenue.toLocaleString('en-IN')} (estimated, not actual)</p>
            <p><strong>Net result (estimated): ₹{(estimatedRevenue-totalExpenses).toLocaleString('en-IN')}</strong></p>
            <p className="hint">Incomplete-data flag: actual revenue not entered yet, so profit is not final.</p>
            <ul>{expenses.map((e,i) => <li key={i}>{e.category}: ₹{e.amount.toLocaleString('en-IN')} — {e.note}</li>)}</ul>
          </article>

          <article className="card">
            <h3>Voice / text expense entry</h3>
            <p className="hint">Speak or type, check parsed details, then confirm. Never auto-saved.</p>
            <input className="search" value={voiceText} onChange={e => setVoiceText(e.target.value)} />
            <button onClick={startVoice}><Mic aria-hidden="true" size={17} /> Speak</button>{' '}
            <button onClick={() => setParsed(parseVoiceExpense(voiceText))}>Parse expense</button>
            {parsed && (
              <div className="parsed">
                <p>Crop: {parsed.crop || '(not detected)'} · Category: {parsed.category} · Amount: ₹{parsed.amount}</p>
                <button onClick={() => {
                  if (!parsed.amount) { setMessage('Amount not detected - please correct before saving.'); return }
                  setExpenses([...expenses, { category:parsed.category, amount:Number(parsed.amount), note:voiceText }])
                  setParsed(null); setMessage('Expense confirmed and added in demo mode.')
                }}>Confirm & save expense</button>{' '}
                <button onClick={() => setParsed(null)}>Cancel</button>
              </div>
            )}
          </article>

          <div className="grid">
            <article className="card"><h3>Fertilizer history</h3>
              {DEMO_FERTILIZERS.map((f,i) => <p key={i}>{f.name} · {f.qty} · ₹{f.cost} · {f.date}<br/>{f.obs}</p>)}
            </article>
            <article className="card"><h3>Disease / treatment history</h3>
              {DEMO_TREATMENTS.map((t,i) => <p key={i}>{t.disease} · {t.treatment} · ₹{t.cost} · {t.date}<br/>{t.obs}</p>)}
              <p className="hint">Personal reference history only, not agronomic advice.</p>
            </article>
          </div>
        </section>
      )}

      {tab === 'transport' && (
        <section>
          <div className="grid">
            {DEMO_VEHICLES.map(v => (
              <article className="card" key={v.id}>
                <h3>{v.type} — {v.provider}</h3>
                <p>Capacity {v.capacity} {L.quintals} · Areas: {v.areas}</p>
                <p>Indicative ₹{v.ratePerKm}/km</p>
                <a className="btn" href="https://wa.me/919876543212" target="_blank" rel="noreferrer">{L.contact} (demo)</a>
              </article>
            ))}
          </div>
          <article className="card form">
            <h3>Transport cost calculator (estimate only)</h3>
            <select value={vehicleType} onChange={e => setVehicleType(e.target.value)}>
              {Object.keys(rates).map(t => <option key={t}>{t}</option>)}
            </select>
            <input type="number" min="1" value={distance} onChange={e => setDistance(e.target.value)} placeholder="Distance km" />
            <p><strong>Estimated cost: ₹{estimate.toLocaleString('en-IN')}</strong></p>
            <p className="hint">Estimate only. Final price depends on load, road access, return trip and waiting time. Confirm with provider.</p>
          </article>
        </section>
      )}

      {tab === 'admin' && (
        <section><article className="card">
          <h3>Admin (demo view)</h3>
          <p>Users, listing moderation, buyer/provider verification, crop catalog and reports are implemented in backend under /api/admin/** (ADMIN role only).</p>
          <p>Demo counts: listings {listings.length}, requirements {DEMO_REQUIREMENTS.length}, vehicles {DEMO_VEHICLES.length}.</p>
        </article></section>
      )}

      {tab === 'login' && (
        <section><form className="card form" onSubmit={e => {
          e.preventDefault(); setMessage('Demo mode: login UI only. Real auth: POST /api/auth/login (BCrypt + JWT). Demo accounts in README, password Demo@123.')
        }}>
          <h3>{L.login}</h3>
          <input type="email" placeholder="Email" required />
          <input type="password" placeholder="Password" required />
          <select><option>FARMER</option><option>BUYER</option><option>TRANSPORT_PROVIDER</option></select>
          <input placeholder="Mobile (10 digit, OTP verification)" pattern="[6-9][0-9]{9}" />
          <input placeholder="Village / Business location" />
          <input placeholder="District" />
          <button>Login / Register (demo)</button>
          <p className="hint">No land ownership documents required. OTP is a backend stub until an SMS provider is connected.</p>
        </form></section>
      )}

      <footer>
        <p>AgriConnect is a portfolio/demo project with sample data. It facilitates contact only and does not
        guarantee quality, payment or deal completion.</p>
      </footer>
    </div>
  )
}

const AUTH_COPY = {
  en: {
    login: 'Sign in', register: 'Create account', email: 'Email', password: 'Password',
    role: 'Account type', name: 'Full name', mobile: 'Mobile number', district: 'District',
    village: 'Village', language: 'Preferred language', businessName: 'Business name',
    businessLocation: 'Business location', cropsPurchased: 'Crops purchased',
    serviceAreas: 'Service areas', submitLogin: 'Sign in', submitRegister: 'Register',
    haveAccount: 'Already have an account?', needAccount: 'Need an account?',
    loading: 'Restoring your session…', working: 'Please wait…', logout: 'Sign out',
    welcome: 'Welcome', protected: 'Sign in to access your dashboard.',
    adminOnly: 'This section is for administrators only.',
    notConnected: 'This screen will be connected to the backend in a later step.',
    emptyTitle: 'No live data on this screen yet',
    sampleSafety: 'This mode uses the real API. No sample records are shown.',
    rolePrompt: 'Choose your role to see the required registration details.',
    serverIssue: 'Could not reach the API. Check that the backend is running and try again.'
  },
  hi: {
    login: 'लॉग इन', register: 'खाता बनाएँ', email: 'ईमेल', password: 'पासवर्ड',
    role: 'खाते का प्रकार', name: 'पूरा नाम', mobile: 'मोबाइल नंबर', district: 'जिला',
    village: 'गाँव', language: 'पसंदीदा भाषा', businessName: 'व्यवसाय का नाम',
    businessLocation: 'व्यवसाय का स्थान', cropsPurchased: 'खरीदी जाने वाली फसलें',
    serviceAreas: 'सेवा क्षेत्र', submitLogin: 'लॉग इन', submitRegister: 'पंजीकरण करें',
    haveAccount: 'पहले से खाता है?', needAccount: 'नया खाता चाहिए?',
    loading: 'आपका सत्र लोड हो रहा है…', working: 'कृपया प्रतीक्षा करें…', logout: 'लॉग आउट',
    welcome: 'स्वागत है', protected: 'डैशबोर्ड देखने के लिए लॉग इन करें।',
    adminOnly: 'यह अनुभाग केवल व्यवस्थापक के लिए है।',
    notConnected: 'यह स्क्रीन बाद के चरण में बैकएंड से जुड़ेगी।',
    emptyTitle: 'इस स्क्रीन पर अभी लाइव डेटा नहीं है',
    sampleSafety: 'यह मोड वास्तविक API का उपयोग करता है। नमूना रिकॉर्ड नहीं दिखाए जाते।',
    rolePrompt: 'पंजीकरण विवरण देखने के लिए अपनी भूमिका चुनें।',
    serverIssue: 'API से संपर्क नहीं हो सका। बैकएंड चालू करके फिर कोशिश करें।'
  }
}

const ROLE_TABS = {
  FARMER: ['marketplace', 'matches', 'offers', 'deals', 'farm', 'transport', 'profile'],
  BUYER: ['marketplace', 'matches', 'offers', 'deals', 'transport', 'profile'],
  TRANSPORT_PROVIDER: ['transport', 'deals', 'profile'],
  ADMIN: ['admin', 'profile']
}
const HOME_TAB = {
  FARMER: 'marketplace',
  BUYER: 'marketplace',
  TRANSPORT_PROVIDER: 'transport',
  ADMIN: 'admin'
}
const NAV_LABELS = {
  en: {
    marketplace: 'Marketplace', matches: 'Matches', offers: 'Offers', deals: 'Deals',
    farm: 'Farm Records', transport: 'Transport', admin: 'Admin', profile: 'Profile'
  },
  hi: {
    marketplace: 'मार्केटप्लेस', matches: 'मिलान', offers: 'प्रस्ताव', deals: 'सौदे',
    farm: 'खेत का हिसाब', transport: 'परिवहन', admin: 'व्यवस्थापक', profile: 'प्रोफ़ाइल'
  }
}

function RealApp() {
  const { user, loading, error: sessionError, setError, login, register, logout } = useAuth()
  const [lang, setLang] = useState(() => localStorage.getItem('agriconnect.language') || 'en')
  const [tab, setTab] = useState('auth')
  const [dealsSection, setDealsSection] = useState('deals')
  const [mode, setMode] = useState('login')
  const [role, setRole] = useState('FARMER')
  const [busy, setBusy] = useState(false)
  const [error, setErrorMessage] = useState('')
  const copy = AUTH_COPY[lang]

  const changeLanguage = () => {
    const next = lang === 'en' ? 'hi' : 'en'
    localStorage.setItem('agriconnect.language', next)
    setLang(next)
  }

  function navigate(name) {
    if (name === 'deals') setDealsSection('deals')
    setTab(name)
  }

  function changeProfileLanguage(value) {
    localStorage.setItem('agriconnect.language', value)
    setLang(value)
  }

  function signOut() {
    logout()
    setTab('auth')
  }

  useEffect(() => {
    if (!user) {
      if (tab !== 'auth') setTab('auth')
      return
    }
    const allowedTabs = ROLE_TABS[user.role] || ['profile']
    if (!allowedTabs.includes(tab)) setTab(HOME_TAB[user.role] || 'profile')
  }, [tab, user])

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setErrorMessage('')
    setError('')
    const form = new FormData(event.currentTarget)
    const values = {
      email: String(form.get('email')).trim(),
      password: form.get('password')
    }
    if (mode === 'register') {
      values.name = String(form.get('name')).trim()
      values.role = role
      values.mobile = String(form.get('mobile')).trim()
      values.district = String(form.get('district')).trim()
      if (role === 'FARMER') {
        values.village = String(form.get('village')).trim()
        values.preferredLanguage = form.get('preferredLanguage')
      } else if (role === 'BUYER') {
        values.businessName = String(form.get('businessName')).trim()
        values.businessLocation = String(form.get('businessLocation')).trim()
        values.cropsPurchased = String(form.get('cropsPurchased')).trim()
      } else if (role === 'TRANSPORT_PROVIDER') {
        values.serviceAreas = String(form.get('serviceAreas')).trim()
      }
    }

    try {
      const result = mode === 'login' ? await login(values) : await register(values)
      setTab(HOME_TAB[result.role] || 'profile')
    } catch (requestError) {
      setErrorMessage(requestError.message || copy.serverIssue)
    } finally {
      setBusy(false)
    }
  }

  const visibleTabs = user ? (ROLE_TABS[user.role] || ['profile']) : []
  const navLabels = NAV_LABELS[lang] || NAV_LABELS.en

  return (
    <div className="app">
      <header>
        <div>
          <h1 className="demo-brand"><Sprout aria-hidden="true" size={28} />AgriConnect</h1>
          <p className="subtitle">Direct Farmer–Buyer Marketplace</p>
        </div>
        <div className="header-actions">
          <button className="lang" onClick={changeLanguage}>{lang === 'en' ? 'हिंदी' : 'English'}</button>
          {user && <span className="account-summary">{user.name} · {user.role}</span>}
          {user && <button className="secondary-button" onClick={() => navigate('profile')}>{navLabels.profile}</button>}
          {user && <button className="secondary-button" onClick={signOut}>{copy.logout}</button>}
        </div>
      </header>
      <div className="api-mode-banner">{copy.sampleSafety}</div>
      {sessionError && <div className="error-state" role="alert">{sessionError}</div>}
      <nav aria-label="Main navigation">
        {visibleTabs.map(name => (
          <button key={name} className={tab === name ? 'active' : ''} onClick={() => navigate(name)}>
            {navLabels[name]}
          </button>
        ))}
        {!user && <button className={tab === 'auth' ? 'active' : ''} onClick={() => navigate('auth')}>{copy.login}</button>}
      </nav>

      {loading ? (
        <p className="loading-state" role="status">{copy.loading}</p>
      ) : tab === 'auth' ? (
        <section>
          <form className="card form auth-form" onSubmit={submit}>
            <h2>{mode === 'login' ? copy.login : copy.register}</h2>
            {error && <div className="error-state" role="alert">{error}</div>}
            <label>{copy.email}<input name="email" type="email" autoComplete="email" required /></label>
            <label>{copy.password}<input name="password" type="password" minLength="8" autoComplete={mode === 'login' ? 'current-password' : 'new-password'} required /></label>
            {mode === 'register' && (
              <>
                <label>{copy.role}
                  <select value={role} onChange={event => setRole(event.target.value)}>
                    <option value="FARMER">Farmer / किसान</option>
                    <option value="BUYER">Buyer / खरीदार</option>
                    <option value="TRANSPORT_PROVIDER">Transport provider / परिवहन प्रदाता</option>
                  </select>
                </label>
                <p className="hint">{copy.rolePrompt}</p>
                <label>{copy.name}<input name="name" autoComplete="name" required /></label>
                <label>{copy.mobile}<input name="mobile" inputMode="numeric" pattern="[6-9][0-9]{9}" maxLength="10" autoComplete="tel" required /></label>
                <label>{copy.district}<input name="district" required /></label>
                {role === 'FARMER' && (
                  <>
                    <label>{copy.village}<input name="village" /></label>
                    <label>{copy.language}
                      <select name="preferredLanguage" defaultValue={lang === 'hi' ? 'Hindi' : 'English'}>
                        <option value="Hindi">हिंदी</option><option value="English">English</option>
                      </select>
                    </label>
                  </>
                )}
                {role === 'BUYER' && (
                  <>
                    <label>{copy.businessName}<input name="businessName" required /></label>
                    <label>{copy.businessLocation}<input name="businessLocation" required /></label>
                    <label>{copy.cropsPurchased}<input name="cropsPurchased" placeholder="Soybean, Wheat" /></label>
                  </>
                )}
                {role === 'TRANSPORT_PROVIDER' && (
                  <label>{copy.serviceAreas}<input name="serviceAreas" placeholder="Indore, Ujjain" /></label>
                )}
              </>
            )}
            <button type="submit" disabled={busy}>{busy ? copy.working : mode === 'login' ? copy.submitLogin : copy.submitRegister}</button>
            <p className="auth-switch">
              {mode === 'login' ? copy.needAccount : copy.haveAccount}{' '}
              <button type="button" className="text-button" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setErrorMessage('') }}>
                {mode === 'login' ? copy.register : copy.login}
              </button>
            </p>
          </form>
        </section>
      ) : tab === 'marketplace' && user ? (
        <MarketplaceHub lang={lang} user={user} />
      ) : tab === 'matches' ? (
        <MatchingPage lang={lang} user={user} />
      ) : tab === 'offers' ? (
        <OffersPage lang={lang} user={user} />
      ) : tab === 'deals' ? (
        dealsSection === 'history'
          ? <HistoryPage lang={lang} user={user} onBack={() => setDealsSection('deals')} />
          : <DealsPage lang={lang} user={user} onShowHistory={() => setDealsSection('history')} />
      ) : tab === 'profile' && user ? (
        <ProfilePage lang={lang} onLanguageChange={changeProfileLanguage} />
      ) : user ? (
        <section className="card">
          <h2>{copy.welcome}, {user.name}</h2>
          <p>{user.email} · {user.role}</p>
          <div className="empty-state">
            <h3>{copy.emptyTitle}</h3>
            <p>{copy.notConnected}</p>
          </div>
        </section>
      ) : null}

      <footer>
        <p>AgriConnect facilitates contact only and does not guarantee quality, payment, or deal completion.</p>
      </footer>
    </div>
  )
}

export default function App() {
  return import.meta.env.VITE_DEMO_MODE === 'true' ? <DemoApp /> : <AppRoutes />
}
