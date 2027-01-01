import { useEffect, useMemo, useState } from 'react'
import { ArrowRight, ClipboardList } from 'lucide-react'
import client from '../api/client.js'
import { EmptyState, formatStatus, SkeletonGrid, StatusBadge, notifyToast } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'Deals', loading: 'Loading deals…', empty: 'No deals yet. Create one manually or from an accepted offer.',
    private: 'Deal details are private to the farmer and buyer. Acceptance of an offer does not create a deal.',
    create: 'Create a deal manually', fromOffer: 'Create deal from accepted offer', manual: 'Manual deal',
    noOffers: 'No accepted offers are waiting to become deals.', providerEmpty: 'No deals are available for this transport provider.',
    partnerId: 'Other party user ID',
    crop: 'Crop', quantity: 'Quantity (quintals)', price: 'Agreed price / quintal', quality: 'Quality terms',
    moisture: 'Moisture %', location: 'Delivery location', expectedDate: 'Expected delivery date',
    paymentDate: 'Payment due date', paymentTerms: 'Payment terms', save: 'Create draft deal',
    cancel: 'Cancel', working: 'Saving…', details: 'Details', confirm: 'Confirm this deal',
    waiting: 'Waiting for the other party to confirm.', farmerConfirmed: 'Farmer confirmed',
    buyerConfirmed: 'Buyer confirmed', status: 'Status', paymentStatus: 'Payment status',
    amount: 'Deal value', payments: 'Payment records', addPayment: 'Add payment record',
    paymentAmount: 'Amount', paymentMethod: 'Method / note', paymentNote: 'Additional note',
    add: 'Record payment', noPayments: 'No payments recorded.', noGateway: 'Record-keeping only. No payment is processed or held.',
    nextStatus: 'Next status', updateStatus: 'Update status', connections: 'Saved connections',
    noConnections: 'No saved connections yet.', saveConnection: 'Save farmer/buyer connection',
    connectionId: 'Farmer or buyer user ID', connectionNote: 'Private note', saveContact: 'Save connection',
    pastDeals: 'Past deals', remove: 'Remove', acceptedOffers: 'Accepted offers',
    retry: 'Try again', error: 'Could not load deals.', supported: 'Deals are available to farmers and buyers.',
    saved: 'Connection saved.', removed: 'Connection removed.', created: 'Draft deal created.',
    confirmSuccess: 'Confirmation saved.', statusSuccess: 'Deal status updated.', paymentSuccess: 'Payment recorded.',
    pastEmpty: 'No deals with this connection.', from: 'From', to: 'To', close: 'Close',
    history: 'Transaction history', paymentProgress: 'Payment progress',
    timeline: ['Draft', 'Agreed', 'In progress', 'Completed'],
    dates: 'Expected / payment due', termsMissing: 'Not specified', currency: '₹',
    invalidPartner: 'Enter another valid user ID.',
    createError: 'Could not create the deal.',
    saveConnError: 'Could not save this connection.',
    removeConnError: 'Could not remove this connection.',
    historyConnError: 'Could not load connection history.'
  },
  hi: {
    title: 'सौदे', loading: 'सौदे लोड हो रहे हैं…', empty: 'अभी कोई सौदा नहीं है। मैन्युअल या स्वीकार किए गए प्रस्ताव से बनाएँ।',
    private: 'सौदे का विवरण केवल किसान और खरीदार देख सकते हैं। प्रस्ताव स्वीकार करने से अपने आप सौदा नहीं बनता।',
    create: 'मैन्युअल सौदा बनाएँ', fromOffer: 'स्वीकृत प्रस्ताव से सौदा बनाएँ', manual: 'मैन्युअल सौदा',
    noOffers: 'सौदे में बदलने के लिए कोई स्वीकृत प्रस्ताव नहीं है।', providerEmpty: 'इस परिवहन प्रदाता के लिए कोई सौदा उपलब्ध नहीं है।',
    partnerId: 'दूसरे पक्ष का यूज़र ID',
    crop: 'फसल', quantity: 'मात्रा (क्विंटल)', price: 'तय भाव / क्विंटल', quality: 'गुणवत्ता की शर्तें',
    moisture: 'नमी %', location: 'डिलीवरी स्थान', expectedDate: 'अनुमानित डिलीवरी तारीख',
    paymentDate: 'भुगतान की अंतिम तारीख', paymentTerms: 'भुगतान की शर्तें', save: 'ड्राफ्ट सौदा बनाएँ',
    cancel: 'रद्द करें', working: 'सहेज रहे हैं…', details: 'विवरण', confirm: 'सौदे की पुष्टि करें',
    waiting: 'दूसरे पक्ष की पुष्टि की प्रतीक्षा है।', farmerConfirmed: 'किसान ने पुष्टि की',
    buyerConfirmed: 'खरीदार ने पुष्टि की', status: 'स्थिति', paymentStatus: 'भुगतान स्थिति',
    amount: 'सौदे की कुल राशि', payments: 'भुगतान रिकॉर्ड', addPayment: 'भुगतान रिकॉर्ड जोड़ें',
    paymentAmount: 'राशि', paymentMethod: 'तरीका / नोट', paymentNote: 'अतिरिक्त नोट',
    add: 'भुगतान दर्ज करें', noPayments: 'कोई भुगतान दर्ज नहीं है।', noGateway: 'केवल रिकॉर्ड रखने के लिए। कोई भुगतान संसाधित या रोका नहीं जाता।',
    nextStatus: 'अगली स्थिति', updateStatus: 'स्थिति अपडेट करें', connections: 'सहेजे गए संपर्क',
    noConnections: 'अभी कोई संपर्क सहेजा नहीं है।', saveConnection: 'किसान/खरीदार संपर्क सहेजें',
    connectionId: 'किसान या खरीदार का यूज़र ID', connectionNote: 'निजी नोट', saveContact: 'संपर्क सहेजें',
    pastDeals: 'पिछले सौदे', remove: 'हटाएँ', acceptedOffers: 'स्वीकृत प्रस्ताव',
    retry: 'फिर कोशिश करें', error: 'सौदे लोड नहीं हो सके।', supported: 'सौदे केवल किसान और खरीदार के लिए उपलब्ध हैं।',
    saved: 'संपर्क सहेजा गया।', removed: 'संपर्क हटाया गया।', created: 'ड्राफ्ट सौदा बनाया गया।',
    confirmSuccess: 'पुष्टि सहेजी गई।', statusSuccess: 'सौदे की स्थिति अपडेट हुई।', paymentSuccess: 'भुगतान दर्ज हुआ।',
    pastEmpty: 'इस संपर्क के साथ कोई सौदा नहीं है।', from: 'से', to: 'को', close: 'बंद करें',
    history: 'लेन-देन इतिहास', paymentProgress: 'भुगतान प्रगति',
    timeline: ['मसौदा', 'सहमत', 'जारी है', 'पूरा हुआ'],
    dates: 'अनुमानित / भुगतान अंतिम तारीख', termsMissing: 'निर्दिष्ट नहीं', currency: '₹',
    invalidPartner: 'किसी दूसरे उपयोगकर्ता की सही ID दर्ज करें।',
    createError: 'सौदा बनाया नहीं जा सका।',
    saveConnError: 'संपर्क सहेजा नहीं जा सका।',
    removeConnError: 'संपर्क हटाया नहीं जा सका।',
    historyConnError: 'संपर्क का इतिहास लोड नहीं हो सका।'
  }
}

