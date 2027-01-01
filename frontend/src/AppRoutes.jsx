import { useEffect, useState } from 'react'
import { ArrowRight, Globe2, LogIn } from 'lucide-react'
import { BrowserRouter, Link, Navigate, Outlet, Route, Routes, useLocation, useNavigate, useParams } from 'react-router-dom'
import { useAuth } from './auth/AuthContext.jsx'
import AppShell from './layout/AppShell.jsx'
import DealsPage from './deals/DealsPage.jsx'
import FarmPage from './farm/FarmPage.jsx'
import HistoryPage from './deals/HistoryPage.jsx'
import MatchingPage from './marketplace/MatchingPage.jsx'
import MarketplaceHub from './marketplace/MarketplaceHub.jsx'
import OffersPage from './offers/OffersPage.jsx'
import AdminPage from './pages/AdminPage.jsx'
import AuthPage from './pages/AuthPage.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import LandingPage from './pages/LandingPage.jsx'
import MandiPricesPage from './pages/MandiPricesPage.jsx'
import MarketplaceDetailPage from './pages/MarketplaceDetailPage.jsx'
import ProfilePage from './profile/ProfilePage.jsx'
import TransportPage from './transport/TransportPage.jsx'
import { BrandMark, EmptyState, SkeletonGrid, ToastViewport, notifyToast } from './ui/DesignSystem.jsx'

const PUBLIC_COPY = {
  en: {
    tagline: 'A direct connection between farmers and buyers',
    signIn: 'Sign in', register: 'Create account', dashboard: 'Go to workspace',
    language: 'Switch to Hindi',
    footer: 'Direct connections. Clear information. Decisions made by you.'
  },
  hi: {
    tagline: 'किसानों और खरीदारों का सीधा संपर्क',
    signIn: 'लॉग इन', register: 'खाता बनाएँ', dashboard: 'कार्यक्षेत्र खोलें',
    language: 'अंग्रेज़ी में बदलें',
    footer: 'सीधा संपर्क। स्पष्ट जानकारी। निर्णय आपके।'
  }
}

const HOME_PATH = {
  FARMER: '/marketplace/listings',
  BUYER: '/marketplace/requirements',
  TRANSPORT_PROVIDER: '/transport',
  ADMIN: '/admin'
}

function PublicLayout({ lang, onLanguageChange, user }) {
  const c = PUBLIC_COPY[lang] || PUBLIC_COPY.en
  return (
    <div className="public-shell">
      <header className="public-topbar">
        <Link className="brand-link" to={user ? '/dashboard' : '/'}>
          <BrandMark />
          <span className="brand-name">AgriConnect<small>{c.tagline}</small></span>
        </Link>
        <nav className="public-actions" aria-label={lang === 'hi' ? 'सार्वजनिक नेविगेशन' : 'Public navigation'}>
          <button type="button" className="language-toggle" onClick={onLanguageChange} aria-label={c.language}>
            <Globe2 aria-hidden="true" size={17} />{lang === 'hi' ? 'English' : 'हिंदी'}
          </button>
          {user ? (
            <Link className="button-primary" to="/dashboard">{c.dashboard}<ArrowRight size={17} /></Link>
          ) : (
            <>
              <Link className="public-login-link" to="/login"><LogIn size={17} />{c.signIn}</Link>
              <Link className="button-primary" to="/register">{c.register}<ArrowRight size={17} /></Link>
            </>
          )}
        </nav>
      </header>
      <Outlet />
      <footer className="public-footer">
        <BrandMark /><span>AgriConnect</span><p>{c.footer}</p>
      </footer>
    </div>
  )
}

function ProtectedLayout({ lang, onLanguageChange, onLogout, user, loading }) {
  const location = useLocation()
  if (loading) {
    return <main className="protected-loading"><SkeletonGrid count={4} /></main>
  }
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  return (
    <AppShell user={user} lang={lang} onLanguageChange={onLanguageChange} onLogout={onLogout}>
      <Outlet />
    </AppShell>
  )
}

function RoleRoute({ user, roles, children }) {
  if (!roles.includes(user.role)) return <Navigate to="/dashboard" replace />
  return children
}

function MarketplaceRoute({ user, lang }) {
  const { kind } = useParams()
  if (kind !== 'listings' && kind !== 'requirements') return <Navigate to="/marketplace/listings" replace />
  return <MarketplaceHub user={user} lang={lang} kind={kind} />
}

function MarketplaceRecordRoute({ user, lang }) {
  const { kind } = useParams()
  if (kind !== 'listings' && kind !== 'requirements') return <Navigate to="/marketplace/listings" replace />
  return <MarketplaceDetailPage user={user} lang={lang} />
}

