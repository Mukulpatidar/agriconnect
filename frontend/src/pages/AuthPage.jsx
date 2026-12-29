import { useState } from 'react'
import { ArrowLeft, ArrowRight, Building2, Eye, EyeOff, Sprout, Truck } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import OtpVerifyWidget from '../auth/OtpVerifyWidget.jsx'
import { notifyToast } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    loginTitle: 'Welcome back', registerTitle: 'Create your account',
    loginIntro: 'Sign in to pick up where you left off.', registerIntro: 'Start with the details that fit your role.',
    name: 'Full name', email: 'Email address', password: 'Password', mobile: 'Mobile number',
    district: 'District', village: 'Village', language: 'Preferred language',
    businessName: 'Business name', businessLocation: 'Business location', cropsPurchased: 'Crops purchased',
    serviceAreas: 'Service areas', selectRole: 'Choose your account type',
    farmer: 'Farmer', farmerInfo: 'Grower and crop seller', buyer: 'Buyer', buyerInfo: 'Business or crop purchaser',
    transport: 'Transport provider', transportInfo: 'Local transport services',
    login: 'Sign in', register: 'Create account', submitLogin: 'Sign in securely',
    submitRegister: 'Create account', loading: 'Please wait…', haveAccount: 'Already have an account?',
    needAccount: 'New to AgriConnect?', toRegister: 'Create an account', toLogin: 'Sign in instead',
    back: 'Back to home', formError: 'Please check the information and try again.',
    passwordHelp: 'Use at least 8 characters.', privacy: 'Your contact visibility is controlled in Profile.',
    noLand: 'No land ownership documents are collected.',
    english: 'English', hindi: 'Hindi', showPassword: 'Show password', hidePassword: 'Hide password',
    serverIssue: 'Could not reach the service. Check the connection and try again.'
  },
  hi: {
    loginTitle: 'वापस स्वागत है', registerTitle: 'अपना खाता बनाएँ',
    loginIntro: 'साइन इन करके वहीं से आगे बढ़ें जहाँ छोड़ा था।', registerIntro: 'अपनी भूमिका के अनुसार जानकारी दें।',
    name: 'पूरा नाम', email: 'ईमेल पता', password: 'पासवर्ड', mobile: 'मोबाइल नंबर',
    district: 'जिला', village: 'गाँव', language: 'पसंदीदा भाषा',
    businessName: 'व्यवसाय का नाम', businessLocation: 'व्यवसाय का स्थान', cropsPurchased: 'खरीदी जाने वाली फसलें',
    serviceAreas: 'सेवा क्षेत्र', selectRole: 'खाते का प्रकार चुनें',
    farmer: 'किसान', farmerInfo: 'फसल उगाने और बेचने वाले', buyer: 'खरीदार', buyerInfo: 'व्यवसाय या फसल खरीदार',
    transport: 'परिवहन प्रदाता', transportInfo: 'स्थानीय परिवहन सेवाएँ',
    login: 'लॉग इन', register: 'खाता बनाएँ', submitLogin: 'सुरक्षित लॉग इन',
    submitRegister: 'खाता बनाएँ', loading: 'कृपया प्रतीक्षा करें…', haveAccount: 'पहले से खाता है?',
    needAccount: 'AgriConnect पर नए हैं?', toRegister: 'खाता बनाएँ', toLogin: 'लॉग इन करें',
    back: 'मुखपृष्ठ पर लौटें', formError: 'जानकारी जाँचें और फिर कोशिश करें।',
    passwordHelp: 'कम से कम 8 अक्षर रखें।', privacy: 'संपर्क की दृश्यता प्रोफ़ाइल में नियंत्रित करें।',
    noLand: 'भूमि स्वामित्व के दस्तावेज़ नहीं माँगे जाते।',
    english: 'English', hindi: 'हिंदी', showPassword: 'पासवर्ड दिखाएँ', hidePassword: 'पासवर्ड छिपाएँ',
    serverIssue: 'सेवा से संपर्क नहीं हो सका। कनेक्शन जाँचकर फिर कोशिश करें।'
  }
}

const ROLES = [
  { value: 'FARMER', label: 'farmer', info: 'farmerInfo', icon: Sprout },
  { value: 'BUYER', label: 'buyer', info: 'buyerInfo', icon: Building2 },
  { value: 'TRANSPORT_PROVIDER', label: 'transport', info: 'transportInfo', icon: Truck }
]

