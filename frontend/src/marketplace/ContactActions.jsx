import { useState } from 'react'
import { MessageCircle, Phone } from 'lucide-react'
import client from '../api/client.js'

const COPY = {
  en: { reveal: 'Contact owner', call: 'Call', whatsapp: 'WhatsApp', hidden: 'Contact sharing is off.', loading: 'Loading…' },
  hi: { reveal: 'रिकॉर्ड के मालिक से संपर्क करें', call: 'कॉल', whatsapp: 'WhatsApp', hidden: 'संपर्क साझा करना बंद है।', loading: 'लोड हो रहा है…' }
}

export default function ContactActions({ ownerId, lang }) {
  const c = COPY[lang] || COPY.en
  const [contact, setContact] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function reveal() {
    setLoading(true)
    setError('')
    try {
      setContact(await client.get(`/api/users/${ownerId}/contact`))
    } catch (requestError) {
      setError(requestError.status === 403 ? c.hidden : requestError.message || c.hidden)
    } finally {
      setLoading(false)
    }
  }

  if (!contact) {
    return (
      <div className="contact-action">
        <button type="button" className="button-outline compact-action" disabled={loading} onClick={reveal}>
          <Phone aria-hidden="true" size={16} />{loading ? c.loading : c.reveal}
        </button>
        {error && <span className="field-error" role="status">{error}</span>}
      </div>
    )
  }

  return (
    <div className="contact-action">
      {contact.mobile && <a className="button-outline compact-action" href={`tel:${contact.mobile}`}><Phone aria-hidden="true" size={16} />{c.call}</a>}
      {contact.whatsappLink && <a className="button-outline compact-action" href={contact.whatsappLink} target="_blank" rel="noreferrer"><MessageCircle aria-hidden="true" size={16} />{c.whatsapp}</a>}
    </div>
  )
}
