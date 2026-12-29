import { useEffect, useState } from 'react'
import { ArrowRight, HandCoins } from 'lucide-react'
import { Link } from 'react-router-dom'
import client from '../api/client.js'
import { EmptyState, SkeletonGrid, StatusBadge, notifyToast } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'Private offers', loading: 'Loading your offers…', empty: 'No sent or received offers yet.',
    sent: 'Sent', received: 'Received', listing: 'Listing', requirement: 'Requirement', crop: 'Crop',
    quantity: 'Quantity', price: 'Price / quintal', status: 'Status', message: 'Message',
    accept: 'Accept offer', reject: 'Reject', counter: 'Counter-offer', sendCounter: 'Send counter',
    cancel: 'Cancel', working: 'Updating…', retry: 'Try again', counterPrice: 'Counter price / quintal',
    counterQuantity: 'Counter quantity (quintals)', accepted: 'Offer accepted. No deal was created; both parties can confirm a deal separately.',
    noBidding: 'Offers are visible only to their participants. There is no public bidding.',
    sentNotice: 'Offer sent.', rejected: 'Offer rejected.', counterSent: 'Counter-offer sent.',
    marketplace: 'Open marketplace', counterOf: 'Counter-offer'
  },
  hi: {
    title: 'निजी प्रस्ताव', loading: 'आपके प्रस्ताव लोड हो रहे हैं…', empty: 'अभी कोई भेजा या मिला प्रस्ताव नहीं है।',
    sent: 'भेजा', received: 'मिला', listing: 'फसल सूची', requirement: 'खरीद मांग', crop: 'फसल',
    quantity: 'मात्रा', price: 'भाव / क्विंटल', status: 'स्थिति', message: 'संदेश',
    accept: 'प्रस्ताव स्वीकारें', reject: 'अस्वीकार करें', counter: 'जवाबी प्रस्ताव', sendCounter: 'जवाबी प्रस्ताव भेजें',
    cancel: 'रद्द करें', working: 'अपडेट हो रहा है…', retry: 'फिर कोशिश करें', counterPrice: 'जवाबी भाव / क्विंटल',
    counterQuantity: 'जवाबी मात्रा (क्विंटल)', accepted: 'प्रस्ताव स्वीकार हुआ। सौदा नहीं बना; दोनों पक्ष अलग से सौदे की पुष्टि कर सकते हैं।',
    noBidding: 'प्रस्ताव केवल प्रतिभागियों को दिखते हैं। कोई सार्वजनिक बोली नहीं है।',
    sentNotice: 'प्रस्ताव भेजा गया।', rejected: 'प्रस्ताव अस्वीकार हुआ।', counterSent: 'जवाबी प्रस्ताव भेजा गया।',
    marketplace: 'मार्केटप्लेस खोलें', counterOf: 'जवाबी प्रस्ताव'
  }
}

