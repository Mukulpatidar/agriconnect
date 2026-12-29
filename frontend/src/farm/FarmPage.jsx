import { useEffect, useMemo, useRef, useState } from 'react'
import { Activity, ArrowLeft, CalendarDays, Check, CircleAlert, ClipboardList, Mic, MicOff, Pencil, Plus, Sprout, Trash2, TrendingDown, TrendingUp, Wheat } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import client from '../api/client.js'
import { EmptyState, SkeletonGrid, notifyToast } from '../ui/DesignSystem.jsx'

const CATEGORIES = ['LAND_PREPARATION', 'SEEDS', 'FERTILIZER', 'PESTICIDE', 'LABOUR', 'IRRIGATION', 'HARVESTING', 'TRANSPORT', 'OTHER']

const COPY = {
  en: {
    title: 'Farm records', subtitle: 'Keep simple season, expense, harvest, and treatment records.',
    newSeason: 'Create crop season', crop: 'Crop', season: 'Season name', year: 'Year', sowingDate: 'Sowing date',
    landSize: 'Land size', landUnit: 'Unit', acre: 'Acre', bigha: 'Bigha', estimatedRevenue: 'Estimated income (optional)',
    createSeason: 'Save season', seasons: 'My crop seasons', compare: 'Season comparison',
    noSeasons: 'No crop seasons yet.', createFirst: 'Create your first season to begin farm records.',
    loading: 'Loading farm records…', loadError: 'Could not load farm records.', retry: 'Try again',
    totalIncome: 'Actual income', expectedIncome: 'Estimated income', expenses: 'Total expenses',
    profit: 'Profit / loss', incomplete: 'Incomplete data — this is not an exact profit figure.',
    missingSales: 'Add a harvest/sale entry to calculate profit.', missingExpenses: 'Add expense records to calculate profit.',
    incompleteSeason: 'Incomplete', completeSeason: 'Calculated from recorded income and expenses',
    details: 'Season details', back: 'All seasons', yearLabel: 'Season year',
    sowing: 'Sowing date', land: 'Land area', expensesTitle: 'Expenses', addExpense: 'Add expense',
    editExpense: 'Edit expense', saveExpense: 'Save expense', updateExpense: 'Update expense', cancel: 'Cancel',
    category: 'Category', amount: 'Amount (₹)', date: 'Date', note: 'Note', actions: 'Actions',
    noExpenses: 'No expenses recorded for this season.', categoryTotals: 'Category totals',
    salesTitle: 'Harvest and sales', addSale: 'Add sale', quantitySold: 'Quantity sold (quintals)',
    price: 'Price per quintal (₹)', buyerNote: 'Buyer note', income: 'Income', noSales: 'No sales recorded yet.',
    fertilizerTitle: 'Fertilizer history', addFertilizer: 'Add fertilizer record', product: 'Product',
    quantity: 'Quantity', observation: 'Farmer observation', cost: 'Cost (₹)', noFertilizers: 'No fertilizer records yet.',
    treatmentTitle: 'Disease and pesticide treatments', addTreatment: 'Add treatment record',
    disease: 'Disease or pest observed', treatment: 'Treatment / product', observedDate: 'Observation date',
    applicationDate: 'Treatment date', noTreatments: 'No treatment records yet.',
    voiceTitle: 'Voice expense entry', voiceHelp: 'Say an expense in Hindi or English. Review and edit every parsed field before saving.',
    startListening: 'Start speaking', listening: 'Listening…', stopListening: 'Stop listening',
    typedFallback: 'Microphone speech recognition is unavailable. Type the same sentence below to prepare an expense.',
    transcript: 'Say or type an expense', parse: 'Review expense', parsing: 'Preparing review…',
    voiceError: 'Could not recognize speech. Try again or type the sentence.',
    confirmation: 'Review before saving', parsedCrop: 'Detected crop', confirmSave: 'Confirm and save expense',
    voiceSaved: 'Confirmed expense saved.', expenseSaved: 'Expense saved.', expenseUpdated: 'Expense updated.',
    expenseDeleted: 'Expense deleted.', saleSaved: 'Sale recorded.', fertilizerSaved: 'Fertilizer record saved.',
    treatmentSaved: 'Treatment record saved.', seasonSaved: 'Season created.',
    delete: 'Delete', edit: 'Edit', deleteConfirm: 'Delete this expense record?',
    saveSale: 'Save sale', saveFertilizer: 'Save fertilizer record', saveTreatment: 'Save treatment record',
    requestError: 'The request could not be completed.', required: 'Required',
    categories: {
      LAND_PREPARATION: 'Land preparation', SEEDS: 'Seeds', FERTILIZER: 'Fertilizer',
      PESTICIDE: 'Pesticide / treatment', LABOUR: 'Labour', IRRIGATION: 'Irrigation',
      HARVESTING: 'Harvesting', TRANSPORT: 'Transport', OTHER: 'Other'
    }
  },
  hi: {
    title: 'खेत का हिसाब', subtitle: 'मौसम, खर्च, बिक्री और उपचार का सरल रिकॉर्ड रखें।',
    newSeason: 'फसल का मौसम बनाएँ', crop: 'फसल', season: 'मौसम का नाम', year: 'वर्ष',
    sowingDate: 'बुवाई की तारीख', landSize: 'जमीन का क्षेत्रफल', landUnit: 'इकाई',
    acre: 'एकड़', bigha: 'बीघा', estimatedRevenue: 'अनुमानित आय (वैकल्पिक)',
    createSeason: 'मौसम सहेजें', seasons: 'मेरे फसल मौसम', compare: 'मौसम की तुलना',
    noSeasons: 'अभी कोई फसल मौसम नहीं है।', createFirst: 'खेत का रिकॉर्ड शुरू करने के लिए पहला मौसम बनाएँ।',
    loading: 'खेत का रिकॉर्ड लोड हो रहा है…', loadError: 'खेत का रिकॉर्ड लोड नहीं हो सका।',
    retry: 'फिर कोशिश करें', totalIncome: 'वास्तविक आय', expectedIncome: 'अनुमानित आय',
    expenses: 'कुल खर्च', profit: 'लाभ / हानि',
    incomplete: 'जानकारी अधूरी है — यह सटीक लाभ का आँकड़ा नहीं है।',
    missingSales: 'लाभ निकालने के लिए फसल बिक्री दर्ज करें।',
    missingExpenses: 'लाभ निकालने के लिए खर्च दर्ज करें।',
    incompleteSeason: 'अधूरा', completeSeason: 'दर्ज आय और खर्च से गणना',
    details: 'मौसम का विवरण', back: 'सभी मौसम', yearLabel: 'मौसम का वर्ष',
    sowing: 'बुवाई की तारीख', land: 'जमीन का क्षेत्र', expensesTitle: 'खर्च',
    addExpense: 'खर्च जोड़ें', editExpense: 'खर्च बदलें', saveExpense: 'खर्च सहेजें',
    updateExpense: 'खर्च अपडेट करें', cancel: 'रद्द करें', category: 'श्रेणी',
    amount: 'राशि (₹)', date: 'तारीख', note: 'नोट', actions: 'काम',
    noExpenses: 'इस मौसम के लिए कोई खर्च दर्ज नहीं है।', categoryTotals: 'श्रेणी के अनुसार खर्च',
    salesTitle: 'कटाई और बिक्री', addSale: 'बिक्री दर्ज करें', quantitySold: 'बेची गई मात्रा (क्विंटल)',
    price: 'प्रति क्विंटल कीमत (₹)', buyerNote: 'खरीदार के बारे में नोट', income: 'आय',
    noSales: 'अभी कोई बिक्री दर्ज नहीं है।', fertilizerTitle: 'खाद का इतिहास',
    addFertilizer: 'खाद का रिकॉर्ड जोड़ें', product: 'उत्पाद', quantity: 'मात्रा',
    observation: 'किसान की टिप्पणी', cost: 'खर्च (₹)', noFertilizers: 'अभी खाद का रिकॉर्ड नहीं है।',
    treatmentTitle: 'रोग और कीटनाशक उपचार', addTreatment: 'उपचार का रिकॉर्ड जोड़ें',
    disease: 'देखा गया रोग या कीट', treatment: 'उपचार / उत्पाद', observedDate: 'देखने की तारीख',
    applicationDate: 'उपचार की तारीख', noTreatments: 'अभी उपचार का रिकॉर्ड नहीं है।',
    voiceTitle: 'बोलकर खर्च दर्ज करें',
    voiceHelp: 'हिंदी या अंग्रेज़ी में खर्च बोलें। सहेजने से पहले हर जानकारी जाँचें और बदलें।',
    startListening: 'बोलना शुरू करें', listening: 'सुन रहे हैं…', stopListening: 'सुनना रोकें',
    typedFallback: 'माइक्रोफ़ोन की आवाज़ पहचान उपलब्ध नहीं है। खर्च का वाक्य नीचे लिखें।',
    transcript: 'खर्च बोलें या लिखें', parse: 'खर्च की समीक्षा करें', parsing: 'तैयार हो रहा है…',
    voiceError: 'आवाज़ समझ नहीं आई। फिर कोशिश करें या वाक्य लिखें।',
    confirmation: 'सहेजने से पहले जाँचें', parsedCrop: 'पहचानी गई फसल',
    confirmSave: 'पुष्टि करके खर्च सहेजें', voiceSaved: 'पुष्टि किया खर्च सहेजा गया।',
    expenseSaved: 'खर्च सहेजा गया।', expenseUpdated: 'खर्च अपडेट हुआ।', expenseDeleted: 'खर्च हटाया गया।',
    saleSaved: 'बिक्री दर्ज हुई।', fertilizerSaved: 'खाद का रिकॉर्ड सहेजा गया।',
    treatmentSaved: 'उपचार का रिकॉर्ड सहेजा गया।', seasonSaved: 'मौसम बनाया गया।',
    delete: 'हटाएँ', edit: 'बदलें', deleteConfirm: 'क्या यह खर्च रिकॉर्ड हटाना है?',
    saveSale: 'बिक्री सहेजें', saveFertilizer: 'खाद का रिकॉर्ड सहेजें',
    saveTreatment: 'उपचार का रिकॉर्ड सहेजें', requestError: 'अनुरोध पूरा नहीं हो सका।',
    required: 'ज़रूरी',
    categories: {
      LAND_PREPARATION: 'जमीन की तैयारी', SEEDS: 'बीज', FERTILIZER: 'खाद',
      PESTICIDE: 'कीटनाशक / उपचार', LABOUR: 'मजदूरी', IRRIGATION: 'सिंचाई',
      HARVESTING: 'कटाई', TRANSPORT: 'परिवहन', OTHER: 'अन्य'
    }
  }
}

