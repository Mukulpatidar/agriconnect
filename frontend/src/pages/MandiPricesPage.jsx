import { useEffect, useMemo, useState } from 'react'
import { AlertTriangle, ArrowLeftRight, CalendarDays, MapPin, RefreshCw, Search, TrendingUp } from 'lucide-react'
import client from '../api/client.js'
import { EmptyState, SkeletonGrid } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    eyebrow: 'Reference prices',
    title: 'Mandi prices',
    intro: 'Daily wholesale mandi reference prices. Not real-time.',
    crop: 'Crop',
    state: 'State',
    district: 'District',
    mandi: 'Mandi',
    search: 'Filter',
    clear: 'Clear',
    loading: 'Loading mandi prices…',
    error: 'Could not load mandi prices.',
    retry: 'Try again',
    empty: 'No mandi prices match your filters.',
    sampleBanner: 'SAMPLE DATA (demo) — not live Agmarknet prices.',
    sampleBadge: 'SAMPLE',
    liveBadge: 'Agmarknet',
    staleBanner: 'Data may be delayed — latest reported price date is not today.',
    staleBadge: 'Delayed',
    min: 'Min',
    max: 'Max',
    modal: 'Modal',
    perQuintal: '/ quintal',
    priceDate: 'Date',
    source: 'Source',
    variety: 'Variety',
    compareTitle: 'Compare with my records',
    compareNote: 'Reference only — final deal price is decided directly between farmer and buyer.',
    yourPrice: 'Your price',
    mandiModal: 'Mandi modal',
    diff: 'Difference',
    noCompareMatch: 'No matching mandi modal price for the same crop and district yet.',
    listingLabel: 'Listing expected',
    reqLabel: 'Requirement target',
    refresh: 'Reload',
    cropPh: 'Wheat, Soybean…', statePh: 'Madhya Pradesh', districtPh: 'Mandsaur', mandiPh: 'Daloda APMC'
  },
  hi: {
    eyebrow: 'संदर्भ भाव',
    title: 'मंडी भाव',
    intro: 'दैनिक थोक मंडी संदर्भ भाव। यह लाइव रियल-टाइम भाव नहीं है।',
    crop: 'फसल',
    state: 'राज्य',
    district: 'जिला',
    mandi: 'मंडी',
    search: 'खोजें',
    clear: 'साफ करें',
    loading: 'मंडी भाव लोड हो रहे हैं…',
    error: 'मंडी भाव लोड नहीं हो सके।',
    retry: 'फिर कोशिश करें',
    empty: 'इन फ़िल्टर के लिए कोई मंडी भाव नहीं मिला।',
    sampleBanner: 'सैंपल डेटा (डेमो) — यह लाइव Agmarknet भाव नहीं है।',
    sampleBadge: 'SAMPLE',
    liveBadge: 'Agmarknet',
    staleBanner: 'पुराना डेटा हो सकता है — नवीनतम भाव तारीख आज की नहीं है।',
    staleBadge: 'पुराना डेटा',
    min: 'न्यूनतम',
    max: 'अधिकतम',
    modal: 'मॉडल',
    perQuintal: '/ क्विंटल',
    priceDate: 'तारीख',
    source: 'स्रोत',
    variety: 'किस्म',
    compareTitle: 'मेरे रिकॉर्ड से तुलना',
    compareNote: 'केवल संदर्भ के लिए — अंतिम सौदा भाव किसान और खरीदार आपस में तय करते हैं।',
    yourPrice: 'आपका भाव',
    mandiModal: 'मंडी मॉडल',
    diff: 'अंतर',
    noCompareMatch: 'उसी फसल और जिले के लिए अभी कोई मंडी मॉडल भाव उपलब्ध नहीं है।',
    listingLabel: 'सूची अपेक्षित भाव',
    reqLabel: 'मांग लक्ष्य भाव',
    refresh: 'फिर लोड करें',
    cropPh: 'गेहूँ, सोयाबीन…', statePh: 'मध्य प्रदेश', districtPh: 'मंदसौर', mandiPh: 'दलौदा मंडी'
  }
}

