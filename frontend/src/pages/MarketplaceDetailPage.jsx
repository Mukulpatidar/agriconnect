import { useEffect, useState } from 'react'
import { ArrowLeft, CalendarDays, MapPin, Phone, Sprout, Wheat } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import client from '../api/client.js'
import PhotoGallery from '../marketplace/PhotoGallery.jsx'
import PrivateOfferForm from '../offers/PrivateOfferForm.jsx'
import { EmptyState, notifyToast, SkeletonGrid, StatusBadge } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    listing: 'Crop listing', requirement: 'Buyer requirement', loading: 'Loading details…',
    error: 'Could not load this record.', back: 'Back to marketplace', farmer: 'Seller',
    buyer: 'Buyer', quantity: 'Quantity', price: 'Price per quintal', target: 'Target per quintal',
    quality: 'Quality', moisture: 'Moisture', village: 'Village', district: 'District',
    available: 'Available from', required: 'Required by', contact: 'Reveal contact details',
    phone: 'Call', whatsapp: 'WhatsApp', noContact: 'The owner has not enabled contact sharing.',
    offer: 'Send a private offer', direct: 'Contact directly', sellerCard: 'Contact and account',
    private: 'Your contact details are only shown when the owner has enabled sharing.',
    saveConnection: 'Save connection', connectionSaved: 'Connection saved',
    retry: 'Try again', notFound: 'This record is unavailable.'
  },
  hi: {
    listing: 'फसल सूची', requirement: 'खरीदार की माँग', loading: 'विवरण लोड हो रहे हैं…',
    error: 'यह रिकॉर्ड लोड नहीं हो सका।', back: 'मार्केटप्लेस पर लौटें', farmer: 'किसान',
    buyer: 'खरीदार', quantity: 'मात्रा', price: 'प्रति क्विंटल भाव', target: 'प्रति क्विंटल लक्ष्य',
    quality: 'गुणवत्ता', moisture: 'नमी', village: 'गाँव', district: 'जिला',
    available: 'उपलब्धता', required: 'आवश्यक तारीख', contact: 'संपर्क जानकारी दिखाएँ',
    phone: 'कॉल', whatsapp: 'WhatsApp', noContact: 'मालिक ने संपर्क साझा करने की अनुमति नहीं दी है।',
    offer: 'निजी प्रस्ताव भेजें', direct: 'सीधा संपर्क', sellerCard: 'संपर्क और खाता',
    private: 'संपर्क जानकारी तभी दिखेगी जब मालिक ने साझा करना चालू किया हो।',
    saveConnection: 'संपर्क सहेजें', connectionSaved: 'संपर्क सहेजा गया',
    retry: 'फिर कोशिश करें', notFound: 'यह रिकॉर्ड उपलब्ध नहीं है।'
  }
}