function localDate(){
  const date=new Date()
  return `${date.getFullYear()}-${String(date.getMonth()+1).padStart(2,'0')}-${String(date.getDate()).padStart(2,'0')}`
}

function money(value,lang){
  if(value==null) return '—'
  return new Intl.NumberFormat(lang==='hi'?'hi-IN':'en-IN',{
    style:'currency',currency:'INR',maximumFractionDigits:0
  }).format(Number(value)||0)
}

function errorText(error,copy){
  return error?.message||copy.requestError
}

function localizedIncompleteReasons(summary,copy){
  const translations={
    'No sale income recorded':copy.missingSales,
    'No expenses recorded':copy.missingExpenses
  }
  return (summary.incompletenessReason||'').split(';')
    .map(reason=>translations[reason.trim()])
    .filter(Boolean)
    .join(' ')
}

function StatCard({icon:Icon,label,value,detail,tone='green'}){
  return (
    <article className={`farm-stat farm-stat-${tone}`}>
      <span className="farm-stat-icon"><Icon aria-hidden="true" size={20}/></span>
      <span className="farm-stat-label">{label}</span>
      <strong>{value}</strong>
      {detail&&<small>{detail}</small>}
    </article>
  )
}

function SeasonList({lang}){
  const c=COPY[lang]||COPY.en
  const [seasons,setSeasons]=useState([])
  const [summary,setSummary]=useState(null)
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [saving,setSaving]=useState(false)
  const [refresh,setRefresh]=useState(0)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    Promise.all([client.get('/api/farm/crop-seasons/mine'),client.get('/api/farm/summary')])
      .then(([seasonData,summaryData])=>{
        if(active){setSeasons(seasonData);setSummary(summaryData)}
      })
      .catch(requestError=>{if(active)setError(errorText(requestError,c))})
      .finally(()=>{if(active)setLoading(false)})
    return ()=>{active=false}
  },[c,refresh])

  async function createSeason(event){
    event.preventDefault()
    const form=event.currentTarget
    const data=new FormData(form)
    setSaving(true);setError('')
    const estimated=String(data.get('estimatedRevenue')).trim()
    try{
      await client.post('/api/farm/crop-seasons',{
        cropName:String(data.get('cropName')).trim(),
        seasonLabel:String(data.get('seasonLabel')).trim(),
        seasonYear:Number(data.get('seasonYear')),
        sowingDate:data.get('sowingDate'),
        landSize:Number(data.get('landSize')),
        landUnit:data.get('landUnit'),
        estimatedRevenue:estimated?Number(estimated):null
      })
      form.reset()
      notifyToast('success',c.seasonSaved)
      setRefresh(value=>value+1)
    }catch(requestError){
      setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))
    }finally{setSaving(false)}
  }

  const summaries=useMemo(()=>new Map((summary?.seasons||[]).map(item=>[item.cropSeasonId,item])),[summary])
  if(loading)return <SkeletonGrid count={3}/>
  if(error&&!seasons.length)return <div className="farm-alert" role="alert">{error}<button type="button" className="button-outline" onClick={()=>setRefresh(value=>value+1)}>{c.retry}</button></div>

  return (
    <section className="farm-page page-stack">
      <header className="farm-page-heading">
        <span className="farm-heading-icon"><Sprout aria-hidden="true" size={25}/></span>
        <div><p className="eyebrow">{c.title}</p><h1>{c.subtitle}</h1></div>
      </header>

      {error&&<p className="farm-alert" role="alert">{error}</p>}

      <section className="farm-panel">
        <div className="farm-section-title"><Plus aria-hidden="true" size={20}/><h2>{c.newSeason}</h2></div>
        <form className="farm-form-grid" onSubmit={createSeason}>
          <label>{c.crop}<input name="cropName" maxLength="120" required/></label>
          <label>{c.season}<input name="seasonLabel" maxLength="120" required/></label>
          <label>{c.year}<input name="seasonYear" type="number" min="1900" max="2200" defaultValue={new Date().getFullYear()} required/></label>
          <label>{c.sowingDate}<input name="sowingDate" type="date" required/></label>
          <label>{c.landSize}<input name="landSize" type="number" min="0.01" step="0.01" required/></label>
          <label>{c.landUnit}<select name="landUnit" defaultValue="ACRE"><option value="ACRE">{c.acre}</option><option value="BIGHA">{c.bigha}</option></select></label>
          <label>{c.estimatedRevenue}<input name="estimatedRevenue" type="number" min="0" step="0.01"/></label>
          <div className="farm-form-actions"><button className="button-primary" type="submit" disabled={saving}><Plus size={17}/>{saving?c.loading:c.createSeason}</button></div>
        </form>
      </section>

      {summary&&<section className="farm-summary-section">
        <div className="farm-section-title"><Activity aria-hidden="true" size={20}/><h2>{c.compare}</h2></div>
        <div className="farm-summary-grid">
          <StatCard icon={TrendingUp} label={c.totalIncome} value={money(summary.actualRevenue,lang)} detail={`${c.expectedIncome}: ${money(summary.estimatedRevenue,lang)}`}/>
          <StatCard icon={ClipboardList} label={c.expenses} value={money(summary.totalExpenses,lang)} tone="amber"/>
          <StatCard icon={summary.netResult!=null&&Number(summary.netResult)<0?TrendingDown:TrendingUp}
            label={c.profit} value={summary.complete?money(summary.netResult,lang):c.incompleteSeason}
            detail={summary.complete?c.completeSeason:c.incomplete} tone={summary.complete?'green':'amber'}/>
        </div>
        {!summary.complete&&<p className="farm-incomplete-warning"><CircleAlert size={18}/>{c.incomplete}</p>}
      </section>}

      <section>
        <div className="farm-section-title"><Wheat aria-hidden="true" size={20}/><h2>{c.seasons}</h2></div>
        {!seasons.length
          ? <EmptyState title={c.noSeasons} description={c.createFirst} icon={Sprout}/>
          : <div className="farm-season-grid">{seasons.map(season=>{
            const result=summaries.get(season.id)
            return <Link className="farm-season-card" to={`/farm/seasons/${season.id}`} key={season.id}>
              <span className="farm-season-icon"><Wheat size={21}/></span>
              <div className="farm-season-title"><h3>{season.cropName}</h3><span>{season.seasonLabel} · {season.seasonYear}</span></div>
              <p>{c.land}: {season.landSize} {season.landUnit==='BIGHA'?c.bigha:c.acre}</p>
              <div className="farm-season-result">
                <span>{c.expenses}: {money(result?.totalExpenses,lang)}</span>
                <strong>{result?.complete?money(result.netResult,lang):c.incompleteSeason}</strong>
              </div>
            </Link>
          })}</div>}
      </section>
    </section>
  )
}

