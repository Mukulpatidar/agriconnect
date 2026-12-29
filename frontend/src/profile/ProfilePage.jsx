import { useEffect, useState } from 'react'
import { BadgeCheck } from 'lucide-react'
import client from '../api/client.js'
import { useAuth } from '../auth/AuthContext.jsx'
import OtpVerifyWidget from '../auth/OtpVerifyWidget.jsx'
import { InitialAvatar, notifyToast, SkeletonGrid } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'My profile', loading: 'Loading your profile…', save: 'Save profile', saving: 'Saving…',
    saved: 'Profile updated.', error: 'Could not load your profile.', name: 'Name', email: 'Email',
    role: 'Role', mobile: 'Mobile number', village: 'Village', district: 'District', state: 'State',
    language: 'Preferred language', english: 'English', hindi: 'Hindi',
    contactSharing: 'Others can see my phone/WhatsApp',
    contactHelp: 'When on, signed-in users can open your contact details. When off, your number stays hidden.',
    businessName: 'Business name', businessLocation: 'Business location', cropsPurchased: 'Crops purchased',
    serviceAreas: 'Service areas', vehicleTypes: 'Vehicle types',
    passwordTitle: 'Change password', currentPassword: 'Current password', newPassword: 'New password',
    confirmPassword: 'Confirm new password', changePassword: 'Change password', passwordChanged: 'Password changed.',
    passwordMismatch: 'New password and confirmation do not match.', passwordError: 'Could not change your password.',
    retry: 'Try again', required: 'Required', mobileVerified: 'Mobile verified', mobileUnverified: 'Mobile not verified',
    FARMER: 'Farmer', BUYER: 'Buyer', TRANSPORT_PROVIDER: 'Transport provider', ADMIN: 'Administrator'
  },
  hi: {
    title: 'मेरी प्रोफ़ाइल', loading: 'आपकी प्रोफ़ाइल लोड हो रही है…', save: 'प्रोफ़ाइल सहेजें', saving: 'सहेज रहे हैं…',
    saved: 'प्रोफ़ाइल अपडेट हुई।', error: 'प्रोफ़ाइल लोड नहीं हो सकी।', name: 'नाम', email: 'ईमेल',
    role: 'भूमिका', mobile: 'मोबाइल नंबर', village: 'गाँव', district: 'जिला', state: 'राज्य',
    language: 'पसंदीदा भाषा', english: 'English', hindi: 'हिंदी',
    contactSharing: 'दूसरे लोग मेरा फोन/WhatsApp देख सकते हैं',
    contactHelp: 'चालू होने पर साइन-इन किए उपयोगकर्ता आपका संपर्क देख सकते हैं। बंद होने पर नंबर छिपा रहेगा।',
    businessName: 'व्यवसाय का नाम', businessLocation: 'व्यवसाय का स्थान', cropsPurchased: 'खरीदी जाने वाली फसलें',
    serviceAreas: 'सेवा क्षेत्र', vehicleTypes: 'वाहन के प्रकार',
    passwordTitle: 'पासवर्ड बदलें', currentPassword: 'वर्तमान पासवर्ड', newPassword: 'नया पासवर्ड',
    confirmPassword: 'नए पासवर्ड की पुष्टि करें', changePassword: 'पासवर्ड बदलें', passwordChanged: 'पासवर्ड बदल गया।',
    passwordMismatch: 'नया पासवर्ड और पुष्टि मेल नहीं खाते।', passwordError: 'पासवर्ड नहीं बदल सका।',
    retry: 'फिर कोशिश करें', required: 'ज़रूरी', mobileVerified: 'मोबाइल सत्यापित', mobileUnverified: 'मोबाइल असत्यापित',
    FARMER: 'किसान', BUYER: 'खरीदार', TRANSPORT_PROVIDER: 'परिवहन प्रदाता', ADMIN: 'व्यवस्थापक'
  }
}

function languageCode(value) {
  return String(value || '').toLowerCase().startsWith('hi') ? 'hi' : 'en'
}

