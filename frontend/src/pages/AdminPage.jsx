import { useEffect, useMemo, useState } from 'react'
import { RefreshCw, Search, ShieldCheck, UsersRound } from 'lucide-react'
import client from '../api/client.js'
import { EmptyState, InitialAvatar, notifyToast, SkeletonGrid, StatusBadge } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    title: 'People and platform', intro: 'Review registered accounts and verification status.',
    users: 'Users', listings: 'Listings', crops: 'Crops', reports: 'Open reports',
    search: 'Search name, email, role, or district', loading: 'Loading accounts…',
    empty: 'No accounts match your search.', retry: 'Try again', error: 'Could not load admin data.',
    name: 'Name', account: 'Account', role: 'Role', district: 'District',
    verification: 'Verification', phone: 'Phone status', phoneVerified: 'Phone verified',
    phoneUnverified: 'Phone not verified', noUsers: 'No registered users yet.',
    refreshMandi: 'Refresh mandi prices', refreshingMandi: 'Refreshing…', refreshDone: 'Refresh complete.',
    auditTitle: 'Recent admin audit logs', auditEmpty: 'No admin actions logged yet.',
    auditAction: 'Action', auditTarget: 'Target', auditReason: 'Details', auditActor: 'Actor', auditTime: 'Time',
    FARMER: 'Farmer', BUYER: 'Buyer', TRANSPORT_PROVIDER: 'Transport provider', ADMIN: 'Administrator'
  },
  hi: {
    title: 'लोग और प्लेटफ़ॉर्म', intro: 'पंजीकृत खातों और सत्यापन स्थिति की समीक्षा करें।',
    users: 'उपयोगकर्ता', listings: 'सूचियाँ', crops: 'फसलें', reports: 'खुली रिपोर्ट',
    search: 'नाम, ईमेल, भूमिका या जिले से खोजें', loading: 'खाते लोड हो रहे हैं…',
    empty: 'इस खोज से कोई खाता नहीं मिला।', retry: 'फिर कोशिश करें', error: 'व्यवस्थापक जानकारी लोड नहीं हुई।',
    name: 'नाम', account: 'खाता', role: 'भूमिका', district: 'जिला',
    verification: 'सत्यापन', phone: 'फोन स्थिति', phoneVerified: 'फोन सत्यापित',
    phoneUnverified: 'फोन सत्यापित नहीं', noUsers: 'अभी कोई पंजीकृत उपयोगकर्ता नहीं है।',
    refreshMandi: 'मंडी भाव रिफ्रेश करें', refreshingMandi: 'रिफ्रेश हो रहा है…', refreshDone: 'रिफ्रेश पूरा हुआ।',
    auditTitle: 'हाल के व्यवस्थापक ऑडिट लॉग', auditEmpty: 'अभी कोई व्यवस्थापक कार्रवाई दर्ज नहीं हुई है।',
    auditAction: 'कार्रवाई', auditTarget: 'लक्ष्य', auditReason: 'विवरण', auditActor: 'व्यवस्थापक', auditTime: 'समय',
    FARMER: 'किसान', BUYER: 'खरीदार', TRANSPORT_PROVIDER: 'परिवहन प्रदाता', ADMIN: 'व्यवस्थापक'
  }
}

