import { useEffect, useState } from 'react'
import { ArrowRight, BadgeIndianRupee, CalendarDays, Handshake, MapPin, Sprout, UsersRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import client from '../api/client.js'
import { SkeletonGrid } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    eyebrow: 'A simpler way to trade crops',
    title: 'Good crops deserve a direct connection.',
    subtitle: 'Farmers and buyers can discover each other, compare needs, and choose how to connect — without public bidding.',
    hindi: 'किसानों और खरीदारों का सीधा, भरोसेमंद संपर्क।',
    primary: 'Create your account', secondary: 'Sign in', how: 'How it works',
    step1: 'Share what you grow or need', step1Body: 'Farmers list available crops. Buyers describe their requirements.',
    step2: 'Find a relevant match', step2Body: 'Compare crop, quantity, location, and practical details.',
    step3: 'Connect and decide together', step3Body: 'Contact directly or use an optional private offer.',
    mandi: 'Mandi price reference', mandiBody: 'Use the date and source to understand each reference price.',
    min: 'Min', modal: 'Modal', max: 'Max', perQuintal: '/ quintal',
    priceLoading: 'Loading price references…', priceEmpty: 'No price references are available right now.',
    priceError: 'Mandi price references could not be loaded. Please try again later.',
    sample: 'Sample reference', source: 'Source', date: 'Price date', location: 'Market',
    transparent: 'Clear information', direct: 'Direct contact', private: 'Private by default',
    farmer: 'Farmer', buyer: 'Buyer',
    noStats: 'No claims, rankings, or testimonials — just a clear place to start.',
    footer: 'Reference prices may be sample data and are not a guarantee of sale price.'
  },
  hi: {
    eyebrow: 'फसल व्यापार का सरल तरीका',
    title: 'अच्छी फसल को सीधा खरीदार मिले।',
    subtitle: 'किसान और खरीदार एक-दूसरे को खोजें, ज़रूरतें समझें और संपर्क का तरीका खुद चुनें — बिना सार्वजनिक बोली के।',
    hindi: 'A direct, dependable connection between farmers and buyers.',
    primary: 'खाता बनाएँ', secondary: 'लॉग इन', how: 'यह कैसे काम करता है',
    step1: 'उगाई गई या चाहिए फसल बताएँ', step1Body: 'किसान उपलब्ध फसल सूचीबद्ध करें। खरीदार अपनी ज़रूरत बताएँ।',
    step2: 'उपयुक्त मिलान खोजें', step2Body: 'फसल, मात्रा, स्थान और ज़रूरी विवरण की तुलना करें।',
    step3: 'संपर्क करें और मिलकर तय करें', step3Body: 'सीधे बात करें या वैकल्पिक निजी प्रस्ताव का उपयोग करें।',
    mandi: 'मंडी भाव संदर्भ', mandiBody: 'हर संदर्भ भाव के साथ तारीख और स्रोत देखें।',
    min: 'न्यूनतम', modal: 'मॉडल', max: 'अधिकतम', perQuintal: '/ क्विंटल',
    priceLoading: 'भाव संदर्भ लोड हो रहे हैं…', priceEmpty: 'अभी कोई भाव संदर्भ उपलब्ध नहीं है।',
    priceError: 'मंडी भाव संदर्भ लोड नहीं हो सके। कृपया बाद में फिर कोशिश करें।',
    sample: 'नमूना संदर्भ', source: 'स्रोत', date: 'भाव की तारीख', location: 'मंडी',
    transparent: 'स्पष्ट जानकारी', direct: 'सीधा संपर्क', private: 'डिफ़ॉल्ट रूप से निजी',
    farmer: 'किसान', buyer: 'खरीदार',
    noStats: 'कोई अप्रमाणित आँकड़े या प्रशंसापत्र नहीं — बस शुरुआत के लिए साफ़ जगह।',
    footer: 'संदर्भ भाव नमूना डेटा हो सकते हैं; बिक्री मूल्य की गारंटी नहीं हैं।'
  }
}

const STEPS = [
  { icon: Sprout, title: 'step1', body: 'step1Body' },
  { icon: UsersRound, title: 'step2', body: 'step2Body' },
  { icon: Handshake, title: 'step3', body: 'step3Body' }
]