export default function ProfilePage({ lang, onLanguageChange }) {
  const c = COPY[lang] || COPY.en
  const { updateCurrentUser } = useAuth()
  const [profile, setProfile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [saving, setSaving] = useState(false)
  const [passwordSaving, setPasswordSaving] = useState(false)
  const [error, setError] = useState('')
  const [passwordError, setPasswordError] = useState('')
  const [notice, setNotice] = useState('')
  const [passwordNotice, setPasswordNotice] = useState('')
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    client.get('/api/users/me').then(data => {
      if (active) setProfile(data)
    }).catch(requestError => {
      if (active) setLoadError(requestError.message || c.error)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [c.error, refresh])

  async function saveProfile(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setSaving(true)
    setError('')
    setNotice('')
    const values = {
      name: String(form.get('name')).trim(),
      mobile: String(form.get('mobile')).trim(),
      village: String(form.get('village') || '').trim() || null,
      district: String(form.get('district')).trim(),
      state: String(form.get('state') || '').trim() || null,
      preferredLanguage: String(form.get('preferredLanguage')),
      contactSharing: form.get('contactSharing') === 'on'
    }
    if (profile.role === 'BUYER') {
      values.businessName = String(form.get('businessName')).trim()
      values.businessLocation = String(form.get('businessLocation')).trim()
      values.cropsPurchased = String(form.get('cropsPurchased') || '').trim() || null
    } else if (profile.role === 'TRANSPORT_PROVIDER') {
      values.serviceAreas = String(form.get('serviceAreas') || '').trim() || null
      values.vehicleTypes = String(form.get('vehicleTypes') || '').trim() || null
    }

    try {
      const updated = await client.put('/api/users/me', values)
      setProfile(updated)
      updateCurrentUser(updated)
      setNotice(c.saved)
      notifyToast('success', c.saved)
      onLanguageChange(languageCode(updated.preferredLanguage))
    } catch (requestError) {
      setError(requestError.message || c.error)
      notifyToast('error', requestError.message || c.error)
    } finally {
      setSaving(false)
    }
  }

  async function changePassword(event) {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const currentPassword = String(form.get('currentPassword'))
    const newPassword = String(form.get('newPassword'))
    if (newPassword !== String(form.get('confirmPassword'))) {
      setPasswordError(c.passwordMismatch)
      setPasswordNotice('')
      return
    }
    setPasswordSaving(true)
    setPasswordError('')
    setPasswordNotice('')
    try {
      await client.put('/api/users/me/password', { currentPassword, newPassword })
      setPasswordNotice(c.passwordChanged)
      notifyToast('success', c.passwordChanged)
      formElement.reset()
    } catch (requestError) {
      setPasswordError(requestError.message || c.passwordError)
      notifyToast('error', requestError.message || c.passwordError)
    } finally {
      setPasswordSaving(false)
    }
  }

  if (loading) return <SkeletonGrid count={2} />
  if (loadError || !profile) {
    return <div className="error-state" role="alert">{loadError || c.error}
      <button type="button" onClick={() => setRefresh(value => value + 1)}>{c.retry}</button>
    </div>
  }

  return (
    <section className="profile-page">
      <header className="profile-heading">
        <InitialAvatar name={profile.name} size="large" />
        <div>
          <h2>{c.title}</h2>
          <p>{profile.name} · {c[profile.role] || profile.role}</p>
          {profile.phoneVerified ? (
            <span className="verified-badge"><BadgeCheck size={15} aria-hidden="true" /> {c.mobileVerified}</span>
          ) : (
            <span className="unverified-badge">{c.mobileUnverified}</span>
          )}
        </div>
      </header>
      {!profile.phoneVerified && (
        <div className="card">
          <OtpVerifyWidget
            mobile={profile.mobile}
            lang={lang}
            onVerified={() => {
              setProfile(prev => prev ? { ...prev, phoneVerified: true } : prev)
              updateCurrentUser({ ...profile, phoneVerified: true })
            }}
          />
        </div>
      )}
      {notice && <p className="notice" role="status">{notice}</p>}
      {error && <p className="error-state" role="alert">{error}</p>}
      <form className="card form profile-form" onSubmit={saveProfile}>
        <div className="marketplace-form-grid">
          <label>{c.name}<input name="name" required maxLength="255" defaultValue={profile.name} /></label>
          <label>{c.email}<input value={profile.email} readOnly aria-readonly="true" /></label>
          <label>{c.role}<input value={c[profile.role] || profile.role} readOnly aria-readonly="true" /></label>
          <label>{c.mobile}<input name="mobile" type="tel" inputMode="numeric" pattern="[6-9][0-9]{9}"
            maxLength="10" required defaultValue={profile.mobile} /></label>
          <label>{c.village}<input name="village" maxLength="255" defaultValue={profile.village || ''} /></label>
          <label>{c.district}<input name="district" required maxLength="255" defaultValue={profile.district || ''} /></label>
          <label>{c.state}<input name="state" maxLength="120" defaultValue={profile.state || ''} /></label>
          <label>{c.language}
            <select name="preferredLanguage" defaultValue={languageCode(profile.preferredLanguage) === 'hi' ? 'Hindi' : 'English'}>
              <option value="English">{c.english}</option>
              <option value="Hindi">{c.hindi}</option>
            </select>
          </label>
          {profile.role === 'BUYER' && (
            <>
              <label>{c.businessName}<input name="businessName" required maxLength="255" defaultValue={profile.businessName || ''} /></label>
              <label>{c.businessLocation}<input name="businessLocation" required maxLength="255" defaultValue={profile.businessLocation || ''} /></label>
              <label>{c.cropsPurchased}<input name="cropsPurchased" maxLength="500" defaultValue={profile.cropsPurchased || ''} /></label>
            </>
          )}
          {profile.role === 'TRANSPORT_PROVIDER' && (
            <>
              <label>{c.serviceAreas}<input name="serviceAreas" maxLength="500" defaultValue={profile.serviceAreas || ''} /></label>
              <label>{c.vehicleTypes}<input name="vehicleTypes" maxLength="500" defaultValue={profile.vehicleTypes || ''} /></label>
            </>
          )}
        </div>
        <label className="contact-sharing-toggle">
          <input name="contactSharing" type="checkbox" defaultChecked={profile.contactSharing} />
          <span><strong>{c.contactSharing}</strong><small>{c.contactHelp}</small></span>
        </label>
        <button type="submit" disabled={saving}>{saving ? c.saving : c.save}</button>
      </form>

      <form className="card form password-form" onSubmit={changePassword}>
        <h3>{c.passwordTitle}</h3>
        {passwordNotice && <p className="notice" role="status">{passwordNotice}</p>}
        {passwordError && <p className="error-state" role="alert">{passwordError}</p>}
        <div className="marketplace-form-grid">
          <label>{c.currentPassword}<input name="currentPassword" type="password" autoComplete="current-password" required /></label>
          <label>{c.newPassword}<input name="newPassword" type="password" autoComplete="new-password" minLength="8" required /></label>
          <label>{c.confirmPassword}<input name="confirmPassword" type="password" autoComplete="new-password" minLength="8" required /></label>
        </div>
        <button type="submit" disabled={passwordSaving}>{passwordSaving ? c.saving : c.changePassword}</button>
      </form>
    </section>
  )
}
