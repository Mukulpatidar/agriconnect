import { useEffect, useState } from 'react'
import client from '../api/client.js'
import PrivateOfferForm from '../offers/PrivateOfferForm.jsx'

const COPY = {
  en: {
    listings: 'Crop listings', requirements: 'Buyer requirements', browse: 'Browse', mine: 'My records',
    createListing: 'Create listing', createRequirement: 'Create requirement', edit: 'Edit', details: 'Details',
    crop: 'Crop', district: 'District', status: 'Status', minPrice: 'Min price / quintal',
    maxPrice: 'Max price / quintal', minQuantity: 'Min quantity (quintals)', maxQuantity: 'Max quantity (quintals)',
    search: 'Search', loading: 'Loading marketplace…', empty: 'No matching records found.',
    previous: 'Previous', next: 'Next', page: 'Page', of: 'of', save: 'Save', cancel: 'Cancel',
    quantity: 'Quantity (quintals)', price: 'Expected price / quintal', target: 'Target price / quintal',
    quality: 'Quality requirements / notes', moisture: 'Moisture %', village: 'Village',
    availableFrom: 'Available from', requiredBy: 'Required by', deliveryDistrict: 'Delivery district',
    owner: 'Posted by', contactUnavailable: 'Contact details are unavailable.',
    pause: 'Pause', resume: 'Resume', close: 'Close', working: 'Saving…', retry: 'Try again',
    clear: 'Clear', contact: 'Call', whatsapp: 'WhatsApp', offer: 'Make private offer'
  },
  hi: {
    listings: 'फसल सूची', requirements: 'खरीदार की मांग', browse: 'देखें', mine: 'मेरे रिकॉर्ड',
    createListing: 'फसल सूची बनाएँ', createRequirement: 'खरीद मांग बनाएँ', edit: 'बदलें', details: 'विवरण',
    crop: 'फसल', district: 'जिला', status: 'स्थिति', minPrice: 'न्यूनतम भाव / क्विंटल',
    maxPrice: 'अधिकतम भाव / क्विंटल', minQuantity: 'न्यूनतम मात्रा (क्विंटल)', maxQuantity: 'अधिकतम मात्रा (क्विंटल)',
    search: 'खोजें', loading: 'मार्केटप्लेस लोड हो रहा है…', empty: 'कोई रिकॉर्ड नहीं मिला।',
    previous: 'पिछला', next: 'अगला', page: 'पृष्ठ', of: 'में से', save: 'सेव करें', cancel: 'रद्द करें',
    quantity: 'मात्रा (क्विंटल)', price: 'अपेक्षित भाव / क्विंटल', target: 'लक्षित भाव / क्विंटल',
    quality: 'गुणवत्ता / नोट', moisture: 'नमी %', village: 'गाँव',
    availableFrom: 'उपलब्धता की तारीख', requiredBy: 'आवश्यक तारीख', deliveryDistrict: 'डिलीवरी जिला',
    owner: 'पोस्ट करने वाले', contactUnavailable: 'संपर्क जानकारी उपलब्ध नहीं है।',
    pause: 'रोकें', resume: 'फिर शुरू करें', close: 'बंद करें', working: 'सेव हो रहा है…', retry: 'फिर कोशिश करें',
    clear: 'साफ करें', contact: 'कॉल', whatsapp: 'WhatsApp', offer: 'निजी प्रस्ताव भेजें'
  }
}

const LISTING_STATUSES = ['AVAILABLE', 'PARTIALLY_SOLD', 'SOLD', 'INACTIVE', 'CLOSED']
const REQUIREMENT_STATUSES = ['OPEN', 'PAUSED', 'FULFILLED', 'CLOSED']
const emptyListing = {
  cropName: '', quantityQuintals: '', expectedPricePerQuintal: '', qualityNotes: '',
  moisturePercent: '', district: '', village: '', availableFrom: '', status: 'AVAILABLE'
}
const emptyRequirement = {
  cropName: '', requiredQuantityQuintals: '', targetPricePerQuintal: '', qualityNotes: '',
  maxMoisturePercent: '', deliveryDistrict: '', requiredBy: '', status: 'OPEN'
}

function optionalNumber(value) {
  return value === '' || value == null ? null : Number(value)
}