function MissingPage({ lang }) {
  const copy = lang === 'hi'
    ? { title: 'यह पेज नहीं मिला', action: 'डैशबोर्ड पर जाएँ' }
    : { title: 'We could not find this page', action: 'Open dashboard' }
  return <EmptyState title={copy.title} action={<Link className="button-primary" to="/dashboard">{copy.action}</Link>} />
}

function WorkspaceRoutes() {
  const { user, loading, logout, error } = useAuth()
  const [lang, setLang] = useState(() => localStorage.getItem('agriconnect.language') || 'hi')
  const navigate = useNavigate()

  // On login / profile load, user profile preferredLanguage wins
  useEffect(() => {
    if (user?.preferredLanguage) {
      const profileLang = String(user.preferredLanguage).toLowerCase().startsWith('hi') ? 'hi' : 'en'
      localStorage.setItem('agriconnect.language', profileLang)
      setLang(profileLang)
    }
  }, [user?.id, user?.preferredLanguage])

  useEffect(() => {
    if (error) notifyToast('error', error)
  }, [error])

  function changeLanguage() {
    const next = lang === 'en' ? 'hi' : 'en'
    localStorage.setItem('agriconnect.language', next)
    setLang(next)
  }

  function changeProfileLanguage(next) {
    localStorage.setItem('agriconnect.language', next)
    setLang(next)
  }

  function signOut() {
    logout()
    navigate('/', { replace: true })
  }

  return (
    <>
      <Routes>
        <Route element={<PublicLayout lang={lang} onLanguageChange={changeLanguage} user={user} />}>
          <Route path="/" element={<LandingPage lang={lang} />} />
          <Route path="/login" element={user ? <Navigate to="/dashboard" replace /> : <AuthPage mode="login" lang={lang} />} />
          <Route path="/register" element={user ? <Navigate to="/dashboard" replace /> : <AuthPage mode="register" lang={lang} />} />
        </Route>
        <Route element={<ProtectedLayout lang={lang} onLanguageChange={changeLanguage} onLogout={signOut} user={user} loading={loading} />}>
          <Route path="/dashboard" element={<DashboardPage user={user} lang={lang} />} />
          <Route path="/marketplace" element={<Navigate to={HOME_PATH[user?.role] || '/marketplace/listings'} replace />} />
          <Route path="/marketplace/:kind" element={<RoleRoute user={user} roles={['FARMER', 'BUYER']}><MarketplaceRoute user={user} lang={lang} /></RoleRoute>} />
          <Route path="/marketplace/:kind/:id" element={<RoleRoute user={user} roles={['FARMER', 'BUYER']}><MarketplaceRecordRoute user={user} lang={lang} /></RoleRoute>} />
          <Route path="/mandi" element={<RoleRoute user={user} roles={['FARMER', 'BUYER', 'ADMIN']}><MandiPricesPage user={user} lang={lang} /></RoleRoute>} />
          <Route path="/matches" element={<RoleRoute user={user} roles={['FARMER', 'BUYER']}><MatchingPage user={user} lang={lang} /></RoleRoute>} />
          <Route path="/offers" element={<RoleRoute user={user} roles={['FARMER', 'BUYER']}><OffersPage user={user} lang={lang} /></RoleRoute>} />
          <Route path="/deals" element={<RoleRoute user={user} roles={['FARMER', 'BUYER', 'TRANSPORT_PROVIDER']}><DealsPage user={user} lang={lang} onShowHistory={() => navigate('/history')} /></RoleRoute>} />
          <Route path="/history" element={<RoleRoute user={user} roles={['FARMER', 'BUYER', 'TRANSPORT_PROVIDER']}><HistoryPage user={user} lang={lang} onBack={() => navigate('/deals')} /></RoleRoute>} />
          <Route path="/profile" element={<ProfilePage onLanguageChange={changeProfileLanguage} lang={lang} />} />
          <Route path="/admin" element={<RoleRoute user={user} roles={['ADMIN']}><AdminPage lang={lang} /></RoleRoute>} />
          <Route path="/farm" element={<RoleRoute user={user} roles={['FARMER']}><FarmPage lang={lang} /></RoleRoute>} />
          <Route path="/farm/seasons/:seasonId" element={<RoleRoute user={user} roles={['FARMER']}><FarmPage lang={lang} /></RoleRoute>} />
          <Route path="/transport" element={<RoleRoute user={user} roles={['FARMER', 'BUYER', 'TRANSPORT_PROVIDER']}><TransportPage lang={lang} user={user} /></RoleRoute>} />
          <Route path="*" element={<MissingPage lang={lang} />} />
        </Route>
      </Routes>
      <ToastViewport />
    </>
  )
}

export default function AppRoutes() {
  return <BrowserRouter><WorkspaceRoutes /></BrowserRouter>
}
