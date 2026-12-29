import { useEffect, useState } from 'react'
import { BadgeCheck, ShieldCheck } from 'lucide-react'
import client from '../api/client.js'

const RESEND_SECONDS = 60

const COPY = {
  en: {
    sendOtp: 'Send OTP',
    resendOtp: 'Resend OTP',
    resendIn: (s) => `Resend in ${s}s`,
    sending: 'Sending…',
    enterOtp: 'Enter 6-digit OTP',
    verifyOtp: 'Verify OTP',
    verifying: 'Verifying…',
    verified: 'Mobile verified',
    invalidMobile: 'Enter a valid 10-digit Indian mobile number first.',
    invalidOtp: 'Enter the 6-digit OTP.',
    sent: 'OTP sent. Valid for 5 minutes.',
    devNote: 'DEV ONLY: check backend console for OTP.',
    sendFailed: 'Could not send OTP.',
    verifyFailed: 'OTP verification failed.'
  },
  hi: {
    sendOtp: 'OTP भेजें',
    resendOtp: 'फिर से OTP भेजें',
    resendIn: (s) => `${s} सेकंड बाद फिर भेजें`,
    sending: 'भेज रहे हैं…',
    enterOtp: '6 अंकों का OTP दर्ज करें',
    verifyOtp: 'OTP सत्यापित करें',
    verifying: 'जाँच रहे हैं…',
    verified: 'मोबाइल सत्यापित',
    invalidMobile: 'पहले सही 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।',
    invalidOtp: '6 अंकों का OTP दर्ज करें।',
    sent: 'OTP भेजा गया। यह 5 मिनट तक मान्य है।',
    devNote: 'केवल DEV: OTP के लिए बैकएंड कंसोल देखें।',
    sendFailed: 'OTP भेजा नहीं जा सका।',
    verifyFailed: 'OTP सत्यापन असफल रहा।'
  }
}

export default function OtpVerifyWidget({ mobile, lang = 'en', onVerified }) {
  const c = COPY[lang] || COPY.en
  const [otp, setOtp] = useState('')
  const [sent, setSent] = useState(false)
  const [verified, setVerified] = useState(false)
  const [busy, setBusy] = useState(false)
  const [cooldown, setCooldown] = useState(0)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (cooldown <= 0) return undefined
    const timer = setInterval(() => {
      setCooldown(prev => (prev > 0 ? prev - 1 : 0))
    }, 1000)
    return () => clearInterval(timer)
  }, [cooldown])

  // Reset verification state if mobile number changes
  useEffect(() => {
    setVerified(false)
    setSent(false)
    setOtp('')
    setMessage('')
    setError('')
  }, [mobile])

  function validMobile() {
    return /^[6-9]\d{9}$/.test(String(mobile || '').trim())
  }

  async function handleSend() {
    setError('')
    setMessage('')
    if (!validMobile()) {
      setError(c.invalidMobile)
      return
    }
    setBusy(true)
    try {
      const res = await client.post('/api/auth/otp/request', { mobile: String(mobile).trim() })
      setSent(true)
      setCooldown(RESEND_SECONDS)
      setMessage(res?.devOtpNote ? `${c.sent} (${c.devNote})` : c.sent)
    } catch (err) {
      setError(err.message || c.sendFailed)
    } finally {
      setBusy(false)
    }
  }

  async function handleVerify() {
    setError('')
    setMessage('')
    if (!validMobile()) {
      setError(c.invalidMobile)
      return
    }
    const cleanOtp = otp.replace(/\D/g, '')
    if (cleanOtp.length !== 6) {
      setError(c.invalidOtp)
      return
    }
    setBusy(true)
    try {
      await client.post('/api/auth/otp/verify', { mobile: String(mobile).trim(), otp: cleanOtp })
      setVerified(true)
      setMessage(c.verified)
      if (onVerified) onVerified(String(mobile).trim())
    } catch (err) {
      setError(err.message || c.verifyFailed)
    } finally {
      setBusy(false)
    }
  }

  if (verified) {
    return (
      <div className="otp-widget otp-verified-row" role="status">
        <span className="verified-badge"><BadgeCheck size={16} aria-hidden="true" /> {c.verified}</span>
      </div>
    )
  }

  return (
    <div className="otp-widget">
      <div className="otp-actions-row">
        <button
          type="button"
          className="button-outline otp-send-btn"
          disabled={busy || cooldown > 0}
          onClick={handleSend}
        >
          <ShieldCheck size={16} aria-hidden="true" />
          {busy && !sent ? c.sending : cooldown > 0 ? c.resendIn(cooldown) : sent ? c.resendOtp : c.sendOtp}
        </button>
      </div>

      {sent && (
        <div className="otp-verify-row">
          <input
            type="text"
            inputMode="numeric"
            autoComplete="one-time-code"
            maxLength={6}
            value={otp}
            onChange={event => setOtp(event.target.value.replace(/\D/g, '').slice(0, 6))}
            placeholder={c.enterOtp}
            aria-label={c.enterOtp}
            className="otp-code-input"
          />
          <button
            type="button"
            className="button-primary otp-verify-btn"
            disabled={busy || otp.length !== 6}
            onClick={handleVerify}
          >
            {busy ? c.verifying : c.verifyOtp}
          </button>
        </div>
      )}

      {message && <p className="otp-message" role="status">{message}</p>}
      {error && <p className="field-error otp-error" role="alert">{error}</p>}
    </div>
  )
}
