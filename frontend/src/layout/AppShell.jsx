import { useState } from 'react'
import { BadgeIndianRupee, ClipboardList, Home, LayoutDashboard, LogOut, Menu, MessageSquareText, PackageSearch, Sprout, TrendingUp, Truck, UserRound, X } from 'lucide-react'
import { Link, NavLink } from 'react-router-dom'
import { BrandMark, InitialAvatar } from '../ui/DesignSystem.jsx'

const LABELS = {
  en: {
    home: 'Home', marketplace: 'Marketplace', mandi: 'Mandi prices', matches: 'Matches', offers: 'Offers',
    deals: 'Deals', farm: 'Farm records', transport: 'Transport', admin: 'Admin',
    profile: 'Profile', logout: 'Sign out', language: 'हिंदी', account: 'Account menu',
    openMenu: 'Open navigation', closeMenu: 'Close navigation',
    tagline: 'A direct connection between farmers and buyers',
    FARMER: 'Farmer', BUYER: 'Buyer', TRANSPORT_PROVIDER: 'Transport provider', ADMIN: 'Administrator'
  },
  hi: {
    home: 'होम', marketplace: 'मार्केटप्लेस', mandi: 'मंडी भाव', matches: 'मिलान', offers: 'प्रस्ताव',
    deals: 'सौदे', farm: 'खेत का हिसाब', transport: 'परिवहन', admin: 'व्यवस्थापक',
    profile: 'प्रोफ़ाइल', logout: 'लॉग आउट', language: 'English', account: 'खाता मेनू',
    openMenu: 'नेविगेशन खोलें', closeMenu: 'नेविगेशन बंद करें',
    tagline: 'किसानों और खरीदारों का सीधा संपर्क',
    FARMER: 'किसान', BUYER: 'खरीदार', TRANSPORT_PROVIDER: 'परिवहन प्रदाता', ADMIN: 'व्यवस्थापक'
  }
}

const DESKTOP_ITEMS = {
  FARMER: ['home', 'marketplace', 'mandi', 'matches', 'offers', 'deals', 'farm', 'transport'],
  BUYER: ['home', 'marketplace', 'mandi', 'matches', 'offers', 'deals', 'transport'],
  TRANSPORT_PROVIDER: ['transport', 'deals'],
  ADMIN: ['admin', 'mandi']
}

const MOBILE_ITEMS = {
  FARMER: ['home', 'marketplace', 'matches', 'deals', 'profile'],
  BUYER: ['home', 'marketplace', 'matches', 'deals', 'profile'],
  TRANSPORT_PROVIDER: ['transport', 'deals', 'profile'],
  ADMIN: ['admin', 'profile']
}

const PATHS = {
  home: '/dashboard',
  marketplace: '/marketplace/listings',
  mandi: '/mandi',
  matches: '/matches',
  offers: '/offers',
  deals: '/deals',
  farm: '/farm',
  transport: '/transport',
  admin: '/admin',
  profile: '/profile'
}

const ICONS = {
  home: Home,
  marketplace: PackageSearch,
  mandi: TrendingUp,
  matches: BadgeIndianRupee,
  offers: MessageSquareText,
  deals: ClipboardList,
  farm: Sprout,
  transport: Truck,
  admin: LayoutDashboard,
  profile: UserRound
}

function NavigationLink({ item, label, icon: Icon, onClick, mobile = false }) {
  return (
    <NavLink to={PATHS[item]} end={item === 'home'} onClick={onClick}
      className={({ isActive }) => `nav-link ${mobile ? 'mobile-nav-link' : ''} ${isActive ? 'is-active' : ''}`}>
      <Icon aria-hidden="true" size={mobile ? 20 : 18} />
      <span>{label}</span>
    </NavLink>
  )
}

export default function AppShell({ user, lang, onLanguageChange, onLogout, children }) {
  const c = LABELS[lang] || LABELS.en
  const [profileMenuOpen, setProfileMenuOpen] = useState(false)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const desktopItems = DESKTOP_ITEMS[user.role] || []
  const mobileItems = MOBILE_ITEMS[user.role] || ['home', 'profile']

  function closeMenus() {
    setMobileMenuOpen(false)
    setProfileMenuOpen(false)
  }

  return (
    <div className={`app-shell ${lang === 'hi' ? 'language-hi' : ''}`}>
      <header className="topbar">
        <Link className="brand-link" to="/dashboard" aria-label={lang === 'hi' ? 'AgriConnect होम' : 'AgriConnect home'} onClick={closeMenus}>
          <BrandMark />
          <span className="brand-name">AgriConnect<small>{c.tagline}</small></span>
        </Link>
        <nav className="desktop-nav" aria-label={lang === 'hi' ? 'मुख्य नेविगेशन' : 'Main navigation'}>
          {desktopItems.map(item => {
            const Icon = ICONS[item]
            return <NavigationLink key={item} item={item} label={c[item]} icon={Icon} />
          })}
        </nav>
        <div className="topbar-actions">
          <button type="button" className="language-toggle" onClick={onLanguageChange} aria-label={lang === 'hi' ? 'Switch to English' : 'हिंदी में बदलें'}>
            {c.language}
          </button>
          <div className="profile-menu-wrap">
            <button type="button" className="profile-menu-trigger" aria-expanded={profileMenuOpen}
              aria-label={c.account} onClick={() => setProfileMenuOpen(value => !value)}>
              <InitialAvatar name={user.name} size="small" />
              <span className="profile-trigger-copy"><b>{user.name}</b><small>{c[user.role] || user.role}</small></span>
              <UserRound aria-hidden="true" size={17} />
            </button>
            {profileMenuOpen && (
              <div className="profile-menu">
                <Link to="/profile" onClick={closeMenus}><UserRound size={17} />{c.profile}</Link>
                <button type="button" onClick={() => { closeMenus(); onLogout() }}><LogOut size={17} />{c.logout}</button>
              </div>
            )}
          </div>
          <button type="button" className="mobile-menu-toggle" aria-label={mobileMenuOpen ? c.closeMenu : c.openMenu}
            aria-expanded={mobileMenuOpen} onClick={() => setMobileMenuOpen(value => !value)}>
            {mobileMenuOpen ? <X size={21} /> : <Menu size={21} />}
          </button>
        </div>
      </header>
      {mobileMenuOpen && (
        <nav className="mobile-menu-panel" aria-label={c.openMenu}>
          {desktopItems.filter(item => item !== 'home').map(item => {
            const Icon = ICONS[item]
            return <NavigationLink key={item} item={item} label={c[item]} icon={Icon} onClick={closeMenus} />
          })}
          <button type="button" onClick={() => { closeMenus(); onLogout() }}><LogOut size={18} />{c.logout}</button>
        </nav>
      )}
      <main className="shell-content">{children}</main>
      <nav className={`mobile-bottom-nav mobile-bottom-nav-${user.role.toLowerCase()}`} aria-label={lang === 'hi' ? 'मुख्य नेविगेशन' : 'Main navigation'}>
        {mobileItems.map(item => {
          const Icon = ICONS[item]
          return <NavigationLink key={item} item={item} label={c[item]} icon={Icon} mobile />
        })}
      </nav>
    </div>
  )
}