const NEXT_STATUSES = {
  DRAFT: [],
  AGREED: ['IN_PROGRESS'],
  IN_PROGRESS: ['COMPLETED', 'CANCELLED', 'DISPUTED'],
  DISPUTED: ['IN_PROGRESS', 'COMPLETED', 'CANCELLED']
}

function DealForm({ lang, user, offer, onCancel, onCreate, busy }) {
  const c = COPY[lang] || COPY.en
  const [formError, setFormError] = useState('')

  async function submit(event) {
    event.preventDefault()
    setFormError('')
    const form = new FormData(event.currentTarget)
    const terms = {
      qualityNotes: String(form.get('qualityNotes') || '').trim() || null,
      moisturePercent: form.get('moisturePercent') === '' ? null : Number(form.get('moisturePercent')),
      deliveryLocation: String(form.get('deliveryLocation') || '').trim() || null,
      expectedDeliveryDate: form.get('expectedDeliveryDate') || null,
      paymentDueDate: form.get('paymentDueDate') || null,
      paymentTerms: String(form.get('paymentTerms') || '').trim() || null
    }

    try {
      if (offer) {
        await onCreate(offer, terms)
      } else {
        const otherId = Number(form.get('otherUserId'))
        if (!Number.isSafeInteger(otherId) || otherId <= 0 || otherId === user.id) {
          setFormError(`${c.partnerId}: ${c.invalidPartner}`)
          return
        }
        await onCreate(null, {
          ...terms,
          farmerId: user.role === 'FARMER' ? user.id : otherId,
          buyerId: user.role === 'BUYER' ? user.id : otherId,
          cropName: String(form.get('cropName')).trim(),
          quantityQuintals: Number(form.get('quantityQuintals')),
          agreedPricePerQuintal: Number(form.get('agreedPricePerQuintal'))
        })
      }
    } catch (error) {
      setFormError(error.message || c.createError)
    }
  }

  return (
    <form className="card form deal-form" onSubmit={submit}>
      <div className="marketplace-card-heading">
        <h3>{offer ? c.fromOffer : c.manual}</h3>
        <button type="button" className="secondary-button" onClick={onCancel}>{c.cancel}</button>
      </div>
      {formError && <p className="error-state" role="alert">{formError}</p>}
      {!offer && (
        <label>{c.partnerId}<input name="otherUserId" type="number" min="1" required /></label>
      )}
      <div className="marketplace-form-grid">
        <label>{c.crop}<input name="cropName" required defaultValue={offer?.cropName || ''} readOnly={Boolean(offer)} /></label>
        <label>{c.quantity}<input name="quantityQuintals" type="number" min="0.01" step="any" required
          defaultValue={offer?.quantityQuintals || ''} readOnly={Boolean(offer)} /></label>
        <label>{c.price}<input name="agreedPricePerQuintal" type="number" min="0.01" step="any" required
          defaultValue={offer?.pricePerQuintal || ''} readOnly={Boolean(offer)} /></label>
        <label>{c.quality}<input name="qualityNotes" maxLength="500" /></label>
        <label>{c.moisture}<input name="moisturePercent" type="number" min="0" max="100" step="0.01" /></label>
        <label>{c.location}<input name="deliveryLocation" maxLength="300" /></label>
        <label>{c.expectedDate}<input name="expectedDeliveryDate" type="date" /></label>
        <label>{c.paymentDate}<input name="paymentDueDate" type="date" /></label>
        <label>{c.paymentTerms}<input name="paymentTerms" maxLength="500" /></label>
      </div>
      <button type="submit" disabled={busy}>{busy ? c.working : c.save}</button>
    </form>
  )
}

