import { useEffect, useState } from 'react'
import { ArrowRight, Check, Sprout } from 'lucide-react'
import { Link } from 'react-router-dom'
import client from '../api/client.js'
import PrivateOfferForm from '../offers/PrivateOfferForm.jsx'
import { EmptyState, SkeletonGrid } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'Explainable matches', select: 'Choose one of your records', loading: 'Finding ranked matches…',
    loadingMine: 'Loading your records…', emptyMine: 'Create a listing or requirement to see matches.',
    emptyMatches: 'No matching records found.', retry: 'Try again', score: 'Match score',
    farmer: 'Farmer', buyer: 'Buyer', listing: 'Your listing', requirement: 'Your requirement',
    details: 'Details', reasons: 'Why it matches', offer: 'Send private offer', direct: 'Show direct contact',
    contactUnavailable: 'Contact details are unavailable.', call: 'Call', whatsapp: 'WhatsApp',
    noRole: 'Matching is available for farmer and buyer accounts only.',
    privateNote: 'Offers are optional and private. You can contact the other party directly instead.',
    quintals: 'quintals', createRecord: 'Create a record', percent: 'of 100'
  },
  hi: {
    title: 'समझाए जा सकने वाले मिलान', select: 'अपना रिकॉर्ड चुनें', loading: 'रैंक किए गए मिलान खोज रहे हैं…',
    loadingMine: 'आपके रिकॉर्ड लोड हो रहे हैं…', emptyMine: 'मिलान देखने के लिए फसल सूची या मांग बनाएँ।',
    emptyMatches: 'कोई मिलान नहीं मिला।', retry: 'फिर कोशिश करें', score: 'मिलान स्कोर',
    farmer: 'किसान', buyer: 'खरीदार', listing: 'आपकी फसल सूची', requirement: 'आपकी मांग',
    details: 'विवरण', reasons: 'मिलान का कारण', offer: 'निजी प्रस्ताव भेजें', direct: 'सीधा संपर्क दिखाएँ',
    contactUnavailable: 'संपर्क जानकारी उपलब्ध नहीं है।', call: 'कॉल', whatsapp: 'WhatsApp',
    noRole: 'मिलान केवल किसान और खरीदार खातों के लिए उपलब्ध है।',
    privateNote: 'प्रस्ताव वैकल्पिक और निजी हैं। आप इसके बजाय सीधे संपर्क कर सकते हैं।',
    quintals: 'क्विंटल', createRecord: 'रिकॉर्ड बनाएँ', percent: 'में से'
  }
}

function explainReason(reason, lang) {
  if (lang !== 'hi') return reason
  let match = reason.match(/^Same crop: (.+)$/)
  if (match) return `एक ही फसल: ${match[1]}`
  match = reason.match(/^Quantity covers requirement \((.+) >= (.+) quintals\)$/)
  if (match) return `मात्रा पूरी मांग के लिए पर्याप्त है (${match[1]} ≥ ${match[2]} क्विंटल)`
  match = reason.match(/^Partial quantity available \((.+) of (.+) quintals\)$/)
  if (match) return `मांग की कुछ मात्रा उपलब्ध है (${match[1]} में से ${match[2]} क्विंटल)`
  match = reason.match(/^Same district: (.+)$/)
  if (match) return `एक ही जिला: ${match[1]}`
  if (reason === 'Moisture within buyer limit') return 'नमी खरीदार की सीमा के भीतर है'
  if (reason === 'Available before buyer required date') return 'फसल खरीदार की आवश्यक तारीख से पहले उपलब्ध है'
  return reason
}

