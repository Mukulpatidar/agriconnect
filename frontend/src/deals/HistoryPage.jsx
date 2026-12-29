import { useEffect, useState } from 'react'
import { ArrowLeft, ReceiptText, RefreshCw } from 'lucide-react'
import client from '../api/client.js'
import { EmptyState, notifyToast, SkeletonGrid, StatusBadge } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'My transaction history', loading: 'Loading your private history…', retry: 'Try again',
    listings: 'My listings', requirements: 'My requirements', offers: 'My offers', deals: 'My deals',
    empty: 'Nothing recorded in this section yet.', error: 'Could not load your history.',
    status: 'Status', payment: 'Payment', quantity: 'Quantity', price: 'Price / quintal',
    sent: 'Sent', received: 'Received', private: 'This history is visible only to your account.',
    total: 'Deal value', currency: '₹', back: 'Back to deals'
  },
  hi: {
    title: 'मेरे लेन-देन का इतिहास', loading: 'निजी इतिहास लोड हो रहा है…', retry: 'फिर कोशिश करें',
    listings: 'मेरी फसल सूचियाँ', requirements: 'मेरी खरीद मांग', offers: 'मेरे प्रस्ताव', deals: 'मेरे सौदे',
    empty: 'इस भाग में अभी कोई रिकॉर्ड नहीं है।', error: 'इतिहास लोड नहीं हो सका।',
    status: 'स्थिति', payment: 'भुगतान', quantity: 'मात्रा', price: 'भाव / क्विंटल',
    sent: 'भेजा', received: 'मिला', private: 'यह इतिहास केवल आपके खाते को दिखता है।',
    total: 'सौदे की राशि', currency: '₹', back: 'सौदों पर वापस जाएँ'
  }
}

function HistorySection({ title, items, renderItem, empty }) {
  return (
    <article className="history-section">
      <h3>{title}</h3>
      {items.length === 0 ? <EmptyState title={empty} icon={ReceiptText} /> : (
        <div className="grid">
          {items.map(item => <div className="history-item" key={item.id}>{renderItem(item, lang)}</div>)}
        </div>
      )}
    </article>
  )
}

export default function HistoryPage({ lang, user, onBack }) {
  const c = COPY[lang] || COPY.en
  const [history, setHistory] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    client.get('/api/history/mine').then(data => {
      if (active) setHistory(data)
    }).catch(requestError => {
      if (active) {
        setError(requestError.message || c.error)
        notifyToast('error', requestError.message || c.error)
      }
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [c.error, refresh, user.id])

  return (
    <section className="history-page">
      <div className="market-toolbar">
        <h2>{c.title}</h2>
        <div className="market-actions">
          {onBack && <button type="button" className="button-outline" onClick={onBack}><ArrowLeft size={17} />{c.back}</button>}
          <button type="button" className="button-outline" onClick={() => setRefresh(value => value + 1)}><RefreshCw size={17} />{c.retry}</button>
        </div>
      </div>
      <p className="hint">{c.private}</p>
      {loading ? <SkeletonGrid count={3} /> : error ? (
        <div className="error-state" role="alert">{error}</div>
      ) : history ? (
        <>
          <HistorySection title={c.listings} items={history.listings} empty={c.empty}
            renderItem={item => <><h4>{item.cropName}</h4><p>{c.quantity}: {item.quantityQuintals}</p><StatusBadge value={item.status} lang={lang} /><p>{item.village ? `${item.village}, ` : ''}{item.district}</p></>} />
          <HistorySection title={c.requirements} items={history.requirements} empty={c.empty}
            renderItem={item => <><h4>{item.cropName}</h4><p>{c.quantity}: {item.requiredQuantityQuintals}</p><StatusBadge value={item.status} lang={lang} /><p>{item.deliveryDistrict}</p></>} />
          <HistorySection title={c.offers} items={history.offers} empty={c.empty}
            renderItem={item => {
              const incoming = item.toUserId === user.id
              return <><h4>{item.cropName} · {incoming ? c.received : c.sent}</h4><p>{incoming ? item.fromName : item.toName}</p><p>{c.quantity}: {item.quantityQuintals} · {c.price}: {c.currency}{Number(item.pricePerQuintal).toLocaleString('en-IN')}</p><StatusBadge value={item.status} lang={lang} /></>
            }} />
          <HistorySection title={c.deals} items={history.deals} empty={c.empty}
            renderItem={item => <><h4>{item.cropName} · {item.farmerName} → {item.buyerName}</h4><p>{c.quantity}: {item.quantityQuintals} · {c.total}: {c.currency}{Number(item.totalAmount).toLocaleString('en-IN')}</p><StatusBadge value={item.status} lang={lang} /> <StatusBadge value={item.paymentStatus} lang={lang} /></>} />
        </>
      ) : null}
    </section>
  )
}