function statusLabel(status) {
  const displayStatus = status === 'INACTIVE' ? 'PAUSED' : status
  return String(displayStatus || '').replaceAll('_', ' ').toLowerCase()
}

export default function MarketplacePage({ kind, lang, user }) {
  const listingMode = kind === 'listings'
  const copy = COPY[lang] || COPY.en
  const endpoint = listingMode ? '/api/listings' : '/api/requirements'
  const ownerId = listingMode ? 'farmerId' : 'buyerId'
  const ownerName = listingMode ? 'farmerName' : 'buyerName'
  const cropField = 'cropName'
  const quantityField = listingMode ? 'quantityQuintals' : 'requiredQuantityQuintals'
  const priceField = listingMode ? 'expectedPricePerQuintal' : 'targetPricePerQuintal'
  const locationField = listingMode ? 'district' : 'deliveryDistrict'
  const statuses = listingMode ? LISTING_STATUSES : REQUIREMENT_STATUSES
  const canManage = listingMode ? user?.role === 'FARMER' : user?.role === 'BUYER'
  const [scope, setScope] = useState('browse')
  const [filters, setFilters] = useState({
    crop: '', district: '', status: listingMode ? 'AVAILABLE' : 'OPEN',
    minPrice: '', maxPrice: '', minQuantity: '', maxQuantity: ''
  })
  const [appliedFilters, setAppliedFilters] = useState(filters)
  const [page, setPage] = useState(0)
  const [result, setResult] = useState({ content: [], totalPages: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(listingMode ? emptyListing : emptyRequirement)
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)
  const [actionId, setActionId] = useState(null)
  const [detail, setDetail] = useState(null)
  const [detailError, setDetailError] = useState('')
  const [contact, setContact] = useState(null)
  const [offerOpen, setOfferOpen] = useState(false)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError('')
      try {
        const params = new URLSearchParams({ page: String(page), size: '10' })
        if (scope === 'browse') {
          if (appliedFilters.crop) params.set('crop', appliedFilters.crop)
          if (appliedFilters.district) params.set('district', appliedFilters.district)
          if (appliedFilters.status) params.set('status', appliedFilters.status)
          if (listingMode) {
            for (const key of ['minPrice', 'maxPrice', 'minQuantity', 'maxQuantity']) {
              if (appliedFilters[key] !== '') params.set(key, appliedFilters[key])
            }
          }
        }
        const path = scope === 'mine' ? `${endpoint}/mine?${params}` : `${endpoint}?${params}`
        const data = await client.get(path)
        if (active) setResult(data)
      } catch (requestError) {
        if (active) setError(requestError.message || 'Could not load marketplace records.')
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [appliedFilters, endpoint, listingMode, page, refresh, scope])

  function startCreate() {
    setEditing(null)
    setForm(listingMode ? { ...emptyListing } : { ...emptyRequirement })
    setFormError('')
    setFormOpen(true)
  }

  function startEdit(item) {
    const initial = listingMode ? {
      ...emptyListing,
      cropName: item.cropName || '',
      quantityQuintals: item.quantityQuintals ?? '',
      expectedPricePerQuintal: item.expectedPricePerQuintal ?? '',
      qualityNotes: item.qualityNotes || '',
      moisturePercent: item.moisturePercent ?? '',
      district: item.district || '',
      village: item.village || '',
      availableFrom: item.availableFrom || '',
      status: item.status
    } : {
      ...emptyRequirement,
      cropName: item.cropName || '',
      requiredQuantityQuintals: item.requiredQuantityQuintals ?? '',
      targetPricePerQuintal: item.targetPricePerQuintal ?? '',
      qualityNotes: item.qualityNotes || '',
      maxMoisturePercent: item.maxMoisturePercent ?? '',
      deliveryDistrict: item.deliveryDistrict || '',
      requiredBy: item.requiredBy || '',
      status: item.status
    }
    setEditing(item)
    setForm(initial)
    setFormError('')
    setFormOpen(true)
  }

  function makePayload(values = form) {
    if (listingMode) {
      return {
        cropName: values.cropName.trim(),
        quantityQuintals: Number(values.quantityQuintals),
        expectedPricePerQuintal: optionalNumber(values.expectedPricePerQuintal),
        qualityNotes: values.qualityNotes.trim() || null,
        moisturePercent: optionalNumber(values.moisturePercent),
        district: values.district.trim(),
        village: values.village.trim() || null,
        availableFrom: values.availableFrom || null,
        status: values.status
      }
    }
    return {
      cropName: values.cropName.trim(),
      requiredQuantityQuintals: Number(values.requiredQuantityQuintals),
      targetPricePerQuintal: optionalNumber(values.targetPricePerQuintal),
      qualityNotes: values.qualityNotes.trim() || null,
      maxMoisturePercent: optionalNumber(values.maxMoisturePercent),
      deliveryDistrict: values.deliveryDistrict.trim(),
      requiredBy: values.requiredBy || null,
      status: values.status
    }
  }

  async function saveRecord(event) {
    event.preventDefault()
    setSaving(true)
    setFormError('')
    try {
      const payload = makePayload()
      if (editing) await client.put(`${endpoint}/${editing.id}`, payload)
      else await client.post(endpoint, payload)
      setFormOpen(false)
      setRefresh(value => value + 1)
    } catch (requestError) {
      setFormError(requestError.message || 'Could not save this record.')
    } finally {
      setSaving(false)
    }
  }

  async function changeStatus(item, nextStatus) {
    setActionId(item.id)
    setError('')
    try {
      const payload = listingMode
        ? { ...makePayload({
          ...emptyListing,
          cropName: item.cropName, quantityQuintals: item.quantityQuintals,
          expectedPricePerQuintal: item.expectedPricePerQuintal ?? '',
          qualityNotes: item.qualityNotes || '', moisturePercent: item.moisturePercent ?? '',
          district: item.district, village: item.village || '', availableFrom: item.availableFrom || '',
          status: nextStatus
        }) }
        : makePayload({
          ...emptyRequirement,
          cropName: item.cropName, requiredQuantityQuintals: item.requiredQuantityQuintals,
          targetPricePerQuintal: item.targetPricePerQuintal ?? '',
          qualityNotes: item.qualityNotes || '', maxMoisturePercent: item.maxMoisturePercent ?? '',
          deliveryDistrict: item.deliveryDistrict, requiredBy: item.requiredBy || '',
          status: nextStatus
        })
      await client.put(`${endpoint}/${item.id}`, payload)
      setRefresh(value => value + 1)
      if (detail?.id === item.id) setDetail({ ...detail, status: nextStatus })
    } catch (requestError) {
      setError(requestError.message || 'Could not change record status.')
    } finally {
      setActionId(null)
    }
  }

  async function openDetails(item) {
    setDetail(item)
    setContact(null)
    setOfferOpen(false)
    setDetailError('')
    try {
      const current = await client.get(`${endpoint}/${item.id}`)
      setDetail(current)
      try {
        const sharedContact = await client.get(`/api/users/${current[ownerId]}/contact`)
        setContact(sharedContact)
      } catch (contactError) {
        if (contactError.status !== 403) setDetailError(contactError.message || 'Could not load contact details.')
      }
    } catch (requestError) {
      setDetailError(requestError.message || 'Could not load record details.')
    }
  }

  const records = result?.content || []
  const totalPages = result?.totalPages || 0

  return (
    <section className="marketplace">
      <div className="market-toolbar">
        <h2>{listingMode ? copy.listings : copy.requirements}</h2>
        <div className="market-actions">
          <button type="button" className={scope === 'browse' ? '' : 'secondary-button'} onClick={() => { setScope('browse'); setPage(0) }}>{copy.browse}</button>
          {canManage && <button type="button" className={scope === 'mine' ? '' : 'secondary-button'} onClick={() => { setScope('mine'); setPage(0) }}>{copy.mine}</button>}
          {canManage && <button type="button" onClick={startCreate}>{listingMode ? copy.createListing : copy.createRequirement}</button>}
        </div>
      </div>

      {scope === 'browse' && (
        <form className="card marketplace-filters" onSubmit={event => {
          event.preventDefault()
          setAppliedFilters({ ...filters })
          setPage(0)
        }}>
          <label>{copy.crop}<input value={filters.crop} onChange={event => setFilters({ ...filters, crop: event.target.value })} /></label>
          <label>{copy.district}<input value={filters.district} onChange={event => setFilters({ ...filters, district: event.target.value })} /></label>
          <label>{copy.status}
            <select value={filters.status} onChange={event => setFilters({ ...filters, status: event.target.value })}>
              {statuses.map(status => <option key={status} value={status}>{statusLabel(status)}</option>)}
            </select>
          </label>
          {listingMode && (
            <>
              <label>{copy.minPrice}<input type="number" min="0" step="any" value={filters.minPrice} onChange={event => setFilters({ ...filters, minPrice: event.target.value })} /></label>
              <label>{copy.maxPrice}<input type="number" min="0" step="any" value={filters.maxPrice} onChange={event => setFilters({ ...filters, maxPrice: event.target.value })} /></label>
              <label>{copy.minQuantity}<input type="number" min="0" step="any" value={filters.minQuantity} onChange={event => setFilters({ ...filters, minQuantity: event.target.value })} /></label>
              <label>{copy.maxQuantity}<input type="number" min="0" step="any" value={filters.maxQuantity} onChange={event => setFilters({ ...filters, maxQuantity: event.target.value })} /></label>
            </>
          )}
          <div className="filter-actions">
            <button type="submit">{copy.search}</button>
            <button type="button" className="secondary-button" onClick={() => {
              const cleared = { crop: '', district: '', status: listingMode ? 'AVAILABLE' : 'OPEN', minPrice: '', maxPrice: '', minQuantity: '', maxQuantity: '' }
              setFilters(cleared)
              setAppliedFilters(cleared)
              setPage(0)
            }}>{copy.clear}</button>
          </div>
        </form>
      )}

      {formOpen && (
        <form className="card form marketplace-form" onSubmit={saveRecord}>
          <h3>{editing ? copy.edit : listingMode ? copy.createListing : copy.createRequirement}</h3>
          {formError && <p className="error-state" role="alert">{formError}</p>}
          <div className="marketplace-form-grid">
            <label>{copy.crop}<input required maxLength="100" value={form.cropName} onChange={event => setForm({ ...form, cropName: event.target.value })} /></label>
            <label>{copy.quantity}<input required type="number" min="0.01" step="any" value={form[quantityField]} onChange={event => setForm({ ...form, [quantityField]: event.target.value })} /></label>
            <label>{listingMode ? copy.price : copy.target}<input type="number" min="0" step="any" value={form[priceField]} onChange={event => setForm({ ...form, [priceField]: event.target.value })} /></label>
            <label>{copy.quality}<input maxLength="500" value={form.qualityNotes} onChange={event => setForm({ ...form, qualityNotes: event.target.value })} /></label>
            <label>{copy.moisture}<input type="number" min="0" max="100" step="any" value={form[listingMode ? 'moisturePercent' : 'maxMoisturePercent']} onChange={event => setForm({ ...form, [listingMode ? 'moisturePercent' : 'maxMoisturePercent']: event.target.value })} /></label>
            <label>{listingMode ? copy.district : copy.deliveryDistrict}<input required value={form[locationField]} onChange={event => setForm({ ...form, [locationField]: event.target.value })} /></label>
            {listingMode && <label>{copy.village}<input value={form.village} onChange={event => setForm({ ...form, village: event.target.value })} /></label>}
            <label>{listingMode ? copy.availableFrom : copy.requiredBy}<input type="date" value={form[listingMode ? 'availableFrom' : 'requiredBy']} onChange={event => setForm({ ...form, [listingMode ? 'availableFrom' : 'requiredBy']: event.target.value })} /></label>
            {editing && <label>{copy.status}
              <select value={form.status} onChange={event => setForm({ ...form, status: event.target.value })}>
                {statuses.map(status => <option key={status} value={status}>{statusLabel(status)}</option>)}
              </select>
            </label>}
          </div>
          <div className="filter-actions">
            <button type="submit" disabled={saving}>{saving ? copy.working : copy.save}</button>
            <button type="button" className="secondary-button" onClick={() => { setFormOpen(false); setFormError('') }}>{copy.cancel}</button>
          </div>
        </form>
      )}

      {error && <div className="error-state" role="alert">{error} <button type="button" onClick={() => setRefresh(value => value + 1)}>{copy.retry}</button></div>}
      {loading ? <p className="loading-state" role="status">{copy.loading}</p> : records.length === 0 ? (
        <div className="card empty-state">{copy.empty}</div>
      ) : (
        <div className="grid">
          {records.map(item => (
            <article className="card marketplace-card" key={item.id}>
              <div className="marketplace-card-heading">
                <h3>{item[cropField]}</h3><span className="status-pill">{statusLabel(item.status)}</span>
              </div>
              <p>{item[quantityField]} {lang === 'hi' ? 'क्विंटल' : 'quintals'}{item[priceField] != null ? ` · ₹${Number(item[priceField]).toLocaleString('en-IN')} / quintal` : ''}</p>
              <p>{item[locationField]} · {item[ownerName]}</p>
              <div className="market-actions">
                <button type="button" className="secondary-button" onClick={() => openDetails(item)}>{copy.details}</button>
                {scope === 'mine' && canManage && (
                  <>
                    <button type="button" className="secondary-button" onClick={() => startEdit(item)}>{copy.edit}</button>
                    {item.status !== 'CLOSED' && item.status !== 'SOLD' && item.status !== 'FULFILLED' && (
                      <button type="button" className="secondary-button" disabled={actionId === item.id} onClick={() => changeStatus(item, item.status === 'INACTIVE' || item.status === 'PAUSED' ? (listingMode ? 'AVAILABLE' : 'OPEN') : (listingMode ? 'INACTIVE' : 'PAUSED'))}>
                        {item.status === 'INACTIVE' || item.status === 'PAUSED' ? copy.resume : copy.pause}
                      </button>
                    )}
                    {item.status !== 'CLOSED' && item.status !== 'SOLD' && item.status !== 'FULFILLED' && (
                      <button type="button" className="secondary-button" disabled={actionId === item.id} onClick={() => changeStatus(item, 'CLOSED')}>{copy.close}</button>
                    )}
                  </>
                )}
              </div>
            </article>
          ))}
        </div>
      )}

      {!loading && totalPages > 1 && (
        <div className="pagination">
          <button type="button" className="secondary-button" disabled={page <= 0} onClick={() => setPage(value => value - 1)}>{copy.previous}</button>
          <span>{copy.page} {page + 1} {copy.of} {totalPages}</span>
          <button type="button" className="secondary-button" disabled={page + 1 >= totalPages} onClick={() => setPage(value => value + 1)}>{copy.next}</button>
        </div>
      )}

      {detail && (
        <article className="card marketplace-detail">
          <div className="marketplace-card-heading">
            <h3>{detail[cropField]} — {copy.details}</h3>
            <button type="button" className="secondary-button" onClick={() => { setDetail(null); setContact(null); setDetailError('') }}>{copy.cancel}</button>
          </div>
          <p>{copy.owner}: {detail[ownerName]}</p>
          <p>{listingMode ? `${detail.village ? `${detail.village}, ` : ''}${detail.district}` : detail.deliveryDistrict}</p>
          <p>{detail[quantityField]} {lang === 'hi' ? 'क्विंटल' : 'quintals'} · {statusLabel(detail.status)}</p>
          {detail.qualityNotes && <p>{copy.quality}: {detail.qualityNotes}</p>}
          {detailError && <p className="hint" role="status">{detailError}</p>}
          {contact && (
            <div className="market-actions">
              {contact.mobile && <a className="btn" href={`tel:${contact.mobile}`}>{copy.contact}</a>}
              {contact.whatsappLink && <a className="btn" href={contact.whatsappLink} target="_blank" rel="noreferrer">{copy.whatsapp}</a>}
            </div>
          )}
          {!contact && !detailError && <p className="hint">{copy.contactUnavailable}</p>}
          {((listingMode && user?.role === 'BUYER' && user.id !== detail.farmerId)
            || (!listingMode && user?.role === 'FARMER' && user.id !== detail.buyerId)) && (
            <div className="offer-actions">
              {!offerOpen && <button type="button" className="secondary-button" onClick={() => setOfferOpen(true)}>{copy.offer}</button>}
              {offerOpen && <PrivateOfferForm
                targetType={listingMode ? 'listing' : 'requirement'}
                targetId={detail.id}
                toUserId={listingMode ? detail.farmerId : detail.buyerId}
                cropName={detail.cropName}
                maxQuantity={listingMode ? detail.quantityQuintals : detail.requiredQuantityQuintals}
                lang={lang}
                onClose={() => setOfferOpen(false)}
              />}
            </div>
          )}
        </article>
      )}
    </section>
  )
}
