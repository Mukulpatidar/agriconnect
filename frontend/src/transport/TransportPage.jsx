import { useEffect, useMemo, useState } from 'react'
import { MapPin, Search, Truck } from 'lucide-react'
import ContactActions from '../marketplace/ContactActions.jsx'
import client from '../api/client.js'
import { EmptyState, SkeletonGrid, StatusBadge, notifyToast } from '../ui/DesignSystem.jsx'
import { validateVehicle } from './vehicleValidation.js'

const COPY = {
  en: {
    title: 'Transport directory',
    intro: 'Find local transport providers and compare their vehicle details.',
    addVehicle: 'Add a vehicle',
    addVehicleIntro: 'Share your vehicle details with farmers and buyers.',
    vehicleType: 'Vehicle type',
    registrationNumber: 'Registration number',
    capacity: 'Load capacity (quintals)',
    serviceAreas: 'Service areas',
    rate: 'Indicative rate per km (₹)',
    save: 'Save vehicle',
    saving: 'Saving…',
    required: 'Enter a vehicle type.',
    nonNegativeNumber: 'Enter a valid number greater than or equal to zero.',
    fixErrors: 'Please correct the highlighted fields.',
    saveError: 'Could not save this vehicle. Please try again.',
    vehicleAdded: 'Vehicle added to the transport directory.',
    loadError: 'Could not load transport vehicles.',
    retry: 'Try again',
    searchTitle: 'Filter providers',
    searchVehicleType: 'Vehicle type',
    searchArea: 'Service area',
    searchTypePlaceholder: 'e.g. Pickup',
    searchAreaPlaceholder: 'e.g. Indore',
    capacityLabel: 'Capacity',
    serviceAreaLabel: 'Service areas',
    rateLabel: 'Indicative rate',
    emptyTitle: 'No vehicles found',
    emptyDescription: 'Try changing the filters or check back later.',
    loading: 'Loading transport vehicles…',
    myBookings: 'My bookings',
    noBookings: 'No transport bookings yet.',
    pickup: 'Pickup',
    delivery: 'Delivery',
    date: 'Date',
    agreedCost: 'Agreed cost',
    accept: 'Accept',
    reject: 'Reject',
    cancelBooking: 'Cancel',
    updating: 'Updating…',
    bookingUpdated: 'Booking status updated.',
    bookingError: 'Could not update booking status.'
  },
  hi: {
    title: 'परिवहन निर्देशिका',
    intro: 'स्थानीय परिवहन प्रदाता खोजें और उनके वाहन विवरण देखें।',
    addVehicle: 'वाहन जोड़ें',
    addVehicleIntro: 'किसानों और खरीदारों के साथ अपने वाहन का विवरण साझा करें।',
    vehicleType: 'वाहन का प्रकार',
    registrationNumber: 'पंजीकरण संख्या',
    capacity: 'भार क्षमता (क्विंटल)',
    serviceAreas: 'सेवा क्षेत्र',
    rate: 'अनुमानित दर प्रति किमी (₹)',
    save: 'वाहन सहेजें',
    saving: 'सहेज रहे हैं…',
    required: 'वाहन का प्रकार दर्ज करें।',
    nonNegativeNumber: 'शून्य या उससे बड़ी वैध संख्या दर्ज करें।',
    fixErrors: 'चिन्हित फ़ील्ड ठीक करें।',
    saveError: 'वाहन सहेजा नहीं जा सका। फिर कोशिश करें।',
    vehicleAdded: 'वाहन परिवहन निर्देशिका में जोड़ दिया गया।',
    loadError: 'परिवहन वाहन लोड नहीं हो सके।',
    retry: 'फिर कोशिश करें',
    searchTitle: 'प्रदाता खोजें',
    searchVehicleType: 'वाहन का प्रकार',
    searchArea: 'सेवा क्षेत्र',
    searchTypePlaceholder: 'जैसे पिकअप',
    searchAreaPlaceholder: 'जैसे इंदौर',
    capacityLabel: 'क्षमता',
    serviceAreaLabel: 'सेवा क्षेत्र',
    rateLabel: 'अनुमानित दर',
    emptyTitle: 'कोई वाहन नहीं मिला',
    emptyDescription: 'फ़िल्टर बदलें या बाद में फिर देखें।',
    loading: 'परिवहन वाहन लोड हो रहे हैं…',
    myBookings: 'मेरी बुकिंग',
    noBookings: 'अभी कोई परिवहन बुकिंग नहीं है।',
    pickup: 'पिकअप',
    delivery: 'डिलीवरी',
    date: 'तारीख',
    agreedCost: 'तय किराया',
    accept: 'स्वीकार करें',
    reject: 'अस्वीकार करें',
    cancelBooking: 'रद्द करें',
    updating: 'अपडेट हो रहा है…',
    bookingUpdated: 'बुकिंग की स्थिति अपडेट हो गई।',
    bookingError: 'बुकिंग की स्थिति अपडेट नहीं हो सकी।'
  }
}