export default function OffersPage({ lang, user }) {
  const copy = COPY[lang] || COPY.en
  const [offers, setOffers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [activeCounterId, setActiveCounterId] = useState(null)
  const [counterPrice, setCounterPrice] = useState('')
  const [counterQuantity, setCounterQuantity] = useState('')
  const [counterMessage, setCounterMessage] = useState('')
  const [busyId, setBusyId] = useState(null)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    client.get('/api/offers/mine').then(data => {
      if (active) setOffers(data)
    }).catch(requestError => {
      if (active) setError(requestError.message || 'Could not load your offers.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refresh])

  async function respond(offer, action) {
    setBusyId(offer.id)
    setError('')
    setNotice('')
    try {
      await client.post(`/api/offers/${offer.id}/${action}`)
      setNotice(action === 'accept' ? copy.accepted : copy.rejected)
      notifyToast('success', action === 'accept' ? copy.accepted : copy.rejected)
      setActiveCounterId(null)
      setRefresh(value => value + 1)
    } catch (requestError) {
      setError(requestError.message || 'Could not update this offer.')
      notifyToast('error', requestError.message || 'Could not update this offer.')
    } finally {
      setBusyId(null)
    }
  }

  async function sendCounter(event, offer) {
    event.preventDefault()
    setBusyId(offer.id)
    setError('')
    setNotice('')
    try {
      await client.post(`/api/offers/${offer.id}/counter`, {
        pricePerQuintal: Number(counterPrice),
        quantityQuintals: counterQuantity === '' ? null : Number(counterQuantity),
        message: counterMessage.trim() || null
      })
      setNotice(copy.counterSent)
      notifyToast('success', copy.counterSent)
      setActiveCounterId(null)
      setRefresh(value => value + 1)
    } catch (requestError) {
      setError(requestError.message || 'Could not send this counter-offer.')
      notifyToast('error', requestError.message || 'Could not send this counter-offer.')
    } finally {
      setBusyId(null)
    }
  }

  return (
    <section className="offers-page">
      <div className="market-toolbar"><h2>{copy.title}</h2></div>
      <p className="hint">{copy.noBidding}</p>
      {notice && <p className="notice" role="status">{notice}</p>}
      {error && <div className="error-state" role="alert">{error} <button type="button" onClick={() => setRefresh(value => value + 1)}>{copy.retry}</button></div>}
      {loading ? <SkeletonGrid count={3} /> : offers.length === 0 ? (
        <EmptyState title={copy.empty} icon={HandCoins}
          action={<Link className="button-outline" to="/marketplace/listings">{copy.marketplace}<ArrowRight size={17} /></Link>} />
      ) : (
        <div className="grid">
          {offers.map(offer => {
            const incoming = offer.toUserId === user.id
            const canRespond = incoming && offer.status === 'PENDING'
            const target = offer.listingId
              ? `${copy.listing} #${offer.listingId}`
              : offer.requirementId ? `${copy.requirement} #${offer.requirementId}` : ''
            return (
              <article className="card offer-card" key={offer.id}>
                <div className="marketplace-card-heading">
                  <h3>{offer.cropName} · {incoming ? copy.received : copy.sent}</h3>
                  <StatusBadge value={offer.status} lang={lang} />
                </div>
                <p>{incoming ? offer.fromName : offer.toName} · {target}</p>
                <p>{copy.quantity}: {offer.quantityQuintals} · {copy.price}: ₹{Number(offer.pricePerQuintal).toLocaleString('en-IN')}</p>
                {offer.message && <p>{copy.message}: {offer.message}</p>}
                {offer.parentOfferId && <p className="hint">{copy.counterOf} · #{offer.parentOfferId}</p>}
                {canRespond && (
                  <div className="market-actions">
                    <button type="button" disabled={busyId === offer.id} onClick={() => respond(offer, 'accept')}>{copy.accept}</button>
                    <button type="button" className="secondary-button" disabled={busyId === offer.id} onClick={() => respond(offer, 'reject')}>{copy.reject}</button>
                    <button type="button" className="secondary-button" onClick={() => {
                      setActiveCounterId(offer.id)
                      setCounterPrice('')
                      setCounterQuantity(String(offer.quantityQuintals))
                      setCounterMessage('')
                    }}>{copy.counter}</button>
                  </div>
                )}
                {activeCounterId === offer.id && canRespond && (
                  <form className="form counter-form" onSubmit={event => sendCounter(event, offer)}>
                    <label>{copy.counterPrice}<input required type="number" min="0.01" step="any"
                      value={counterPrice} onChange={event => setCounterPrice(event.target.value)} /></label>
                    <label>{copy.counterQuantity}<input type="number" min="0.01" step="any"
                      value={counterQuantity} onChange={event => setCounterQuantity(event.target.value)} /></label>
                    <label>{copy.message}<input maxLength="500" value={counterMessage}
                      onChange={event => setCounterMessage(event.target.value)} /></label>
                    <div className="market-actions">
                      <button type="submit" disabled={busyId === offer.id}>{busyId === offer.id ? copy.working : copy.sendCounter}</button>
                      <button type="button" className="secondary-button" onClick={() => setActiveCounterId(null)}>{copy.cancel}</button>
                    </div>
                  </form>
                )}
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}