export default function MatchingPage({ lang, user }) {
  const copy = COPY[lang] || COPY.en
  const farmerMode = user?.role === 'FARMER'
  const buyerMode = user?.role === 'BUYER'
  const supportedRole = farmerMode || buyerMode
  const myEndpoint = farmerMode ? '/api/listings/mine?page=0&size=100' : '/api/requirements/mine?page=0&size=100'
  const [records, setRecords] = useState([])
  const [selectedId, setSelectedId] = useState('')
  const [loadingMine, setLoadingMine] = useState(true)
  const [loadingMatches, setLoadingMatches] = useState(false)
  const [recordsError, setRecordsError] = useState('')
  const [matchesError, setMatchesError] = useState('')
  const [matches, setMatches] = useState([])
  const [refreshMine, setRefreshMine] = useState(0)
  const [refreshMatches, setRefreshMatches] = useState(0)
  const [offerForId, setOfferForId] = useState(null)
  const [contactFor, setContactFor] = useState(null)
  const [contactErrorFor, setContactErrorFor] = useState(null)
  const [contactBusyId, setContactBusyId] = useState(null)

  useEffect(() => {
    if (!supportedRole) {
      setLoadingMine(false)
      return undefined
    }
    let active = true
    setLoadingMine(true)
    setRecordsError('')
    client.get(myEndpoint).then(data => {
      if (!active) return
      const content = data.content || []
      setRecords(content)
      setSelectedId(current => content.some(record => String(record.id) === current)
        ? current : content.length ? String(content[0].id) : '')
    }).catch(error => {
      if (active) setRecordsError(error.message || 'Could not load your records.')
    }).finally(() => {
      if (active) setLoadingMine(false)
    })
    return () => { active = false }
  }, [myEndpoint, refreshMine, supportedRole])

  useEffect(() => {
    if (!supportedRole || !selectedId) {
      setMatches([])
      setLoadingMatches(false)
      return undefined
    }
    let active = true
    async function loadMatches() {
      setLoadingMatches(true)
      setMatchesError('')
      setOfferForId(null)
      setContactFor(null)
      setContactErrorFor(null)
      try {
        const param = farmerMode ? 'listingId' : 'requirementId'
        const found = await client.get(`/api/matches?${param}=${encodeURIComponent(selectedId)}`)
        const results = await Promise.all(found.map(async match => {
          const otherId = farmerMode ? match.requirementId : match.listingId
          const other = await client.get(`${farmerMode ? '/api/requirements/' : '/api/listings/'}${otherId}`)
          return { ...match, other }
        }))
        if (active) setMatches(results)
      } catch (error) {
        if (active) setMatchesError(error.message || 'Could not load matches.')
      } finally {
        if (active) setLoadingMatches(false)
      }
    }
    loadMatches()
    return () => { active = false }
  }, [farmerMode, refreshMatches, selectedId, supportedRole])

  async function showContact(other) {
    const id = farmerMode ? other.buyerId : other.farmerId
    setContactBusyId(id)
    setContactFor(null)
    setContactErrorFor(null)
    try {
      const data = await client.get(`/api/users/${id}/contact`)
      setContactFor({ id, data })
    } catch (error) {
      if (error.status !== 403) setContactErrorFor(id)
    } finally {
      setContactBusyId(null)
    }
  }

  if (!supportedRole) return <EmptyState title={copy.noRole} icon={Sprout} />

  const selected = records.find(record => String(record.id) === selectedId)
  const selectRecord = farmerMode ? {
    label: copy.listing,
    title: selected?.cropName,
    quantity: selected?.quantityQuintals
  } : {
    label: copy.requirement,
    title: selected?.cropName,
    quantity: selected?.requiredQuantityQuintals
  }

  return (
    <section className="matching-page">
      <div className="market-toolbar"><h2>{copy.title}</h2></div>
      <p className="hint">{copy.privateNote}</p>
      {recordsError && <div className="error-state" role="alert">{recordsError} <button type="button" onClick={() => setRefreshMine(value => value + 1)}>{copy.retry}</button></div>}
      {loadingMine ? <SkeletonGrid count={2} /> : records.length === 0 ? (
        <EmptyState title={copy.emptyMine} icon={Sprout}
          action={<Link className="button-primary" to={farmerMode ? '/marketplace/listings' : '/marketplace/requirements'}>{copy.createRecord}<ArrowRight size={17} /></Link>} />
      ) : (
        <>
          <label className="record-selector">{copy.select}
            <select value={selectedId} onChange={event => setSelectedId(event.target.value)}>
              {records.map(record => (
                <option key={record.id} value={record.id}>
                  {record.cropName} · {farmerMode ? record.quantityQuintals : record.requiredQuantityQuintals} {copy.quintals} · #{record.id}
                </option>
              ))}
            </select>
          </label>
          {selected && <p className="hint">{selectRecord.label}: {selectRecord.title} · {selectRecord.quantity} {copy.quintals}</p>}
          {matchesError && <div className="error-state" role="alert">{matchesError} <button type="button" onClick={() => setRefreshMatches(value => value + 1)}>{copy.retry}</button></div>}
          {loadingMatches ? <SkeletonGrid count={3} /> : matchesError ? null : matches.length === 0 ? (
            <EmptyState title={copy.emptyMatches} icon={Sprout} />
          ) : (
            <div className="grid">
              {matches.map((match, index) => {
                const other = match.other
                const ownerId = farmerMode ? other.buyerId : other.farmerId
                const ownerName = farmerMode ? other.buyerName : other.farmerName
                const quantity = farmerMode ? other.requiredQuantityQuintals : other.quantityQuintals
                const district = farmerMode ? other.deliveryDistrict : other.district
                const targetKey = farmerMode ? match.requirementId : match.listingId
                const targetId = other.id
                return (
                  <article className="card match-card" key={`${match.listingId}-${match.requirementId}`}>
                    <div className="marketplace-card-heading match-heading">
                      <h3>#{index + 1} · {other.cropName}</h3>
                      <div className="match-score-label"><strong>{match.score}</strong><span>/100</span></div>
                    </div>
                    <div className="match-progress" role="progressbar" aria-label={`${copy.score} ${match.score} ${copy.percent}`}
                      aria-valuemin="0" aria-valuemax="100" aria-valuenow={match.score}>
                      <span style={{ width: `${match.score}%` }} />
                    </div>
                    <p>{farmerMode ? copy.buyer : copy.farmer}: {ownerName} · {district}</p>
                    <p>{quantity} {copy.quintals}</p>
                    <h4>{copy.reasons}</h4>
                    <div className="reason-chip-list">
                      {match.reasons.map((reason, reasonIndex) => <span className="reason-chip" key={`${reasonIndex}-${reason}`}><Check size={14} />{explainReason(reason, lang)}</span>)}
                    </div>
                    <div className="market-actions">
                      <button type="button" className="secondary-button" disabled={contactBusyId === ownerId} onClick={() => showContact(other)}>{copy.direct}</button>
                      {contactFor?.id === ownerId && (
                        <>
                          {contactFor.data.mobile && <a className="btn" href={`tel:${contactFor.data.mobile}`}>{copy.call}</a>}
                          {contactFor.data.whatsappLink && <a className="btn" href={contactFor.data.whatsappLink} target="_blank" rel="noreferrer">{copy.whatsapp}</a>}
                        </>
                      )}
                      {contactErrorFor === ownerId && <span className="hint">{copy.contactUnavailable}</span>}
                      {offerForId !== targetKey && <button type="button" onClick={() => setOfferForId(targetKey)}>{copy.offer}</button>}
                    </div>
                    {offerForId === targetKey && (
                      <PrivateOfferForm
                        targetType={farmerMode ? 'requirement' : 'listing'}
                        targetId={targetId}
                        toUserId={ownerId}
                        cropName={other.cropName}
                        maxQuantity={quantity}
                        lang={lang}
                        onClose={() => setOfferForId(null)}
                      />
                    )}
                  </article>
                )
              })}
            </div>
          )}
        </>
      )}
    </section>
  )
}
