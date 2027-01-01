import { useEffect, useState } from 'react'
import { CircleAlert, CircleCheck, Inbox, Sprout, X } from 'lucide-react'

const STATUS_LABELS = {
  AVAILABLE: { en: 'Available', hi: 'उपलब्ध' },
  OPEN: { en: 'Open', hi: 'खुला' },
  PAUSED: { en: 'Paused', hi: 'रोका गया' },
  INACTIVE: { en: 'Paused', hi: 'रोका गया' },
  CLOSED: { en: 'Closed', hi: 'बंद' },
  SOLD: { en: 'Sold', hi: 'बिक गया' },
  PARTIALLY_SOLD: { en: 'Partially sold', hi: 'आंशिक रूप से बिका' },
  FULFILLED: { en: 'Fulfilled', hi: 'पूरा हुआ' },
  PENDING: { en: 'Pending', hi: 'लंबित' },
  DRAFT: { en: 'Draft', hi: 'मसौदा' },
  AGREED: { en: 'Agreed', hi: 'सहमत' },
  IN_PROGRESS: { en: 'In progress', hi: 'जारी है' },
  COMPLETED: { en: 'Completed', hi: 'पूरा हुआ' },
  PARTIALLY_PAID: { en: 'Partially paid', hi: 'आंशिक भुगतान' },
  PAID: { en: 'Paid', hi: 'भुगतान पूरा' },
  REJECTED: { en: 'Rejected', hi: 'अस्वीकृत' },
  ACCEPTED: { en: 'Accepted', hi: 'स्वीकृत' },
  DISPUTED: { en: 'Disputed', hi: 'विवादित' },
  CANCELLED: { en: 'Cancelled', hi: 'रद्द' },
  UNVERIFIED: { en: 'Unverified', hi: 'असत्यापित' },
  PENDING_REVIEW: { en: 'Pending review', hi: 'समीक्षा लंबित' },
  VERIFIED: { en: 'Verified', hi: 'सत्यापित' }
}

export function notifyToast(type, message) {
  if (!message || typeof window === 'undefined') return
  window.dispatchEvent(new CustomEvent('agriconnect:toast', { detail: { type, message } }))
}

export function ToastViewport() {
  const [toast, setToast] = useState(null)

  useEffect(() => {
    let timer
    function showToast(event) {
      setToast(event.detail)
      window.clearTimeout(timer)
      timer = window.setTimeout(() => setToast(null), 4200)
    }
    window.addEventListener('agriconnect:toast', showToast)
    return () => {
      window.removeEventListener('agriconnect:toast', showToast)
      window.clearTimeout(timer)
    }
  }, [])

  if (!toast) return null
  const Icon = toast.type === 'error' ? CircleAlert : CircleCheck
  return (
    <div className={`toast toast-${toast.type || 'success'}`} role={toast.type === 'error' ? 'alert' : 'status'}>
      <Icon aria-hidden="true" size={20} />
      <span>{toast.message}</span>
      <button type="button" className="toast-close"
        aria-label={(localStorage.getItem('agriconnect.language') || 'hi') === 'hi' ? 'सूचना बंद करें' : 'Close notification'}
        onClick={() => setToast(null)}>
        <X aria-hidden="true" size={18} />
      </button>
    </div>
  )
}

export function EmptyState({ title, description, action, icon: Icon = Inbox }) {
  return (
    <div className="empty-state-panel">
      <span className="empty-state-icon"><Icon aria-hidden="true" size={30} /></span>
      <h3>{title}</h3>
      {description && <p>{description}</p>}
      {action}
    </div>
  )
}

export function SkeletonGrid({ count = 3 }) {
  return (
    <div className="skeleton-grid"
      aria-label={(localStorage.getItem('agriconnect.language') || 'hi') === 'hi' ? 'लोड हो रहा है' : 'Loading'}>
      {Array.from({ length: count }, (_, index) => (
        <div className="skeleton-card" key={index}>
          <span className="skeleton-line skeleton-line-title" />
          <span className="skeleton-line" />
          <span className="skeleton-line skeleton-line-short" />
          <span className="skeleton-button" />
        </div>
      ))}
    </div>
  )
}

export function StatusBadge({ value, lang = 'en' }) {
  const status = String(value || '').toUpperCase()
  const tone = ['AVAILABLE', 'OPEN', 'AGREED', 'IN_PROGRESS', 'COMPLETED', 'PAID', 'ACCEPTED', 'FULFILLED', 'VERIFIED'].includes(status)
    ? 'success'
    : ['PAUSED', 'INACTIVE', 'PENDING', 'PENDING_CONFIRMATION', 'PENDING_REVIEW', 'DRAFT', 'PARTIALLY_PAID', 'PARTIALLY_SOLD'].includes(status)
      ? 'warning'
      : ['DISPUTED', 'REJECTED', 'CANCELLED'].includes(status)
        ? 'danger'
        : 'muted'
  return <span className={`status-badge status-${tone}`}>{formatStatus(value, lang)}</span>
}

export function formatStatus(value, lang = 'en') {
  const status = String(value || '').toUpperCase()
  return STATUS_LABELS[status]?.[lang] || status.replaceAll('_', ' ').toLowerCase()
}

export function InitialAvatar({ name = '', size = 'medium' }) {
  const initials = String(name).trim().split(/\s+/).slice(0, 2).map(part => part.charAt(0)).join('').toUpperCase() || 'A'
  return <span className={`avatar avatar-${size}`} aria-hidden="true">{initials}</span>
}

export function BrandMark() {
  return <span className="brand-mark"><Sprout aria-hidden="true" size={22} strokeWidth={2.2} /></span>
}