export default function MarketplaceDetailPage({ user, lang }) {
  const c = COPY[lang] || COPY.en
  const { kind, id } = useParams()
  const isListing = kind === 'listings'
  const endpoint = isListing ? '/api/listings' : '/api/requirements'
  const [item, setItem] = useState(null)
  const [contact, setContact] = useState(null)
  const [contactError, setContactError] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [contactLoading, setContactLoading] = useState(false)
  const [offerOpen, setOfferOpen] = useState(false)
  const [connectionSaved, setConnectionSaved] = useState(false)
  const [connectionBusy, setConnectionBusy] = useState(false)
  const [connectionError, setConnectionError] = useState('')
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    setContact(null)
    setContactError('')
    setConnectionSaved(false)
    setConnectionError('')
    client.get(`${endpoint}/${id}`).then(data => {
      if (active) setItem(data)
    }).catch(requestError => {
      if (active) setError(requestError.message || c.error)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [c.error, endpoint, id, refresh])

  async function revealContact() {
    const ownerId = isListing ? item.farmerId : item.buyerId
    setContactLoading(true)
    setContactError('')
    try {
      setContact(await client.get(`/api/users/${ownerId}/contact`))
    } catch (requestError) {
      setContactError(requestError.status === 403 ? c.noContact : requestError.message || c.noContact)
    } finally {
      setContactLoading(false)
    }
  }

  async function saveConnection() {
    const ownerId = isListing ? item.farmerId : item.buyerId
    setConnectionBusy(true)
    setConnectionError('')
    try {
      await client.post('/api/connections', { connectionUserId: ownerId })
      setConnectionSaved(true)
      notifyToast('success', c.connectionSaved)
    } catch (requestError) {
      setConnectionError(requestError.message || c.error)
      notifyToast('error', requestError.message || c.error)
    } finally {
      setConnectionBusy(false)
    }
  }

  if (loading) return <section className="detail-page page-stack"><SkeletonGrid count={1} /><p className="sr-only">{c.loading}</p></section>
  if (error || !item) return (
    <section className="detail-page page-stack">
      <Link to={`/marketplace/${kind}`} className="back-link"><ArrowLeft size={17} />{c.back}</Link>
      <EmptyState title={error || c.notFound} icon={Sprout}
        action={<button type="button" className="button-outline" onClick={() => setRefresh(value => value + 1)}>{c.retry}</button>} />
    </section>
  )

  const ownerId = isListing ? item.farmerId : item.buyerId
  const ownerName = isListing ? item.farmerName : item.buyerName
  const canEditPhotos = user && (user.id === ownerId || user.role === 'ADMIN')
  const location = isListing ? [item.village, item.district].filter(Boolean).join(', ') : item.deliveryDistrict
  const quantity = isListing ? item.quantityQuintals : item.requiredQuantityQuintals
  const price = isListing ? item.expectedPricePerQuintal : item.targetPricePerQuintal
  const counterpartCanOffer = isListing
    ? user.role === 'BUYER' && user.id !== ownerId
    : user.role === 'FARMER' && user.id !== ownerId
  const counterpartCanSave = (isListing && user.role === 'BUYER' || !isListing && user.role === 'FARMER')
    && user.id !== ownerId

  return (
    <section className="detail-page page-stack">
      <Link to={`/marketplace/${kind}`} className="back-link"><ArrowLeft aria-hidden="true" size={17} />{c.back}</Link>
      <div className="detail-layout">
        <article className="detail-main-card">
          <div className="detail-title-row">
            <span className="detail-crop-icon"><Wheat aria-hidden="true" size={27} /></span>
            <div><p className="eyebrow">{isListing ? c.listing : c.requirement}</p><h1>{item.cropName}</h1></div>
            <StatusBadge value={item.status} lang={lang} />
          </div>
          <div className="detail-price-row">
            <strong>₹{price == null ? '—' : Number(price).toLocaleString('en-IN')}</strong>
            <span>{isListing ? c.price : c.target}</span>
          </div>
          <div className="detail-facts">
            <div><span>{c.quantity}</span><b>{quantity} {lang === 'hi' ? 'क्विंटल' : 'quintals'}</b></div>
            <div><span>{c.district}</span><b><MapPin size={16} />{location || '—'}</b></div>
            <div><span>{c.quality}</span><b>{item.qualityNotes || '—'}</b></div>
            {isListing && <div><span>{c.moisture}</span><b>{item.moisturePercent == null ? '—' : `${item.moisturePercent}%`}</b></div>}
            <div><span>{isListing ? c.available : c.required}</span><b><CalendarDays size={16} />{isListing ? item.availableFrom || '—' : item.requiredBy || '—'}</b></div>
          </div>
          <PhotoGallery
            kind={kind}
            recordId={item.id}
            photos={item.photos || []}
            canEdit={canEditPhotos}
            lang={lang}
            onChange={nextPhotos => setItem(prev => prev ? { ...prev, photos: nextPhotos } : prev)}
          />
          {counterpartCanOffer && (
            <div className="detail-actions">
              {!offerOpen && <button type="button" className="button-primary" onClick={() => setOfferOpen(true)}>{c.offer}</button>}
              {offerOpen && <PrivateOfferForm targetType={isListing ? 'listing' : 'requirement'}
                targetId={item.id} toUserId={ownerId} cropName={item.cropName}
                maxQuantity={quantity} lang={lang} onClose={() => setOfferOpen(false)} />}
            </div>
          )}
        </article>
        <aside className="seller-card">
          <p className="eyebrow">{c.sellerCard}</p>
          <h2>{ownerName}</h2>
          <p><MapPin aria-hidden="true" size={16} />{location || '—'}</p>
          <p className="seller-privacy">{c.private}</p>
          {!contact && (
            <button type="button" className="button-outline contact-reveal" disabled={contactLoading} onClick={revealContact}>
              <Phone aria-hidden="true" size={17} />{contactLoading ? c.loading : c.contact}
            </button>
          )}
          {contact && (
            <div className="contact-buttons">
              {contact.mobile && <a className="button-primary" href={`tel:${contact.mobile}`}><Phone size={17} />{c.phone}</a>}
              {contact.whatsappLink && <a className="button-outline" href={contact.whatsappLink} target="_blank" rel="noreferrer">{c.whatsapp}</a>}
            </div>
          )}
          {contactError && <p className="field-error" role="status">{contactError}</p>}
          {counterpartCanSave && (
            <div className="seller-actions">
              <button type="button" className="button-text" disabled={connectionBusy || connectionSaved}
                onClick={saveConnection}>{connectionSaved ? c.connectionSaved : c.saveConnection}</button>
              {connectionError && <p className="field-error" role="alert">{connectionError}</p>}
            </div>
          )}
        </aside>
      </div>
    </section>
  )
}