export default function AuthPage({ mode, lang }) {
  const c = COPY[lang] || COPY.en
  const navigate = useNavigate()
  const { login, register } = useAuth()
  const [role, setRole] = useState('FARMER')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [showPassword, setShowPassword] = useState(false)
  const [mobileValue, setMobileValue] = useState('')
  const registering = mode === 'register'

  async function submit(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    setError('')
    setFieldErrors({})
    const values = {
      email: String(form.get('email')).trim(),
      password: form.get('password')
    }
    if (registering) {
      values.name = String(form.get('name')).trim()
      values.role = role
      values.mobile = String(form.get('mobile')).trim()
      values.district = String(form.get('district')).trim()
      if (role === 'FARMER') {
        values.village = String(form.get('village')).trim()
        values.preferredLanguage = form.get('preferredLanguage')
      } else if (role === 'BUYER') {
        values.businessName = String(form.get('businessName')).trim()
        values.businessLocation = String(form.get('businessLocation')).trim()
        values.cropsPurchased = String(form.get('cropsPurchased')).trim()
      } else {
        values.serviceAreas = String(form.get('serviceAreas')).trim()
      }
    }

    try {
      registering ? await register(values) : await login(values)
      notifyToast('success', lang === 'hi' ? 'आप सफलतापूर्वक साइन इन हुए।' : 'You are signed in.')
      navigate('/dashboard', { replace: true })
    } catch (requestError) {
      const message = requestError.message || c.serverIssue
      const fieldMatch = message.match(/^([A-Za-z]+):\s*(.+)$/)
      if (fieldMatch) setFieldErrors({ [fieldMatch[1]]: fieldMatch[2] })
      else setError(message)
      notifyToast('error', message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <aside className="auth-aside">
        <Link className="back-link" to="/"><ArrowLeft aria-hidden="true" size={17} />{c.back}</Link>
        <span className="auth-aside-icon"><Sprout aria-hidden="true" size={34} /></span>
        <h1>{lang === 'hi' ? 'खेत से बाज़ार तक, आपका सीधा रास्ता।' : 'A more direct path from field to market.'}</h1>
        <p>{lang === 'hi' ? 'अपनी फसल और ज़रूरतें साझा करें। संपर्क का तरीका आप चुनें।' : 'Share your crops and needs. Choose how you connect.'}</p>
        <div className="auth-trust-points">
          <span><span className="trust-dot" />{c.privacy}</span>
          <span><span className="trust-dot" />{c.noLand}</span>
        </div>
        <span className="auth-aside-decoration" aria-hidden="true"><Sprout size={190} strokeWidth={0.8} /></span>
      </aside>
      <section className="auth-panel">
        <div className="auth-panel-heading">
          <p className="eyebrow">{registering ? c.register : c.login}</p>
          <h2>{registering ? c.registerTitle : c.loginTitle}</h2>
          <p>{registering ? c.registerIntro : c.loginIntro}</p>
        </div>
        <form className="auth-form form" onSubmit={submit}>
          {registering && (
            <fieldset className="role-selector">
              <legend>{c.selectRole}</legend>
              <div className="role-card-grid">
                {ROLES.map(option => {
                  const Icon = option.icon
                  return (
                    <button type="button" key={option.value}
                      className={`role-card ${role === option.value ? 'selected' : ''}`}
                      aria-pressed={role === option.value} onClick={() => setRole(option.value)}>
                      <Icon aria-hidden="true" size={24} />
                      <span>{c[option.label]}</span>
                      <small>{c[option.info]}</small>
                    </button>
                  )
                })}
              </div>
            </fieldset>
          )}
          {error && <p className="form-alert" role="alert">{error}</p>}
          {registering && (
            <>
              <label>{c.name}<input name="name" autoComplete="name" required maxLength="255"
                aria-invalid={Boolean(fieldErrors.name)} /></label>
              {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
              <label>{c.mobile}<input name="mobile" type="tel" inputMode="numeric" pattern="[6-9][0-9]{9}"
                maxLength="10" autoComplete="tel" required value={mobileValue}
                onChange={event => setMobileValue(event.target.value.replace(/\D/g, '').slice(0, 10))}
                aria-invalid={Boolean(fieldErrors.mobile)} /></label>
              {fieldErrors.mobile && <span className="field-error">{fieldErrors.mobile}</span>}
              <OtpVerifyWidget mobile={mobileValue} lang={lang} />
              <label>{c.district}<input name="district" required maxLength="255"
                aria-invalid={Boolean(fieldErrors.district)} /></label>
              {fieldErrors.district && <span className="field-error">{fieldErrors.district}</span>}
              {role === 'FARMER' && (
                <>
                  <label>{c.village}<input name="village" maxLength="255" /></label>
                  <label>{c.language}
                    <select name="preferredLanguage" defaultValue={lang === 'hi' ? 'Hindi' : 'English'}>
                      <option value="English">{c.english}</option><option value="Hindi">{c.hindi}</option>
                    </select>
                  </label>
                </>
              )}
              {role === 'BUYER' && (
                <>
                  <label>{c.businessName}<input name="businessName" required maxLength="255" /></label>
                  <label>{c.businessLocation}<input name="businessLocation" required maxLength="255" /></label>
                  <label>{c.cropsPurchased}<input name="cropsPurchased" maxLength="500" /></label>
                </>
              )}
              {role === 'TRANSPORT_PROVIDER' && <label>{c.serviceAreas}<input name="serviceAreas" maxLength="500" /></label>}
            </>
          )}
          <label>{c.email}<input name="email" type="email" autoComplete="email" required
            aria-invalid={Boolean(fieldErrors.email)} /></label>
          {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
          <label>{c.password}
            <span className="password-input-wrap">
              <input name="password" type={showPassword ? 'text' : 'password'} minLength="8"
                autoComplete={registering ? 'new-password' : 'current-password'} required
                aria-invalid={Boolean(fieldErrors.password)} />
              <button type="button" className="password-visibility" aria-label={showPassword ? c.hidePassword : c.showPassword}
                onClick={() => setShowPassword(value => !value)}>
                {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
              </button>
            </span>
          </label>
          {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
          {registering && <p className="field-help">{c.passwordHelp}</p>}
          <button className="button-primary auth-submit" type="submit" disabled={busy}>
            {busy ? c.loading : registering ? c.submitRegister : c.submitLogin}
            {!busy && <ArrowRight aria-hidden="true" size={18} />}
          </button>
          <p className="auth-switch">
            {registering ? c.haveAccount : c.needAccount}{' '}
            <Link to={registering ? '/login' : '/register'}>{registering ? c.toLogin : c.toRegister}</Link>
          </p>
        </form>
      </section>
    </main>
  )
}