export default function DealsPage({ lang, user, onShowHistory }) {
  const c = COPY[lang] || COPY.en
  const canManageDeals = user.role === 'FARMER' || user.role === 'BUYER'
  const [deals, setDeals] = useState([])
  const [paymentTotals, setPaymentTotals] = useState(null)
  const [offers, setOffers] = useState([])
  const [connections, setConnections] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [formMode, setFormMode] = useState(null)
  const [busy, setBusy] = useState(false)
  const [selectedDealId, setSelectedDealId] = useState(null)
  const [detail, setDetail] = useState(null)
  const [detailError, setDetailError] = useState('')
  const [connectionError, setConnectionError] = useState('')
  const [connectionDeals, setConnectionDeals] = useState(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      client.get('/api/deals/mine'),
      client.get('/api/offers/mine'),
      client.get('/api/connections/mine')
    ]).then(([dealData, offerData, connectionData]) => {
      if (!active) return
      setDeals(dealData)
      setOffers(offerData)
      setConnections(connectionData)
    }).catch(requestError => {
      if (active) setError(requestError.message || c.error)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refresh, user.id])

  useEffect(() => {
    let active = true
    if (deals.length === 0) {
      setPaymentTotals({})
      return undefined
    }
    setPaymentTotals(null)
    Promise.all(deals.map(async deal => {
      const payments = await client.get(`/api/deals/${deal.id}/payments`)
      return [deal.id, payments.reduce((sum, payment) => sum + Number(payment.amount), 0)]
    })).then(entries => {
      if (active) setPaymentTotals(Object.fromEntries(entries))
    }).catch(requestError => {
      if (active) setError(requestError.message || c.error)
    })
    return () => { active = false }
  }, [c.error, deals])

  useEffect(() => {
    if (!selectedDealId) {
      setDetail(null)
      return
    }
    let active = true
    setDetail(null)
    setDetailError('')
    Promise.all([
      client.get(`/api/deals/${selectedDealId}`),
      client.get(`/api/deals/${selectedDealId}/payments`)
    ]).then(([dealData, paymentData]) => {
      if (active) setDetail({ deal: dealData, payments: paymentData })
    }).catch(requestError => {
      if (active) setDetailError(requestError.message || c.error)
    })
    return () => { active = false }
  }, [selectedDealId, refresh])

  const unconvertedOffers = useMemo(() => {
    const convertedIds = new Set(deals.map(deal => deal.acceptedOfferId).filter(Boolean))
    return offers.filter(offer => offer.status === 'ACCEPTED' && !convertedIds.has(offer.id))
  }, [deals, offers])

  async function createDeal(offer, values) {
    setBusy(true)
    setError('')
    try {
      const path = offer ? `/api/deals/from-offer/${offer.id}` : '/api/deals'
      const { offer: ignored, ...body } = values
      await client.post(path, body)
      setNotice(c.created)
      notifyToast('success', c.created)
      setFormMode(null)
      setRefresh(value => value + 1)
    } catch (requestError) {
      notifyToast('error', requestError.message || c.error)
      throw requestError
    } finally {
      setBusy(false)
    }
  }

  async function updateDeal(action, successMessage) {
    if (!detail?.deal) return
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await action(detail.deal)
      setNotice(successMessage)
      notifyToast('success', successMessage)
      setRefresh(value => value + 1)
      return true
    } catch (requestError) {
      setError(requestError.message || c.error)
      notifyToast('error', requestError.message || c.error)
      return false
    } finally {
      setBusy(false)
    }
  }

  async function addPayment(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const body = {
      amount: Number(form.get('amount')),
      paymentDate: form.get('paymentDate'),
      method: String(form.get('method') || '').trim() || null,
      note: String(form.get('note') || '').trim() || null
    }
    const saved = await updateDeal(deal => client.post(`/api/deals/${deal.id}/payments`, body), c.paymentSuccess)
    if (saved) formElement.reset()
  }

  async function saveConnection(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const connectionUserId = Number(form.get('connectionUserId'))
    setBusy(true)
    setConnectionError('')
    setNotice('')
    try {
      await client.post('/api/connections', {
        connectionUserId,
        note: String(form.get('note') || '').trim() || null
      })
      setNotice(c.saved)
      notifyToast('success', c.saved)
      formElement.reset()
      setRefresh(value => value + 1)
    } catch (requestError) {
      setConnectionError(requestError.message || c.saveConnError)
      notifyToast('error', requestError.message || c.saveConnError)
    } finally {
      setBusy(false)
    }
  }

  async function removeConnection(id) {
    setBusy(true)
    setConnectionError('')
    try {
      await client.delete(`/api/connections/${id}`)
      setNotice(c.removed)
      notifyToast('success', c.removed)
      setConnectionDeals(null)
      setRefresh(value => value + 1)
    } catch (requestError) {
      setConnectionError(requestError.message || c.removeConnError)
      notifyToast('error', requestError.message || c.removeConnError)
    } finally {
      setBusy(false)
    }
  }

  async function showConnectionDeals(connection) {
    setConnectionError('')
    try {
      const data = await client.get(`/api/connections/${connection.id}/deals`)
      setConnectionDeals({ connection, deals: data })
    } catch (requestError) {
      setConnectionError(requestError.message || c.historyConnError)
    }
  }

  if (!canManageDeals && user.role !== 'TRANSPORT_PROVIDER') {
    return <EmptyState title={c.supported} icon={ClipboardList} />
  }

  return (
    <section className="deals-page">
      <div className="market-toolbar">
        <h2>{c.title}</h2>
        <div className="market-actions">
          {canManageDeals && <button type="button" onClick={() => setFormMode({ offer: null })}>{c.create}</button>}
          {onShowHistory && <button type="button" className="secondary-button" onClick={onShowHistory}>{c.history}</button>}
        </div>
      </div>
      <p className="hint">{c.private} {c.noGateway}</p>
      {notice && <p className="notice" role="status">{notice}</p>}
      {error && <div className="error-state" role="alert">{error} <button type="button" onClick={() => setRefresh(value => value + 1)}>{c.retry}</button></div>}
      {loading ? <SkeletonGrid count={3} /> : deals.length === 0 ? (
        <EmptyState title={canManageDeals ? c.empty : c.providerEmpty} icon={ClipboardList}
          action={canManageDeals ? <button type="button" className="button-primary" onClick={() => setFormMode({ offer: null })}>{c.create}<ArrowRight size={17} /></button> : null} />
      ) : (
        <div className="grid">
          {deals.map(deal => {
            const steps = ['DRAFT', 'AGREED', 'IN_PROGRESS', 'COMPLETED']
            const activeStep = Math.max(0, steps.indexOf(deal.status))
            const total = Number(deal.totalAmount || 0)
            const paid = paymentTotals?.[deal.id]
            const percentPaid = paid == null || total <= 0 ? 0 : Math.min(100, Math.round((paid / total) * 100))
            return (
              <article className="deal-card" key={deal.id}>
                <div className="deal-card-heading">
                  <div><p className="eyebrow">#{deal.id}</p><h3>{deal.cropName}</h3><p>{deal.quantityQuintals} {lang === 'hi' ? 'क्विंटल' : 'quintals'}</p></div>
                  <StatusBadge value={deal.status} lang={lang} />
                </div>
                <p className="deal-participants">{deal.farmerName} <span aria-hidden="true">→</span> {deal.buyerName}</p>
                <p className="deal-price">{c.currency}{Number(deal.agreedPricePerQuintal).toLocaleString('en-IN')}<small> / {lang === 'hi' ? 'क्विंटल' : 'quintal'}</small></p>
                {steps.includes(deal.status) && (
                  <ol className="deal-timeline" aria-label={lang === 'hi' ? 'सौदे की स्थिति' : 'Deal status timeline'}>
                    {steps.map((step, index) => (
                      <li key={step} className={index < activeStep ? 'is-complete' : index === activeStep ? 'is-current' : ''}>
                        <span className="timeline-dot" /><span>{c.timeline[index]}</span>
                      </li>
                    ))}
                  </ol>
                )}
                <div className="payment-progress-copy"><span>{c.paymentProgress}</span><StatusBadge value={deal.paymentStatus} lang={lang} /></div>
                <div className="payment-progress-track" role="progressbar" aria-label={c.paymentProgress}
                  aria-valuemin="0" aria-valuemax="100" aria-valuenow={percentPaid}>
                  <span style={{ width: `${percentPaid}%` }} />
                </div>
                <p className="payment-amounts">{paid == null ? c.loading : `${c.currency}${paid.toLocaleString('en-IN')} / ${c.currency}${total.toLocaleString('en-IN')}`}</p>
                <button type="button" className="button-outline deal-details-button" onClick={() => setSelectedDealId(deal.id)}>{c.details}<ArrowRight size={17} /></button>
              </article>
            )
          })}
        </div>
      )}

      {detailError && <div className="error-state" role="alert">{detailError}</div>}
      {selectedDealId && !detail && !detailError && <p className="loading-state" role="status">{c.loading}</p>}
      {detail && (
        <article className="card deal-detail">
          <div className="marketplace-card-heading">
            <h3>{detail.deal.cropName} · #{detail.deal.id}</h3>
            <button type="button" className="secondary-button" onClick={() => setSelectedDealId(null)}>{c.close}</button>
          </div>
          <p>{detail.deal.farmerName} → {detail.deal.buyerName} · {c.status}: {formatStatus(detail.deal.status, lang)}</p>
          <p>{c.quantity}: {detail.deal.quantityQuintals} · {c.price}: {c.currency}{Number(detail.deal.agreedPricePerQuintal).toLocaleString('en-IN')} · {c.amount}: {c.currency}{Number(detail.deal.totalAmount).toLocaleString('en-IN')}</p>
          <p>{c.quality}: {detail.deal.qualityNotes || c.termsMissing} · {c.moisture}: {detail.deal.moisturePercent ?? c.termsMissing}%</p>
          <p>{c.location}: {detail.deal.deliveryLocation || c.termsMissing} · {c.dates}: {detail.deal.expectedDeliveryDate || c.termsMissing} / {detail.deal.paymentDueDate || c.termsMissing}</p>
          <p>{c.paymentTerms}: {detail.deal.paymentTerms || c.termsMissing}</p>
          <p>{c.farmerConfirmed}: {detail.deal.farmerConfirmed ? '✓' : '—'} · {c.buyerConfirmed}: {detail.deal.buyerConfirmed ? '✓' : '—'}</p>
          {detail.deal.status === 'DRAFT' && (
            <div className="market-actions">
              {!detail.deal.farmerConfirmed && user.id === detail.deal.farmerId && (
                <button type="button" disabled={busy} onClick={() => updateDeal(deal => client.post(`/api/deals/${deal.id}/confirm`), c.confirmSuccess)}>{c.confirm}</button>
              )}
              {!detail.deal.buyerConfirmed && user.id === detail.deal.buyerId && (
                <button type="button" disabled={busy} onClick={() => updateDeal(deal => client.post(`/api/deals/${deal.id}/confirm`), c.confirmSuccess)}>{c.confirm}</button>
              )}
              {(detail.deal.farmerConfirmed || detail.deal.buyerConfirmed) && <span className="hint">{c.waiting}</span>}
            </div>
          )}
          {NEXT_STATUSES[detail.deal.status]?.length > 0 && (
            <form className="market-actions" onSubmit={event => {
              event.preventDefault()
              const nextStatus = new FormData(event.currentTarget).get('status')
              updateDeal(deal => client.patch(`/api/deals/${deal.id}/status`, { status: nextStatus }), c.statusSuccess)
            }}>
              <label>{c.nextStatus}
                <select name="status" defaultValue={NEXT_STATUSES[detail.deal.status][0]}>
                  {NEXT_STATUSES[detail.deal.status].map(status => <option key={status} value={status}>{formatStatus(status, lang)}</option>)}
                </select>
              </label>
              <button type="submit" disabled={busy}>{c.updateStatus}</button>
            </form>
          )}
          <h4>{c.payments} · {formatStatus(detail.deal.paymentStatus, lang)}</h4>
          {detail.payments.length === 0 ? <p className="hint">{c.noPayments}</p> : (
            <ul>{detail.payments.map(payment => <li key={payment.id}>
              {payment.paymentDate} · {c.currency}{Number(payment.amount).toLocaleString('en-IN')} · {payment.method || c.termsMissing}
              {payment.note ? ` · ${payment.note}` : ''}
            </li>)}</ul>
          )}
          {(['AGREED', 'IN_PROGRESS', 'COMPLETED'].includes(detail.deal.status)
            && detail.deal.paymentStatus !== 'PAID') && (
            <form className="form payment-form" onSubmit={addPayment}>
              <h4>{c.addPayment}</h4>
              <div className="marketplace-form-grid">
                <label>{c.paymentAmount}<input name="amount" type="number" min="0.01" step="any" required /></label>
                <label>{c.paymentDate}<input name="paymentDate" type="date" required /></label>
                <label>{c.paymentMethod}<input name="method" maxLength="100" /></label>
                <label>{c.paymentNote}<input name="note" maxLength="500" /></label>
              </div>
              <button type="submit" disabled={busy}>{c.add}</button>
            </form>
          )}
        </article>
      )}

      {formMode && (
        <DealForm lang={lang} user={user} offer={formMode.offer} busy={busy}
          onCancel={() => setFormMode(null)}
          onCreate={async (offer, values) => {
            try {
              await createDeal(offer, values)
            } catch (requestError) {
              throw requestError
            }
          }} />
      )}

      {canManageDeals && (
        <>
          <article className="card">
            <h3>{c.acceptedOffers}</h3>
            {unconvertedOffers.length === 0 ? <p className="hint">{c.noOffers}</p> : (
              <div className="grid">
                {unconvertedOffers.map(offer => (
                  <div className="card" key={offer.id}>
                    <h4>{offer.cropName} · {offer.quantityQuintals} q · {c.currency}{Number(offer.pricePerQuintal).toLocaleString('en-IN')} / q</h4>
                    <p>{offer.fromName} → {offer.toName}</p>
                    <button type="button" onClick={() => setFormMode({ offer })}>{c.fromOffer}</button>
                  </div>
                ))}
              </div>
            )}
          </article>

          <article className="card">
            <h3>{c.connections}</h3>
            <form className="form connection-form" onSubmit={saveConnection}>
              <label>{c.connectionId}<input name="connectionUserId" type="number" min="1" required /></label>
              <label>{c.connectionNote}<input name="note" maxLength="500" /></label>
              <button type="submit" disabled={busy}>{c.saveContact}</button>
            </form>
            {connectionError && <p className="error-state" role="alert">{connectionError}</p>}
            {connections.length === 0 ? <p className="hint">{c.noConnections}</p> : (
              <div className="grid">
                {connections.map(connection => (
                  <div className="card connection-card" key={connection.id}>
                    <h4>{connection.connectionName} · {connection.connectionRole} · #{connection.connectionUserId}</h4>
                    <p>{connection.district || ''} {connection.note ? `· ${connection.note}` : ''}</p>
                    <div className="market-actions">
                      <button type="button" className="secondary-button" onClick={() => showConnectionDeals(connection)}>{c.pastDeals}</button>
                      <button type="button" className="secondary-button" disabled={busy} onClick={() => removeConnection(connection.id)}>{c.remove}</button>
                    </div>
                  </div>
                ))}
              </div>
            )}
            {connectionDeals && (
              <div className="card">
                <div className="marketplace-card-heading">
                  <h4>{c.pastDeals}: {connectionDeals.connection.connectionName}</h4>
                  <button type="button" className="secondary-button" onClick={() => setConnectionDeals(null)}>{c.close}</button>
                </div>
                {connectionDeals.deals.length === 0 ? <p className="hint">{c.pastEmpty}</p> : (
                  <ul>{connectionDeals.deals.map(deal => <li key={deal.id}>
                    {deal.cropName} · {deal.quantityQuintals} q · {formatStatus(deal.status, lang)} · {formatStatus(deal.paymentStatus, lang)}
                  </li>)}</ul>
                )}
              </div>
            )}
          </article>
        </>
      )}

      {formMode?.offer && (
        <p className="hint">{c.from}: {formMode.offer.fromName} · {c.to}: {formMode.offer.toName}</p>
      )}
    </section>
  )
}
