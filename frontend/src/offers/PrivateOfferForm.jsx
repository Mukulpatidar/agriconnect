import { useState } from 'react'
import client from '../api/client.js'
import { notifyToast } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'Send a private offer', quantity: 'Quantity (quintals)', price: 'Price / quintal',
    message: 'Optional message', send: 'Send offer', cancel: 'Cancel', sending: 'Sending…',
    sent: 'Private offer sent. Direct contact is still available; no public bids are shown.'
  },
  hi: {
    title: 'निजी प्रस्ताव भेजें', quantity: 'मात्रा (क्विंटल)', price: 'भाव / क्विंटल',
    message: 'वैकल्पिक संदेश', send: 'प्रस्ताव भेजें', cancel: 'रद्द करें', sending: 'भेज रहे हैं…',
    sent: 'निजी प्रस्ताव भेज दिया गया। सीधे संपर्क का विकल्प उपलब्ध है; कोई सार्वजनिक बोली नहीं दिखाई जाती।'
  }
}

export default function PrivateOfferForm({ targetType, targetId, toUserId, cropName, maxQuantity, lang, onClose }) {
  const copy = COPY[lang] || COPY.en
  const [quantity, setQuantity] = useState(String(maxQuantity || ''))
  const [price, setPrice] = useState('')
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [sent, setSent] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      await client.post('/api/offers', {
        toUserId,
        cropName,
        quantityQuintals: Number(quantity),
        pricePerQuintal: Number(price),
        message: message.trim() || null,
        ...(targetType === 'listing' ? { listingId: targetId } : { requirementId: targetId })
      })
      setSent(true)
      notifyToast('success', copy.sent)
    } catch (requestError) {
      setError(requestError.message || 'Could not send this offer.')
      notifyToast('error', requestError.message || 'Could not send this offer.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card form private-offer-form" onSubmit={submit}>
      <h4>{copy.title} · {cropName}</h4>
      {error && <p className="error-state" role="alert">{error}</p>}
      {sent ? (
        <p className="notice" role="status">{copy.sent}</p>
      ) : (
        <>
          <label>{copy.quantity}
            <input required type="number" min="0.01" max={maxQuantity || undefined} step="any"
              value={quantity} onChange={event => setQuantity(event.target.value)} />
          </label>
          <label>{copy.price}
            <input required type="number" min="0.01" step="any" value={price}
              onChange={event => setPrice(event.target.value)} />
          </label>
          <label>{copy.message}
            <input maxLength="500" value={message} onChange={event => setMessage(event.target.value)} />
          </label>
          <button type="submit" disabled={busy}>{busy ? copy.sending : copy.send}</button>
        </>
      )}
      <button type="button" className="secondary-button" onClick={onClose}>{copy.cancel}</button>
    </form>
  )
}