export default function LandingPage({ lang }) {
  const c = COPY[lang] || COPY.en
  const [prices, setPrices] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)

  useEffect(() => {
    let active = true
    client.get('/api/mandi-prices').then(data => {
      if (active) setPrices(Array.isArray(data) ? data.slice(0, 3) : [])
    }).catch(() => {
      if (active) setError(true)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [])

  return (
    <main className="landing-page">
      <section className="landing-hero">
        <div className="hero-copy">
          <p className="eyebrow"><Sprout aria-hidden="true" size={17} />{c.eyebrow}</p>
          <h1>{c.title}</h1>
          <p className="hero-subtitle">{c.subtitle}</p>
          <p className="hero-hindi" lang={lang === 'hi' ? 'hi' : 'en'}>{c.hindi}</p>
          <div className="hero-actions">
            <Link className="button-primary" to="/register">{c.primary}<ArrowRight aria-hidden="true" size={18} /></Link>
            <Link className="button-outline" to="/login">{c.secondary}</Link>
          </div>
          <p className="hero-note">{c.noStats}</p>
          <div className="hero-points">
            <span><BadgeIndianRupee aria-hidden="true" size={18} />{c.transparent}</span>
            <span><MapPin aria-hidden="true" size={18} />{c.direct}</span>
            <span><Handshake aria-hidden="true" size={18} />{c.private}</span>
          </div>
        </div>
        <div className="hero-illustration" aria-hidden="true">
          <div className="hero-sun" />
          <div className="hero-orbit"><Sprout size={112} strokeWidth={1.2} /></div>
          <span className="hero-orbit-label hero-label-one"><Sprout size={18} />{c.farmer}</span>
          <span className="hero-orbit-label hero-label-two"><UsersRound size={18} />{c.buyer}</span>
        </div>
      </section>

      <section className="steps-section">
        <div className="section-heading">
          <p className="eyebrow">{c.how}</p>
          <h2>{lang === 'hi' ? 'सीधे सौदे तक तीन आसान कदम' : 'Three clear steps to a direct deal'}</h2>
        </div>
        <div className="steps-grid">
          {STEPS.map((step, index) => {
            const Icon = step.icon
            return (
              <article className="step-card" key={step.title}>
                <span className="step-number">0{index + 1}</span>
                <span className="step-icon"><Icon aria-hidden="true" size={25} /></span>
                <h3>{c[step.title]}</h3>
                <p>{c[step.body]}</p>
              </article>
            )
          })}
        </div>
      </section>

      <section className="mandi-section">
        <div className="section-heading section-heading-inline">
          <div>
            <p className="eyebrow"><CalendarDays aria-hidden="true" size={16} />{c.mandi}</p>
            <h2>{c.mandiBody}</h2>
          </div>
        </div>
        {loading ? <SkeletonGrid count={3} /> : error ? (
          <div className="inline-alert" role="alert">{c.priceError}</div>
        ) : prices.length === 0 ? (
          <p className="price-empty">{c.priceEmpty}</p>
        ) : (
          <div className="price-grid">
            {prices.map(price => (
              <article className="price-card" key={`${price.id || price.cropName}-${price.mandiName}`}>
                <div className="price-card-top">
                  <div><h3>{price.cropName}</h3><p><MapPin aria-hidden="true" size={15} />{price.mandiName}, {price.district}</p></div>
                  {String(price.source || '').toLowerCase().includes('sample') && <span className="sample-pill">{c.sample}</span>}
                </div>
                <strong className="modal-price">₹{Number(price.modalPricePerQuintal).toLocaleString('en-IN')}<small>{c.perQuintal}</small></strong>
                <div className="price-range">
                  <span>{c.min}<b>₹{Number(price.minPricePerQuintal).toLocaleString('en-IN')}</b></span>
                  <span>{c.max}<b>₹{Number(price.maxPricePerQuintal).toLocaleString('en-IN')}</b></span>
                </div>
                <p className="price-source">{c.date}: {price.priceDate} · {c.source}: {price.source}</p>
              </article>
            ))}
          </div>
        )}
        <p className="section-footnote">{c.footer}</p>
      </section>
    </main>
  )
}