export default function AdminPage({ lang }) {
  const c = COPY[lang] || COPY.en
  const [users, setUsers] = useState([])
  const [stats, setStats] = useState(null)
  const [auditLogs, setAuditLogs] = useState([])
  const [query, setQuery] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)
  const [mandiRefreshing, setMandiRefreshing] = useState(false)
  const [mandiMessage, setMandiMessage] = useState('')

  async function refreshMandiPrices() {
    setMandiRefreshing(true)
    setMandiMessage('')
    try {
      const res = await client.post('/api/admin/mandi-prices/refresh', {})
      setMandiMessage(res.message || c.refreshDone)
      notifyToast(res.success ? 'success' : 'error', res.message || c.refreshDone)
    } catch (err) {
      setMandiMessage(err.message || c.error)
      notifyToast('error', err.message || c.error)
    } finally {
      setMandiRefreshing(false)
    }
  }

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      client.get('/api/admin/users'),
      client.get('/api/admin/stats'),
      client.get('/api/admin/audit-logs').catch(() => [])
    ])
      .then(([userData, statData, auditData]) => {
        if (!active) return
        setUsers(userData)
        setStats(statData)
        setAuditLogs(Array.isArray(auditData) ? auditData : [])
      })
      .catch(requestError => {
        if (active) setError(requestError.message || c.error)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [c.error, refresh])

  const filteredUsers = useMemo(() => {
    const term = query.trim().toLowerCase()
    if (!term) return users
    return users.filter(user => [user.name, user.email, user.role, user.district]
      .some(value => String(value || '').toLowerCase().includes(term)))
  }, [query, users])

  return (
    <section className="admin-page page-stack">
      <div className="page-heading">
        <div><p className="eyebrow">{c.title}</p><h1>{c.intro}</h1></div>
        <div className="mandi-admin-action">
          <button type="button" className="button-outline" disabled={mandiRefreshing} onClick={refreshMandiPrices}>
            <RefreshCw size={16} aria-hidden="true" /> {mandiRefreshing ? c.refreshingMandi : c.refreshMandi}
          </button>
        </div>
      </div>
      {mandiMessage && <p className="notice" role="status">{mandiMessage}</p>}
      {error && <div className="inline-alert" role="alert">{error} <button type="button" onClick={() => setRefresh(value => value + 1)}>{c.retry}</button></div>}
      {loading ? <SkeletonGrid count={4} /> : (
        <div className="metric-grid admin-metrics">
          {[
            [c.users, stats?.users, UsersRound],
            [c.listings, stats?.listings, Search],
            [c.crops, stats?.crops, ShieldCheck],
            [c.reports, stats?.openReports, ShieldCheck]
          ].map(([label, value, Icon]) => (
            <article className="metric-card metric-card-static" key={label}>
              <span className="metric-icon"><Icon aria-hidden="true" size={21} /></span>
              <span className="metric-label">{label}</span>
              <strong>{value ?? 0}</strong>
            </article>
          ))}
        </div>
      )}
      <section className="admin-table-card">
        <div className="table-heading">
          <div><h2>{c.account}</h2><p>{users.length} {c.users.toLowerCase()}</p></div>
          <label className="table-search">
            <Search aria-hidden="true" size={18} />
            <input type="search" value={query} onChange={event => setQuery(event.target.value)} placeholder={c.search} />
          </label>
        </div>
        {loading ? <SkeletonGrid count={2} /> : filteredUsers.length === 0 ? (
          <EmptyState title={users.length ? c.empty : c.noUsers} icon={UsersRound} />
        ) : (
          <div className="responsive-table-wrap">
            <table className="admin-table">
              <thead><tr>
                <th>{c.name}</th><th>{c.role}</th><th>{c.district}</th><th>{c.verification}</th><th>{c.phone}</th>
              </tr></thead>
              <tbody>
                {filteredUsers.map(user => (
                  <tr key={user.id}>
                    <td><div className="table-user"><InitialAvatar name={user.name} size="small" /><span><b>{user.name}</b><small>{user.email}</small></span></div></td>
                    <td><span className="role-label">{c[user.role] || user.role}</span></td>
                    <td>{user.district || '—'}</td>
                    <td><StatusBadge value={user.verificationStatus} lang={lang} /></td>
                    <td>{user.phoneVerified ? c.phoneVerified : c.phoneUnverified}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      <section className="admin-table-card">
        <div className="table-heading">
          <div><h2>{c.auditTitle}</h2></div>
        </div>
        {auditLogs.length === 0 ? (
          <EmptyState title={c.auditEmpty} icon={ShieldCheck} />
        ) : (
          <div className="responsive-table-wrap">
            <table className="admin-table">
              <thead><tr>
                <th>{c.auditAction}</th><th>{c.auditTarget}</th><th>{c.auditReason}</th><th>{c.auditActor}</th><th>{c.auditTime}</th>
              </tr></thead>
              <tbody>
                {auditLogs.map(log => (
                  <tr key={log.id}>
                    <td><b>{log.action}</b></td>
                    <td>{log.targetType} #{log.targetId ?? '—'}</td>
                    <td>{log.reason || '—'}</td>
                    <td>{log.actorName || '—'}</td>
                    <td>{log.createdAt ? String(log.createdAt).replace('T', ' ').slice(0, 19) : '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </section>
  )
}