export default function MandiPricesPage({ user, lang = 'en' }) {
  const c = COPY[lang] || COPY.en
  const [filters, setFilters] = useState({ crop: '', state: '', district: '', mandi: '' })
  const [applied, setApplied] = useState({ crop: '', state: '', district: '', mandi: '' })
  const [rows, setRows] = useState([])
  const [myRecords, setMyRecords] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshTick, setRefreshTick] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    const params = new URLSearchParams()
    for (const [k, v] of Object.entries(applied)) {
      if (v.trim()) params.set(k, v.trim())
    }
    const qs = params.toString()
    client.get(`/api/mandi-prices${qs ? `?${qs}` : ''}`)
      .then(data => {
        if (active) setRows(Array.isArray(data) ? data : [])
      })
      .catch(err => {
        if (active) setError(err.message || c.error)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [applied, c.error, refreshTick])

  useEffect(() => {
    let active = true
    if (!user || (user.role !== 'FARMER' && user.role !== 'BUYER')) {
      setMyRecords([])
      return undefined
    }
    const path = user.role === 'FARMER' ? '/api/listings/mine?size=20' : '/api/requirements/mine?size=20'
    client.get(path)
      .then(data => {
        if (!active) return
        setMyRecords(Array.isArray(data?.content) ? data.content : [])
      })
      .catch(() => {
        if (active) setMyRecords([])
      })
    return () => { active = false }
  }, [user])

  const hasSample = rows.some(r => r.sample)
  const hasStale = rows.some(r => r.stale)
  const latestDate = useMemo(() => {
    const dates = rows.map(r => r.priceDate).filter(Boolean).sort()
    return dates.length ? dates[dates.length - 1] : null
  }, [rows])

  const comparisons = useMemo(() => {
    if (!myRecords.length || !rows.length) return []
    return myRecords
      .map(rec => {
        const crop = (rec.cropName || '').trim().toLowerCase()
        const district = ((user?.role === 'FARMER' ? rec.district : rec.deliveryDistrict) || '').trim().toLowerCase()
        const yourPrice = user?.role === 'FARMER' ? rec.expectedPricePerQuintal : rec.targetPricePerQuintal
        if (yourPrice == null || !crop || !district) return null
        const match = rows.find(r =>
          (r.cropName || '').trim().toLowerCase() === crop &&
          (r.district || '').trim().toLowerCase() === district &&
          r.modalPricePerQuintal != null
        )
        if (!match) return null
        const diff = Number(yourPrice) - Number(match.modalPricePerQuintal)
        return {
          id: rec.id,
          cropName: rec.cropName,
          district: user?.role === 'FARMER' ? rec.district : rec.deliveryDistrict,
          yourPrice: Number(yourPrice),
          modalPrice: Number(match.modalPricePerQuintal),
          diff,
          priceDate: match.priceDate,
          mandiName: match.mandiName,
          sample: match.sample
        }
      })
      .filter(Boolean)
  }, [myRecords, rows, user])

  return (
    <section className="page-stack mandi-page">
      <div className="page-heading">
        <div>
          <p className="eyebrow">{c.eyebrow}</p>
          <h1>{c.title}</h1>
          <p className="mandi-intro">{c.intro}</p>
        </div>
        <span className="page-heading-icon"><TrendingUp aria-hidden="true" size={27} /></span>
      </div>

      {!loading && rows.length > 0 && hasSample && (
        <div className="mandi-banner mandi-banner-sample" role="status">
          <AlertTriangle size={18} aria-hidden="true" />
          <span>{c.sampleBanner}</span>
        </div>
      )}

      {!loading && rows.length > 0 && hasStale && (
        <div className="mandi-banner mandi-banner-stale" role="status">
          <CalendarDays size={18} aria-hidden="true" />
          <span>{c.staleBanner}{latestDate ? ` (${latestDate})` : ''}</span>
        </div>
      )}

      <form className="card marketplace-filters" onSubmit={e => { e.preventDefault(); setApplied({ ...filters }) }}>
        <label>{c.crop}
          <span className="search-input-wrap"><Search size={16} aria-hidden="true" />
            <input value={filters.crop} onChange={e => setFilters({ ...filters, crop: e.target.value })} placeholder={c.cropPh} />
          </span>
        </label>
        <label>{c.state}<input value={filters.state} onChange={e => setFilters({ ...filters, state: e.target.value })} placeholder={c.statePh} /></label>
        <label>{c.district}<input value={filters.district} onChange={e => setFilters({ ...filters, district: e.target.value })} placeholder={c.districtPh} /></label>
        <label>{c.mandi}<input value={filters.mandi} onChange={e => setFilters({ ...filters, mandi: e.target.value })} placeholder={c.mandiPh} /></label>
        <div className="filter-actions">
          <button type="submit">{c.search}</button>
          <button type="button" className="secondary-button" onClick={() => {
            const empty = { crop: '', state: '', district: '', mandi: '' }
            setFilters(empty); setApplied(empty)
          }}>{c.clear}</button>
          <button type="button" className="secondary-button" onClick={() => setRefreshTick(v => v + 1)}>
            <RefreshCw size={15} aria-hidden="true" /> {c.refresh}
          </button>
        </div>
      </form>

      {error && <div className="error-state" role="alert">{error} <button type="button" onClick={() => setRefreshTick(v => v + 1)}>{c.retry}</button></div>}

      {loading ? <SkeletonGrid count={3} /> : rows.length === 0 ? (
        <EmptyState title={c.empty} icon={TrendingUp} />
      ) : (
        <div className="grid">
          {rows.map(item => (
            <article className="card mandi-price-card" key={item.id || `${item.mandiName}-${item.cropName}-${item.variety}-${item.priceDate}`}>
              <div className="marketplace-card-heading">
                <h3>{item.cropName}</h3>
                <div className="mandi-badges">
                  {item.sample ? <span className="mandi-badge mandi-badge-sample">{c.sampleBadge}</span> : <span className="mandi-badge mandi-badge-live">{c.liveBadge}</span>}
                  {item.stale && <span className="mandi-badge mandi-badge-stale">{c.staleBadge}</span>}
                </div>
              </div>
              {item.commodityName && item.commodityName !== item.cropName && (
                <p className="mandi-meta-line">{item.commodityName}{item.variety ? ` · ${item.variety}` : ''}</p>
              )}
              {(!item.commodityName || item.commodityName === item.cropName) && item.variety && (
                <p className="mandi-meta-line">{c.variety}: {item.variety}</p>
              )}
              <p className="market-card-location"><MapPin size={15} aria-hidden="true" />{item.mandiName}, {item.district}, {item.state}</p>
              <div className="mandi-price-grid">
                <div><span>{c.min}</span><strong>₹{item.minPricePerQuintal == null ? '—' : Number(item.minPricePerQuintal).toLocaleString('en-IN')}</strong></div>
                <div className="mandi-modal-box"><span>{c.modal}</span><strong>₹{item.modalPricePerQuintal == null ? '—' : Number(item.modalPricePerQuintal).toLocaleString('en-IN')}</strong></div>
                <div><span>{c.max}</span><strong>₹{item.maxPricePerQuintal == null ? '—' : Number(item.maxPricePerQuintal).toLocaleString('en-IN')}</strong></div>
              </div>
              <p className="mandi-meta-line"><CalendarDays size={14} aria-hidden="true" /> {c.priceDate}: <b>{item.priceDate}</b> · {c.perQuintal}</p>
              <p className="mandi-source-line">{c.source}: {item.source}</p>
            </article>
          ))}
        </div>
      )}

      {(user?.role === 'FARMER' || user?.role === 'BUYER') && myRecords.length > 0 && (
        <section className="card mandi-compare-section">
          <div className="mandi-compare-head">
            <h2><ArrowLeftRight size={18} aria-hidden="true" /> {c.compareTitle}</h2>
            <p className="mandi-meta-line">{c.compareNote}</p>
          </div>
          {comparisons.length === 0 ? (
            <p className="mandi-meta-line">{c.noCompareMatch}</p>
          ) : (
            <div className="responsive-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>{c.crop}</th>
                    <th>{c.district}</th>
                    <th>{user.role === 'FARMER' ? c.listingLabel : c.reqLabel}</th>
                    <th>{c.mandiModal}</th>
                    <th>{c.diff}</th>
                  </tr>
                </thead>
                <tbody>
                  {comparisons.map(row => (
                    <tr key={row.id}>
                      <td><b>{row.cropName}</b></td>
                      <td>{row.district} <small>({row.mandiName})</small></td>
                      <td>₹{row.yourPrice.toLocaleString('en-IN')}</td>
                      <td>₹{row.modalPrice.toLocaleString('en-IN')} {row.sample && <span className="mandi-badge mandi-badge-sample">{c.sampleBadge}</span>}</td>
                      <td className={row.diff >= 0 ? 'diff-pos' : 'diff-neg'}>
                        {row.diff >= 0 ? '+' : ''}₹{row.diff.toLocaleString('en-IN')}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </section>
  )
}