const EMPTY_FORM = {
  vehicleType: '',
  registrationNumber: '',
  loadCapacityQuintals: '',
  serviceAreas: '',
  indicativeRatePerKm: ''
}

function optionalNumber(value) {
  return value.trim() === '' ? null : Number(value)
}

function serverFieldErrors(message, copy) {
  const allowedFields = new Set(['vehicleType', 'loadCapacityQuintals', 'indicativeRatePerKm'])
  const errors = {}
  for (const part of message.split(';')) {
    const match = part.trim().match(/^([A-Za-z]+):\s*(.+)$/)
    if (!match || !allowedFields.has(match[1])) continue
    errors[match[1]] = match[1] === 'vehicleType' ? copy.required : match[2]
  }
  return errors
}

function formatRate(rate) {
  if (rate == null) return null
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2
  }).format(rate)
}

export default function TransportPage({ lang, user }) {
  const c = COPY[lang] || COPY.en
  const isProvider = user.role === 'TRANSPORT_PROVIDER'
  const [vehicles, setVehicles] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [reload, setReload] = useState(0)
  const [form, setForm] = useState(EMPTY_FORM)
  const [fieldErrors, setFieldErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)
  const [vehicleTypeFilter, setVehicleTypeFilter] = useState('')
  const [areaFilter, setAreaFilter] = useState('')
  const [bookings, setBookings] = useState([])
  const [bookingBusyId, setBookingBusyId] = useState(null)

  useEffect(() => {
    let active = true
    client.get('/api/transport/bookings/mine')
      .then(result => {
        if (active) setBookings(Array.isArray(result) ? result : [])
      })
      .catch(() => {
        if (active) setBookings([])
      })
    return () => { active = false }
  }, [reload])

  async function updateBookingStatus(bookingId, status) {
    setBookingBusyId(bookingId)
    try {
      const updated = await client.patch(`/api/transport/bookings/${bookingId}/status?status=${status}`)
      setBookings(current => current.map(b => b.id === bookingId ? updated : b))
      notifyToast('success', c.bookingUpdated)
    } catch (error) {
      notifyToast('error', error.message || c.bookingError)
    } finally {
      setBookingBusyId(null)
    }
  }

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    client.get('/api/transport/vehicles')
      .then(result => {
        if (active) setVehicles(Array.isArray(result) ? result : [])
      })
      .catch(error => {
        if (active) setLoadError(error.message || c.loadError)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [c.loadError, reload])

  const filteredVehicles = useMemo(() => {
    const type = vehicleTypeFilter.trim().toLocaleLowerCase()
    const area = areaFilter.trim().toLocaleLowerCase()
    return vehicles.filter(vehicle =>
      (!type || vehicle.vehicleType.toLocaleLowerCase().includes(type)) &&
      (!area || (vehicle.serviceAreas || '').toLocaleLowerCase().includes(area))
    )
  }, [areaFilter, vehicleTypeFilter, vehicles])

  function updateField(event) {
    const { name, value } = event.target
    setForm(current => ({ ...current, [name]: value }))
    setFieldErrors(current => ({ ...current, [name]: undefined }))
    setFormError('')
  }

  async function submitVehicle(event) {
    event.preventDefault()
    const errors = validateVehicle(form, c)
    setFieldErrors(errors)
    setFormError('')
    if (Object.keys(errors).length) {
      setFormError(c.fixErrors)
      return
    }

    setSaving(true)
    try {
      const created = await client.post('/api/transport/vehicles', {
        vehicleType: form.vehicleType.trim(),
        registrationNumber: form.registrationNumber.trim() || null,
        loadCapacityQuintals: optionalNumber(form.loadCapacityQuintals),
        serviceAreas: form.serviceAreas.trim() || null,
        indicativeRatePerKm: optionalNumber(form.indicativeRatePerKm)
      })
      if (!created?.id) throw new Error(c.saveError)
      setVehicles(current => [created, ...current.filter(vehicle => vehicle.id !== created.id)])
      setForm({ ...EMPTY_FORM })
      setFieldErrors({})
      setFormError('')
      notifyToast('success', c.vehicleAdded)
    } catch (error) {
      const errors = serverFieldErrors(error.message || '', c)
      setFieldErrors(errors)
      const message = Object.keys(errors).length ? c.fixErrors : error.message || c.saveError
      setFormError(message)
      notifyToast('error', message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="transport-page page-stack" aria-labelledby="transport-title">
      <header className="page-heading">
        <div>
          <p className="eyebrow"><Truck aria-hidden="true" size={16} />AgriConnect</p>
          <h1 id="transport-title">{c.title}</h1>
          <p>{c.intro}</p>
        </div>
      </header>

      {isProvider && (
        <section className="card transport-form-panel" aria-labelledby="add-vehicle-title">
          <div className="section-heading">
            <h2 id="add-vehicle-title">{c.addVehicle}</h2>
            <p>{c.addVehicleIntro}</p>
          </div>
          <form className="marketplace-form" noValidate onSubmit={submitVehicle}>
            {formError && <p className="form-alert" role="alert">{formError}</p>}
            <div className="marketplace-form-grid">
              <label htmlFor="vehicleType">{c.vehicleType}
                <input id="vehicleType" name="vehicleType" value={form.vehicleType} onChange={updateField}
                  required maxLength="120" aria-invalid={Boolean(fieldErrors.vehicleType)}
                  aria-describedby={fieldErrors.vehicleType ? 'vehicleType-error' : undefined} />
                {fieldErrors.vehicleType && <span id="vehicleType-error" className="field-error">{fieldErrors.vehicleType}</span>}
              </label>
              <label htmlFor="registrationNumber">{c.registrationNumber}
                <input id="registrationNumber" name="registrationNumber" value={form.registrationNumber}
                  onChange={updateField} maxLength="80" />
              </label>
              <label htmlFor="loadCapacityQuintals">{c.capacity}
                <input id="loadCapacityQuintals" name="loadCapacityQuintals" type="number" min="0" step="0.01"
                  value={form.loadCapacityQuintals} onChange={updateField}
                  aria-invalid={Boolean(fieldErrors.loadCapacityQuintals)}
                  aria-describedby={fieldErrors.loadCapacityQuintals ? 'loadCapacityQuintals-error' : undefined} />
                {fieldErrors.loadCapacityQuintals && <span id="loadCapacityQuintals-error" className="field-error">{fieldErrors.loadCapacityQuintals}</span>}
              </label>
              <label htmlFor="serviceAreas">{c.serviceAreas}
                <input id="serviceAreas" name="serviceAreas" value={form.serviceAreas} onChange={updateField} maxLength="500" />
              </label>
              <label htmlFor="indicativeRatePerKm">{c.rate}
                <input id="indicativeRatePerKm" name="indicativeRatePerKm" type="number" min="0" step="0.01"
                  value={form.indicativeRatePerKm} onChange={updateField}
                  aria-invalid={Boolean(fieldErrors.indicativeRatePerKm)}
                  aria-describedby={fieldErrors.indicativeRatePerKm ? 'indicativeRatePerKm-error' : undefined} />
                {fieldErrors.indicativeRatePerKm && <span id="indicativeRatePerKm-error" className="field-error">{fieldErrors.indicativeRatePerKm}</span>}
              </label>
            </div>
            <button type="submit" className="button-primary" disabled={saving}>
              {saving ? c.saving : c.save}
            </button>
          </form>
        </section>
      )}

      <section className="page-stack" aria-labelledby="transport-directory-title">
        <div className="market-toolbar">
          <h2 id="transport-directory-title">{c.title}</h2>
          <span>{filteredVehicles.length}</span>
        </div>
        <div className="marketplace-filters" aria-label={c.searchTitle}>
          <label htmlFor="vehicleTypeFilter">{c.searchVehicleType}
            <span className="search-field"><Search aria-hidden="true" size={17} />
              <input id="vehicleTypeFilter" value={vehicleTypeFilter} onChange={event => setVehicleTypeFilter(event.target.value)}
                placeholder={c.searchTypePlaceholder} />
            </span>
          </label>
          <label htmlFor="areaFilter">{c.searchArea}
            <span className="search-field"><MapPin aria-hidden="true" size={17} />
              <input id="areaFilter" value={areaFilter} onChange={event => setAreaFilter(event.target.value)}
                placeholder={c.searchAreaPlaceholder} />
            </span>
          </label>
        </div>

        {loadError && <div className="inline-alert" role="alert">
          {loadError} <button type="button" className="secondary-button" onClick={() => setReload(value => value + 1)}>{c.retry}</button>
        </div>}
        {loading ? <SkeletonGrid count={3} /> : filteredVehicles.length ? (
          <div className="grid">
            {filteredVehicles.map(vehicle => (
              <article className="card transport-vehicle-card" key={vehicle.id}>
                <div className="marketplace-card-heading">
                  <h3>{vehicle.vehicleType}</h3>
                  <span className="role-label">{vehicle.providerName}</span>
                </div>
                {vehicle.registrationNumber && <p><strong>{c.registrationNumber}:</strong> {vehicle.registrationNumber}</p>}
                {vehicle.loadCapacityQuintals != null && <p><strong>{c.capacity}:</strong> {vehicle.loadCapacityQuintals}</p>}
                {vehicle.serviceAreas && <p><strong>{c.serviceAreaLabel}:</strong> {vehicle.serviceAreas}</p>}
                {formatRate(vehicle.indicativeRatePerKm) && <p><strong>{c.rateLabel}:</strong> {formatRate(vehicle.indicativeRatePerKm)}</p>}
                {vehicle.contactSharing && <ContactActions ownerId={vehicle.providerId} lang={lang} />}
              </article>
            ))}
          </div>
        ) : !loadError ? (
          <EmptyState title={c.emptyTitle} description={c.emptyDescription} icon={Truck} />
        ) : null}
      </section>

      <section className="page-stack" aria-labelledby="transport-bookings-title">
        <div className="market-toolbar">
          <h2 id="transport-bookings-title">{c.myBookings}</h2>
          <span>{bookings.length}</span>
        </div>
        {bookings.length === 0 ? (
          <EmptyState title={c.noBookings} icon={Truck} />
        ) : (
          <div className="grid">
            {bookings.map(booking => {
              const canActAsProvider = booking.providerId === user.id && booking.status === 'REQUESTED'
              const canCancelAsRequester = booking.bookedById === user.id && booking.status === 'REQUESTED'
              return (
                <article className="card transport-vehicle-card" key={booking.id}>
                  <div className="marketplace-card-heading">
                    <h3>{booking.pickupLocation} → {booking.deliveryLocation}</h3>
                    <StatusBadge value={booking.status} lang={lang} />
                  </div>
                  <p><strong>{c.pickup}:</strong> {booking.pickupLocation} · <strong>{c.delivery}:</strong> {booking.deliveryLocation}</p>
                  {booking.bookingDate && <p><strong>{c.date}:</strong> {booking.bookingDate}</p>}
                  {formatRate(booking.agreedCost) && <p><strong>{c.agreedCost}:</strong> {formatRate(booking.agreedCost)}</p>}
                  <div className="market-actions">
                    {canActAsProvider && (
                      <>
                        <button type="button" className="button-primary" disabled={bookingBusyId === booking.id}
                          onClick={() => updateBookingStatus(booking.id, 'CONFIRMED')}>
                          {bookingBusyId === booking.id ? c.updating : c.accept}
                        </button>
                        <button type="button" className="secondary-button" disabled={bookingBusyId === booking.id}
                          onClick={() => updateBookingStatus(booking.id, 'CANCELLED')}>
                          {bookingBusyId === booking.id ? c.updating : c.reject}
                        </button>
                      </>
                    )}
                    {!canActAsProvider && canCancelAsRequester && (
                      <button type="button" className="secondary-button" disabled={bookingBusyId === booking.id}
                        onClick={() => updateBookingStatus(booking.id, 'CANCELLED')}>
                        {bookingBusyId === booking.id ? c.updating : c.cancelBooking}
                      </button>
                    )}
                  </div>
                </article>
              )
            })}
          </div>
        )}
      </section>
    </section>
  )
}
