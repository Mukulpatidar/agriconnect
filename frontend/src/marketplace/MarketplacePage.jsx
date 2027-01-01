import { useEffect, useState } from 'react'
import { CalendarDays, MapPin, Search, Wheat } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import client, { resolveAssetUrl } from '../api/client.js'
import ContactActions from './ContactActions.jsx'
import PhotoGallery from './PhotoGallery.jsx'
import { EmptyState, formatStatus, SkeletonGrid, StatusBadge, notifyToast } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    listings: 'Crop listings', requirements: 'Buyer requirements', browse: 'Browse', mine: 'My records',
    createListing: 'Create listing', createRequirement: 'Create requirement', edit: 'Edit', details: 'Details',
    crop: 'Crop', district: 'District', status: 'Status', minPrice: 'Min price / quintal',
    maxPrice: 'Max price / quintal', minQuantity: 'Min quantity (quintals)', maxQuantity: 'Max quantity (quintals)',
    search: 'Search crop name', loading: 'Loading marketplace…', empty: 'No matching records found.',
    previous: 'Previous', next: 'Next', page: 'Page', of: 'of', save: 'Save', cancel: 'Cancel',
    quantity: 'Quantity (quintals)', price: 'Expected price / quintal', target: 'Target price / quintal',
    quality: 'Quality requirements / notes', moisture: 'Moisture %', village: 'Village',
    availableFrom: 'Available from', requiredBy: 'Required by', deliveryDistrict: 'Delivery district',
    owner: 'Posted by', contactUnavailable: 'Contact details are unavailable.',
    pause: 'Pause', resume: 'Resume', close: 'Close', working: 'Saving…', retry: 'Try again',
    clear: 'Clear', contact: 'Call', whatsapp: 'WhatsApp', offer: 'Make private offer',
    saveConnection: 'Save connection',     connectionSaved: 'Connection saved to your private list.', saved: 'Record saved.',
    saveError: 'Could not save this record.', actionError: 'Could not change record status.',
    fieldError: 'Check the highlighted field.',
    loadError: 'Could not load marketplace records.'
  },
  hi: {
    listings: 'फसल सूची', requirements: 'खरीदार की मांग', browse: 'देखें', mine: 'मेरे रिकॉर्ड',
    createListing: 'फसल सूची बनाएँ', createRequirement: 'खरीद मांग बनाएँ', edit: 'बदलें', details: 'विवरण',
    crop: 'फसल', district: 'जिला', status: 'स्थिति', minPrice: 'न्यूनतम भाव / क्विंटल',
    maxPrice: 'अधिकतम भाव / क्विंटल', minQuantity: 'न्यूनतम मात्रा (क्विंटल)', maxQuantity: 'अधिकतम मात्रा (क्विंटल)',
    search: 'फसल का नाम खोजें', loading: 'मार्केटप्लेस लोड हो रहा है…', empty: 'कोई रिकॉर्ड नहीं मिला।',
    previous: 'पिछला', next: 'अगला', page: 'पृष्ठ', of: 'में से', save: 'सेव करें', cancel: 'रद्द करें',
    quantity: 'मात्रा (क्विंटल)', price: 'अपेक्षित भाव / क्विंटल', target: 'लक्षित भाव / क्विंटल',
    quality: 'गुणवत्ता / नोट', moisture: 'नमी %', village: 'गाँव',
    availableFrom: 'उपलब्धता की तारीख', requiredBy: 'आवश्यक तारीख', deliveryDistrict: 'डिलीवरी जिला',
    owner: 'पोस्ट करने वाले', contactUnavailable: 'संपर्क जानकारी उपलब्ध नहीं है।',
    pause: 'रोकें', resume: 'फिर शुरू करें', close: 'बंद करें', working: 'सेव हो रहा है…', retry: 'फिर कोशिश करें',
    clear: 'साफ करें', contact: 'कॉल', whatsapp: 'WhatsApp', offer: 'निजी प्रस्ताव भेजें',
    saveConnection: 'संपर्क सहेजें',     connectionSaved: 'संपर्क आपकी निजी सूची में सहेजा गया।', saved: 'रिकॉर्ड सहेजा गया।',
    saveError: 'रिकॉर्ड सहेजा नहीं जा सका।', actionError: 'रिकॉर्ड की स्थिति नहीं बदली जा सकी।',
    fieldError: 'चिह्नित जानकारी जाँचें।',
    loadError: 'मार्केटप्लेस रिकॉर्ड लोड नहीं हो सके।'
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

function statusLabel(status, lang) {
  return formatStatus(status === 'INACTIVE' ? 'PAUSED' : status, lang)
}

export default function MarketplacePage({ kind, lang, user }) {
  const navigate = useNavigate()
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
  const [fieldErrors, setFieldErrors] = useState({})
  const [saving, setSaving] = useState(false)
  const [actionId, setActionId] = useState(null)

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
        if (active) setError(requestError.message || copy.loadError)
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
    setFieldErrors({})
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
    setFieldErrors({})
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
    setFieldErrors({})
    try {
      const payload = makePayload()
      if (editing) await client.put(`${endpoint}/${editing.id}`, payload)
      else await client.post(endpoint, payload)
      setFormOpen(false)
      setRefresh(value => value + 1)
      notifyToast('success', copy.saved)
    } catch (requestError) {
      const message = requestError.message || copy.saveError
      const fieldMatch = message.match(/^([A-Za-z]+):\s*(.+)$/)
      if (fieldMatch) setFieldErrors({ [fieldMatch[1]]: fieldMatch[2] })
      else setFormError(message)
      notifyToast('error', message)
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
      notifyToast('success', copy.saved)
    } catch (requestError) {
      const message = requestError.message || copy.actionError
      setError(message)
      notifyToast('error', message)
    } finally {
      setActionId(null)
    }
  }

  function openDetails(item) {
    navigate(`/marketplace/${listingMode ? 'listings' : 'requirements'}/${item.id}`)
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
          <label className="market-search-field"><span>{copy.crop}</span>
            <span className="search-input-wrap"><Search aria-hidden="true" size={18} />
              <input value={filters.crop} placeholder={copy.search} onChange={event => setFilters({ ...filters, crop: event.target.value })} />
            </span>
          </label>
          <label>{copy.district}<span className="location-input-wrap"><MapPin aria-hidden="true" size={16} /><input value={filters.district} onChange={event => setFilters({ ...filters, district: event.target.value })} /></span></label>
          <label>{copy.status}
            <select value={filters.status} onChange={event => setFilters({ ...filters, status: event.target.value })}>
              {statuses.map(status => <option key={status} value={status}>{statusLabel(status, lang)}</option>)}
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
            <label>{copy.crop}<input name="cropName" required maxLength="100" value={form.cropName} aria-invalid={Boolean(fieldErrors.cropName)} onChange={event => setForm({ ...form, cropName: event.target.value })} />{fieldErrors.cropName && <small className="field-error">{fieldErrors.cropName}</small>}</label>
            <label>{copy.quantity}<input name={quantityField} required type="number" min="0.01" step="any" value={form[quantityField]} aria-invalid={Boolean(fieldErrors[quantityField])} onChange={event => setForm({ ...form, [quantityField]: event.target.value })} />{fieldErrors[quantityField] && <small className="field-error">{fieldErrors[quantityField]}</small>}</label>
            <label>{listingMode ? copy.price : copy.target}<input name={priceField} type="number" min="0" step="any" value={form[priceField]} aria-invalid={Boolean(fieldErrors[priceField])} onChange={event => setForm({ ...form, [priceField]: event.target.value })} />{fieldErrors[priceField] && <small className="field-error">{fieldErrors[priceField]}</small>}</label>
            <label>{copy.quality}<input name="qualityNotes" maxLength="500" value={form.qualityNotes} onChange={event => setForm({ ...form, qualityNotes: event.target.value })} /></label>
            <label>{copy.moisture}<input name={listingMode ? 'moisturePercent' : 'maxMoisturePercent'} type="number" min="0" max="100" step="any" value={form[listingMode ? 'moisturePercent' : 'maxMoisturePercent']} aria-invalid={Boolean(fieldErrors[listingMode ? 'moisturePercent' : 'maxMoisturePercent'])} onChange={event => setForm({ ...form, [listingMode ? 'moisturePercent' : 'maxMoisturePercent']: event.target.value })} />{fieldErrors[listingMode ? 'moisturePercent' : 'maxMoisturePercent'] && <small className="field-error">{fieldErrors[listingMode ? 'moisturePercent' : 'maxMoisturePercent']}</small>}</label>
            <label>{listingMode ? copy.district : copy.deliveryDistrict}<input name={locationField} required value={form[locationField]} aria-invalid={Boolean(fieldErrors[locationField])} onChange={event => setForm({ ...form, [locationField]: event.target.value })} />{fieldErrors[locationField] && <small className="field-error">{fieldErrors[locationField]}</small>}</label>
            {listingMode && <label>{copy.village}<input name="village" value={form.village} onChange={event => setForm({ ...form, village: event.target.value })} /></label>}
            <label>{listingMode ? copy.availableFrom : copy.requiredBy}<input name={listingMode ? 'availableFrom' : 'requiredBy'} type="date" value={form[listingMode ? 'availableFrom' : 'requiredBy']} onChange={event => setForm({ ...form, [listingMode ? 'availableFrom' : 'requiredBy']: event.target.value })} /></label>
            {editing && <label>{copy.status}
              <select value={form.status} onChange={event => setForm({ ...form, status: event.target.value })}>
                {statuses.map(status => <option key={status} value={status}>{statusLabel(status, lang)}</option>)}
              </select>
            </label>}
          </div>
          <div className="filter-actions">
            <button type="submit" disabled={saving}>{saving ? copy.working : copy.save}</button>
            <button type="button" className="secondary-button" onClick={() => { setFormOpen(false); setFormError('') }}>{copy.cancel}</button>
          </div>
          {editing && (
            <PhotoGallery
              kind={listingMode ? 'listings' : 'requirements'}
              recordId={editing.id}
              photos={editing.photos || []}
              canEdit={true}
              lang={lang}
              onChange={nextPhotos => {
                setEditing(prev => prev ? { ...prev, photos: nextPhotos } : prev)
                setResult(prev => ({
                  ...prev,
                  content: (prev?.content || []).map(row => row.id === editing.id ? { ...row, photos: nextPhotos } : row)
                }))
              }}
            />
          )}
        </form>
      )}

      {error && <div className="error-state" role="alert">{error} <button type="button" onClick={() => setRefresh(value => value + 1)}>{copy.retry}</button></div>}
      {loading ? <SkeletonGrid count={3} /> : records.length === 0 ? (
        <EmptyState title={copy.empty} icon={Wheat}
          action={canManage && scope === 'mine' ? <button type="button" className="button-primary" onClick={startCreate}>{listingMode ? copy.createListing : copy.createRequirement}</button> : null} />
      ) : (
        <div className="grid">
          {records.map(item => (
            <article className="card marketplace-card" key={item.id}>
              {item.photos?.length > 0 && (
                <div className="market-card-thumb" onClick={() => openDetails(item)} role="button" tabIndex={0}
                  onKeyDown={event => { if (event.key === 'Enter' || event.key === ' ') openDetails(item) }}>
                  <img src={resolveAssetUrl(item.photos[0].photoUrl)} alt={item[cropField]} loading="lazy" />
                  {item.photos.length > 1 && <span className="market-card-thumb-count">+{item.photos.length - 1}</span>}
                </div>
              )}
              <div className="marketplace-card-heading">
                <h3>{item[cropField]}</h3><StatusBadge value={item.status} lang={lang} />
              </div>
              <p className="market-card-quantity">{item[quantityField]} {lang === 'hi' ? 'क्विंटल' : 'quintals'}</p>
              {item[priceField] != null && <p className="market-card-price">₹{Number(item[priceField]).toLocaleString('en-IN')}<small> / {lang === 'hi' ? 'क्विंटल' : 'quintal'}</small></p>}
              <p className="market-card-location"><MapPin aria-hidden="true" size={16} />{listingMode && item.village ? `${item.village}, ` : ''}{item[locationField]}</p>
              <p className="market-card-owner">{item[ownerName]}</p>
              {item.qualityNotes && <p className="market-card-quality">{copy.quality}: {item.qualityNotes}</p>}
              {(item.availableFrom || item.requiredBy) && <p className="market-card-date"><CalendarDays aria-hidden="true" size={15} />{item.availableFrom || item.requiredBy}</p>}
              <div className="market-actions">
                <button type="button" className="secondary-button" onClick={() => openDetails(item)}>{copy.details}</button>
                <ContactActions ownerId={item[ownerId]} lang={lang} />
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

    </section>
  )
}