function SeasonDetail({lang,seasonId}){
  const c=COPY[lang]||COPY.en
  const [season,setSeason]=useState(null)
  const [summary,setSummary]=useState(null)
  const [expenses,setExpenses]=useState([])
  const [sales,setSales]=useState([])
  const [fertilizers,setFertilizers]=useState([])
  const [treatments,setTreatments]=useState([])
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [refresh,setRefresh]=useState(0)
  const [editingExpense,setEditingExpense]=useState(null)
  const [saving,setSaving]=useState(false)
  const [voiceText,setVoiceText]=useState('')
  const [voiceDraft,setVoiceDraft]=useState(null)
  const [voiceBusy,setVoiceBusy]=useState(false)
  const [voiceError,setVoiceError]=useState('')
  const [listening,setListening]=useState(false)
  const recognitionRef=useRef(null)
  const SpeechRecognition=typeof window==='undefined'?null:(window.SpeechRecognition||window.webkitSpeechRecognition)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    Promise.all([
      client.get(`/api/farm/crop-seasons/${seasonId}`),
      client.get(`/api/farm/crop-seasons/${seasonId}/summary`),
      client.get(`/api/farm/crop-seasons/${seasonId}/expenses`),
      client.get(`/api/farm/crop-seasons/${seasonId}/sales`),
      client.get(`/api/farm/crop-seasons/${seasonId}/fertilizers`),
      client.get(`/api/farm/crop-seasons/${seasonId}/treatments`)
    ]).then(([seasonData,summaryData,expenseData,saleData,fertilizerData,treatmentData])=>{
      if(active){
        setSeason(seasonData);setSummary(summaryData);setExpenses(expenseData);setSales(saleData)
        setFertilizers(fertilizerData);setTreatments(treatmentData)
      }
    }).catch(requestError=>{if(active)setError(errorText(requestError,c))})
      .finally(()=>{if(active)setLoading(false)})
    return ()=>{
      active=false
      if(recognitionRef.current){recognitionRef.current.onresult=null;recognitionRef.current.stop();recognitionRef.current=null}
    }
  },[c,refresh,seasonId])

  async function refreshData(){
    setRefresh(value=>value+1)
  }

  async function saveExpense(event){
    event.preventDefault()
    const form=event.currentTarget
    const data=new FormData(form)
    const payload={category:data.get('category'),amount:Number(data.get('amount')),
      expenseDate:data.get('expenseDate'),note:String(data.get('note')||'').trim()||null}
    setSaving(true);setError('')
    try{
      if(editingExpense) await client.put(`/api/farm/crop-seasons/${seasonId}/expenses/${editingExpense.id}`,payload)
      else await client.post(`/api/farm/crop-seasons/${seasonId}/expenses`,payload)
      setEditingExpense(null);form.reset();await refreshData()
      notifyToast('success',editingExpense?c.expenseUpdated:c.expenseSaved)
    }catch(requestError){setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))}
    finally{setSaving(false)}
  }

  async function deleteExpense(expenseId){
    if(!window.confirm(c.deleteConfirm))return
    try{
      await client.delete(`/api/farm/crop-seasons/${seasonId}/expenses/${expenseId}`)
      await refreshData();notifyToast('success',c.expenseDeleted)
    }catch(requestError){setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))}
  }

  async function saveSale(event){
    event.preventDefault()
    const form=event.currentTarget,data=new FormData(form)
    setSaving(true);setError('')
    try{
      await client.post(`/api/farm/crop-seasons/${seasonId}/sales`,{
        quantitySoldQuintals:Number(data.get('quantitySoldQuintals')),
        pricePerQuintal:Number(data.get('pricePerQuintal')),
        saleDate:data.get('saleDate'),buyerNote:String(data.get('buyerNote')||'').trim()||null
      })
      form.reset();await refreshData();notifyToast('success',c.saleSaved)
    }catch(requestError){setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))}
    finally{setSaving(false)}
  }

  async function saveFertilizer(event){
    event.preventDefault()
    const form=event.currentTarget,data=new FormData(form)
    setSaving(true);setError('')
    const cost=String(data.get('cost')).trim()
    try{
      await client.post(`/api/farm/crop-seasons/${seasonId}/fertilizers`,{
        fertilizerName:String(data.get('fertilizerName')).trim(),quantity:String(data.get('quantity')).trim(),
        cost:cost?Number(cost):null,applicationDate:data.get('applicationDate'),
        observation:String(data.get('observation')||'').trim()||null
      })
      form.reset();await refreshData();notifyToast('success',c.fertilizerSaved)
    }catch(requestError){setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))}
    finally{setSaving(false)}
  }

  async function saveTreatment(event){
    event.preventDefault()
    const form=event.currentTarget,data=new FormData(form)
    setSaving(true);setError('')
    const cost=String(data.get('cost')).trim()
    try{
      await client.post(`/api/farm/crop-seasons/${seasonId}/treatments`,{
        diseaseOrPest:String(data.get('diseaseOrPest')).trim(),
        treatmentName:String(data.get('treatmentName')||'').trim()||null,
        quantity:String(data.get('quantity')||'').trim()||null,
        cost:cost?Number(cost):null,applicationDate:data.get('applicationDate'),
        observedDate:data.get('observedDate')||null,
        observation:String(data.get('observation')||'').trim()||null
      })
      form.reset();await refreshData();notifyToast('success',c.treatmentSaved)
    }catch(requestError){setError(errorText(requestError,c));notifyToast('error',errorText(requestError,c))}
    finally{setSaving(false)}
  }

  async function parseVoice(text=voiceText){
    const transcript=String(text||'').trim()
    if(!transcript)return
    setVoiceBusy(true);setVoiceError('');setVoiceDraft(null)
    try{
      const parsed=await client.post('/api/farm/voice-expense/parse',{transcript})
      setVoiceDraft({parsed,category:parsed.category||'OTHER',amount:parsed.amount??'',
        expenseDate:parsed.date||localDate(),note:transcript})
    }catch(requestError){setVoiceError(errorText(requestError,c))}
    finally{setVoiceBusy(false)}
  }

  function startListening(){
    if(!SpeechRecognition){setVoiceError(c.typedFallback);return}
    setVoiceError('')
    try{
      const recognition=new SpeechRecognition()
      recognitionRef.current=recognition
      recognition.lang=lang==='hi'?'hi-IN':'en-IN'
      recognition.interimResults=false
      recognition.maxAlternatives=1
      recognition.onresult=event=>{
        const transcript=event.results?.[0]?.[0]?.transcript||''
        setVoiceText(transcript)
        setListening(false)
        parseVoice(transcript)
      }
      recognition.onerror=()=>{setListening(false);setVoiceError(c.voiceError)}
      recognition.onend=()=>setListening(false)
      setListening(true)
      recognition.start()
    }catch{
      setListening(false);setVoiceError(c.voiceError)
    }
  }

  function stopListening(){
    recognitionRef.current?.stop()
    setListening(false)
  }

  async function saveVoiceExpense(event){
    event.preventDefault()
    if(!voiceDraft)return
    setSaving(true);setVoiceError('')
    try{
      await client.post(`/api/farm/crop-seasons/${seasonId}/expenses`,{
        category:voiceDraft.category,amount:Number(voiceDraft.amount),
        expenseDate:voiceDraft.expenseDate,note:String(voiceDraft.note||'').trim()||null
      })
      setVoiceDraft(null);setVoiceText('');await refreshData();notifyToast('success',c.voiceSaved)
    }catch(requestError){setVoiceError(errorText(requestError,c))}
    finally{setSaving(false)}
  }

  const categoryTotals=summary?.expensesByCategory||{}
  const maxCategoryTotal=Math.max(0,...Object.values(categoryTotals).map(Number))
  if(loading)return <SkeletonGrid count={3}/>
  if(error&&!season)return <div className="farm-alert" role="alert">{error}<Link className="button-outline" to="/farm">{c.back}</Link></div>

  return (
    <section className="farm-page page-stack">
      <Link to="/farm" className="farm-back-link"><ArrowLeft size={17}/>{c.back}</Link>
      {error&&<p className="farm-alert" role="alert">{error}</p>}
      {season&&<header className="farm-detail-heading">
        <span className="farm-heading-icon"><Wheat size={25}/></span>
        <div><p className="eyebrow">{c.details}</p><h1>{season.cropName} · {season.seasonLabel} {season.seasonYear}</h1>
          <p><CalendarDays size={16}/>{c.sowing}: {season.sowingDate} · {c.land}: {season.landSize} {season.landUnit==='BIGHA'?c.bigha:c.acre}</p>
        </div>
      </header>}

      {summary&&<section className="farm-summary-grid">
        <StatCard icon={TrendingUp} label={c.totalIncome} value={money(summary.actualRevenue,lang)}
          detail={`${c.expectedIncome}: ${money(summary.estimatedRevenue,lang)}`}/>
        <StatCard icon={ClipboardList} label={c.expenses} value={money(summary.totalExpenses,lang)} tone="amber"/>
        <StatCard icon={summary.netResult!=null&&Number(summary.netResult)<0?TrendingDown:TrendingUp}
          label={c.profit} value={summary.complete?money(summary.netResult,lang):c.incompleteSeason}
          detail={summary.complete?c.completeSeason:c.incomplete} tone={summary.complete?'green':'amber'}/>
      </section>}
      {summary&&!summary.complete&&<p className="farm-incomplete-warning"><CircleAlert size={18}/>{c.incomplete} {localizedIncompleteReasons(summary,c)}</p>}

      <section className="farm-two-column">
        <div className="farm-panel">
          <div className="farm-section-title"><ClipboardList size={20}/><h2>{editingExpense?c.editExpense:c.addExpense}</h2></div>
          <form className="farm-form-grid" onSubmit={saveExpense}>
            <label>{c.category}<select name="category" defaultValue={editingExpense?.category||'SEEDS'} key={editingExpense?.id||'new'}>
              {CATEGORIES.map(category=><option value={category} key={category}>{c.categories[category]}</option>)}
            </select></label>
            <label>{c.amount}<input name="amount" type="number" min="0.01" step="0.01" defaultValue={editingExpense?.amount||''} required key={`amount-${editingExpense?.id||'new'}`}/></label>
            <label>{c.date}<input name="expenseDate" type="date" defaultValue={editingExpense?.expenseDate||localDate()} required key={`date-${editingExpense?.id||'new'}`}/></label>
            <label className="farm-field-wide">{c.note}<input name="note" maxLength="500" defaultValue={editingExpense?.note||''} key={`note-${editingExpense?.id||'new'}`}/></label>
            <div className="farm-form-actions">
              <button className="button-primary" type="submit" disabled={saving}><Plus size={17}/>{saving?c.loading:editingExpense?c.updateExpense:c.saveExpense}</button>
              {editingExpense&&<button className="button-outline" type="button" onClick={()=>setEditingExpense(null)}>{c.cancel}</button>}
            </div>
          </form>
        </div>

        <div className="farm-panel">
          <div className="farm-section-title"><Activity size={20}/><h2>{c.categoryTotals}</h2></div>
          {Object.keys(categoryTotals).length===0
            ? <p className="farm-muted">{c.noExpenses}</p>
            : <div className="farm-bars">{Object.entries(categoryTotals).map(([category,total])=><div className="farm-bar-row" key={category}>
              <div className="farm-bar-label"><span>{c.categories[category]||category}</span><strong>{money(total,lang)}</strong></div>
              <div className="farm-bar-track"><span style={{width:`${maxCategoryTotal?Math.max(3,Number(total)/maxCategoryTotal*100):0}%`}}/></div>
            </div>)}</div>}
        </div>
      </section>

      <section className="farm-panel">
        <div className="farm-section-title"><Mic size={20}/><h2>{c.voiceTitle}</h2></div>
        <p className="farm-muted">{c.voiceHelp}</p>
        <div className="farm-voice-controls">
          <button type="button" className="farm-mic-button" onClick={listening?stopListening:startListening} disabled={voiceBusy||(!SpeechRecognition&&listening)}>
            {listening?<MicOff size={23}/>:<Mic size={23}/>}<span>{listening?c.stopListening:c.startListening}</span>
          </button>
          <span className="farm-voice-status" aria-live="polite">{listening?c.listening:!SpeechRecognition?c.typedFallback:''}</span>
        </div>
        <label className="farm-voice-transcript">{c.transcript}
          <textarea value={voiceText} onChange={event=>setVoiceText(event.target.value)} rows="2" maxLength="500"/>
        </label>
        <button type="button" className="button-outline" onClick={()=>parseVoice()} disabled={voiceBusy||!voiceText.trim()}>
          {voiceBusy?c.parsing:c.parse}
        </button>
        {voiceError&&<p className="farm-alert" role="alert">{voiceError}</p>}
        {voiceDraft&&<form className="farm-confirmation-card" onSubmit={saveVoiceExpense}>
          <div className="farm-section-title"><Check size={20}/><h3>{c.confirmation}</h3></div>
          <p>{c.parsedCrop}: <strong>{voiceDraft.parsed.cropName||season?.cropName||'—'}</strong></p>
          <div className="farm-form-grid">
            <label>{c.category}<select value={voiceDraft.category} onChange={event=>setVoiceDraft({...voiceDraft,category:event.target.value})}>
              {CATEGORIES.map(category=><option value={category} key={category}>{c.categories[category]}</option>)}
            </select></label>
            <label>{c.amount}<input type="number" min="0.01" step="0.01" required value={voiceDraft.amount}
              onChange={event=>setVoiceDraft({...voiceDraft,amount:event.target.value})}/></label>
            <label>{c.date}<input type="date" required value={voiceDraft.expenseDate}
              onChange={event=>setVoiceDraft({...voiceDraft,expenseDate:event.target.value})}/></label>
            <label className="farm-field-wide">{c.note}<input maxLength="500" value={voiceDraft.note}
              onChange={event=>setVoiceDraft({...voiceDraft,note:event.target.value})}/></label>
          </div>
          <button className="button-primary" type="submit" disabled={saving||!voiceDraft.amount}>{c.confirmSave}</button>
        </form>}
      </section>

      <section className="farm-panel">
        <div className="farm-section-title"><ClipboardList size={20}/><h2>{c.expensesTitle}</h2></div>
        {!expenses.length?<EmptyState title={c.noExpenses} icon={ClipboardList}/>
          :<div className="farm-history-list">{expenses.map(expense=><article className="farm-history-row" key={expense.id}>
            <div><strong>{c.categories[expense.category]||expense.category}</strong><p>{expense.expenseDate} · {expense.note||'—'}</p></div>
            <strong>{money(expense.amount,lang)}</strong>
            <div className="farm-row-actions">
              <button type="button" className="farm-icon-button" aria-label={`${c.edit} ${c.categories[expense.category]||expense.category}`} onClick={()=>setEditingExpense(expense)}><Pencil size={17}/></button>
              <button type="button" className="farm-icon-button farm-delete-button" aria-label={`${c.delete} ${c.categories[expense.category]||expense.category}`} onClick={()=>deleteExpense(expense.id)}><Trash2 size={17}/></button>
            </div>
          </article>)}</div>}
      </section>

      <section className="farm-two-column">
        <div className="farm-panel">
          <div className="farm-section-title"><TrendingUp size={20}/><h2>{c.salesTitle}</h2></div>
          <form className="farm-form-grid" onSubmit={saveSale}>
            <label>{c.quantitySold}<input name="quantitySoldQuintals" type="number" min="0.01" step="0.01" required/></label>
            <label>{c.price}<input name="pricePerQuintal" type="number" min="0.01" step="0.01" required/></label>
            <label>{c.date}<input name="saleDate" type="date" defaultValue={localDate()} required/></label>
            <label>{c.buyerNote}<input name="buyerNote" maxLength="500"/></label>
            <div className="farm-form-actions"><button className="button-primary" type="submit" disabled={saving}>{c.saveSale}</button></div>
          </form>
          {!sales.length?<p className="farm-muted">{c.noSales}</p>
            :<div className="farm-history-list">{sales.map(sale=><article className="farm-history-row" key={sale.id}>
              <div><strong>{sale.quantitySoldQuintals} qtl × {money(sale.pricePerQuintal,lang)}</strong><p>{sale.saleDate} · {sale.buyerNote||'—'}</p></div>
              <strong>{money(sale.income,lang)}</strong>
            </article>)}</div>}
        </div>

        <div className="farm-panel">
          <div className="farm-section-title"><Sprout size={20}/><h2>{c.fertilizerTitle}</h2></div>
          <form className="farm-form-grid" onSubmit={saveFertilizer}>
            <label>{c.product}<input name="fertilizerName" maxLength="200" required/></label>
            <label>{c.quantity}<input name="quantity" maxLength="100" required/></label>
            <label>{c.date}<input name="applicationDate" type="date" defaultValue={localDate()} required/></label>
            <label>{c.cost}<input name="cost" type="number" min="0" step="0.01"/></label>
            <label className="farm-field-wide">{c.observation}<input name="observation" maxLength="500"/></label>
            <div className="farm-form-actions"><button className="button-primary" type="submit" disabled={saving}>{c.saveFertilizer}</button></div>
          </form>
          {!fertilizers.length?<p className="farm-muted">{c.noFertilizers}</p>
            :<div className="farm-history-list">{fertilizers.map(record=><article className="farm-history-row" key={record.id}>
              <div><strong>{record.fertilizerName} · {record.quantity}</strong><p>{record.applicationDate} · {record.observation||'—'}</p></div>
              <strong>{record.cost!=null?money(record.cost,lang):'—'}</strong>
            </article>)}</div>}
        </div>
      </section>

      <section className="farm-panel">
        <div className="farm-section-title"><CircleAlert size={20}/><h2>{c.treatmentTitle}</h2></div>
        <form className="farm-form-grid" onSubmit={saveTreatment}>
          <label>{c.disease}<input name="diseaseOrPest" maxLength="200" required/></label>
          <label>{c.treatment}<input name="treatmentName" maxLength="200"/></label>
          <label>{c.quantity}<input name="quantity" maxLength="100"/></label>
          <label>{c.applicationDate}<input name="applicationDate" type="date" defaultValue={localDate()} required/></label>
          <label>{c.observedDate}<input name="observedDate" type="date"/></label>
          <label>{c.cost}<input name="cost" type="number" min="0" step="0.01"/></label>
          <label className="farm-field-wide">{c.observation}<input name="observation" maxLength="500"/></label>
          <div className="farm-form-actions"><button className="button-primary" type="submit" disabled={saving}>{c.saveTreatment}</button></div>
        </form>
        {!treatments.length?<p className="farm-muted">{c.noTreatments}</p>
          :<div className="farm-history-list">{treatments.map(record=><article className="farm-history-row" key={record.id}>
            <div><strong>{record.diseaseOrPest} · {record.treatmentName||'—'}</strong><p>{record.applicationDate} · {record.quantity||'—'} · {record.observation||'—'}</p></div>
            <strong>{record.cost!=null?money(record.cost,lang):'—'}</strong>
          </article>)}</div>}
      </section>
    </section>
  )
}

export default function FarmPage({lang}){
  const {seasonId}=useParams()
  return seasonId?<SeasonDetail key={seasonId} lang={lang} seasonId={seasonId}/>:<SeasonList lang={lang}/>
}
