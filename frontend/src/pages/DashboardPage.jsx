import { useEffect, useState } from 'react'
import { ArrowRight, BadgeIndianRupee, ClipboardList, HandCoins, PackageCheck, Plus, Search, Sprout, Truck, UsersRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import client from '../api/client.js'
import { EmptyState, InitialAvatar, SkeletonGrid } from '../ui/DesignSystem.jsx'

const COPY = {
  en: {
    greeting: 'Good to see you', farmerIntro: 'Your farm-to-market workspace is ready.',
    buyerIntro: 'Your sourcing workspace is ready.', providerIntro: 'Your transport workspace is ready.',
    adminIntro: 'Your administration workspace is ready.', myListings: 'My crop listings',
    myRequirements: 'My requirements', receivedOffers: 'Offers received', activeDeals: 'Active deals',
    pendingPayments: 'Payments to record', vehicles: 'Transport vehicles', bookings: 'My bookings',
    users: 'Registered users', openReports: 'Open reports', listings: 'Listings', crops: 'Crop catalog',
    quickActions: 'Quick actions', createListing: 'Create a listing', createRequirement: 'Post a requirement',
    browse: 'Browse marketplace', matches: 'See my matches', offers: 'Review offers',
    deals: 'Open deals', profile: 'Update profile', transport: 'Find transport', farm: 'Farm records',
    admin: 'Review users', loading: 'Loading your workspace…', error: 'Could not load dashboard data.',
    retry: 'Try again', emptyTitle: 'A clear start', emptyDescription: 'Create a listing or requirement to see your activity here.',
    getStarted: 'Get started', statError: 'Some dashboard information could not be loaded.'
  },
  hi: {
    greeting: 'आपका स्वागत है', farmerIntro: 'आपका खेत-बाज़ार कार्यक्षेत्र तैयार है।',
    buyerIntro: 'आपका खरीद कार्यक्षेत्र तैयार है।', providerIntro: 'आपका परिवहन कार्यक्षेत्र तैयार है।',
    adminIntro: 'आपका प्रशासन कार्यक्षेत्र तैयार है।', myListings: 'मेरी फसल सूचियाँ',
    myRequirements: 'मेरी खरीद माँग', receivedOffers: 'मिले प्रस्ताव', activeDeals: 'जारी सौदे',
    pendingPayments: 'दर्ज करने वाले भुगतान', vehicles: 'परिवहन वाहन', bookings: 'मेरी बुकिंग',
    users: 'पंजीकृत उपयोगकर्ता', openReports: 'खुली रिपोर्ट', listings: 'सूचियाँ', crops: 'फसल सूची',
    quickActions: 'त्वरित काम', createListing: 'फसल सूची बनाएँ', createRequirement: 'खरीद माँग पोस्ट करें',
    browse: 'मार्केटप्लेस देखें', matches: 'मेरे मिलान देखें', offers: 'प्रस्ताव देखें',
    deals: 'सौदे खोलें', profile: 'प्रोफ़ाइल बदलें', transport: 'परिवहन खोजें', farm: 'खेत का हिसाब',
    admin: 'उपयोगकर्ता देखें', loading: 'आपका कार्यक्षेत्र लोड हो रहा है…', error: 'डैशबोर्ड जानकारी लोड नहीं हुई।',
    retry: 'फिर कोशिश करें', emptyTitle: 'शुरुआत के लिए तैयार', emptyDescription: 'यहाँ अपनी गतिविधि देखने के लिए फसल सूची या माँग बनाएँ।',
    getStarted: 'शुरू करें', statError: 'डैशबोर्ड की कुछ जानकारी लोड नहीं हो सकी।'
  }
}

function pageContent(data) {
  return Array.isArray(data) ? data : data?.content || []
}

export default function DashboardPage({ user, lang }) {
  const c = COPY[lang] || COPY.en
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refresh, setRefresh] = useState(0)
  const isFarmer = user.role === 'FARMER'
  const isBuyer = user.role === 'BUYER'
  const isProvider = user.role === 'TRANSPORT_PROVIDER'
  const intro = isFarmer ? c.farmerIntro : isBuyer ? c.buyerIntro : isProvider ? c.providerIntro : c.adminIntro

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    const requests = user.role === 'FARMER' || user.role === 'BUYER'
      ? Promise.all([
        client.get(user.role === 'FARMER' ? '/api/listings/mine?page=0&size=100' : '/api/requirements/mine?page=0&size=100'),
        client.get('/api/offers/mine'),
        client.get('/api/deals/mine')
      ]).then(([records, offers, deals]) => ({
        records: pageContent(records),
        receivedOffers: offers.filter(offer => offer.toUserId === user.id).length,
        activeDeals: deals.filter(deal => !['COMPLETED', 'CANCELLED'].includes(deal.status)).length,
        pendingPayments: deals.filter(deal => deal.paymentStatus !== 'PAID').length
      }))
      : user.role === 'TRANSPORT_PROVIDER'
        ? Promise.all([client.get('/api/transport/vehicles'), client.get('/api/transport/bookings/mine')])
          .then(([vehicles, bookings]) => ({ vehicles, bookings }))
        : Promise.all([client.get('/api/admin/stats'), client.get('/api/admin/users')])
          .then(([adminStats, users]) => ({ adminStats, users }))

    requests.then(result => {
      if (active) setStats(result)
    }).catch(requestError => {
      if (active) setError(requestError.message || c.error)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [c.error, refresh, user.id, user.role])

  const metrics = isFarmer || isBuyer
    ? [
      { label: isFarmer ? c.myListings : c.myRequirements, value: stats?.records?.length, icon: ClipboardList, href: isFarmer ? '/marketplace/listings' : '/marketplace/requirements' },
      { label: c.receivedOffers, value: stats?.receivedOffers, icon: HandCoins, href: '/offers' },
      { label: c.activeDeals, value: stats?.activeDeals, icon: PackageCheck, href: '/deals' },
      { label: c.pendingPayments, value: stats?.pendingPayments, icon: BadgeIndianRupee, href: '/deals' }
    ]
    : isProvider
      ? [
        { label: c.vehicles, value: stats?.vehicles?.length, icon: Truck, href: '/transport' },
        { label: c.bookings, value: stats?.bookings?.length, icon: ClipboardList, href: '/transport' },
        { label: c.activeDeals, value: stats?.bookings?.filter(booking => booking.status === 'CONFIRMED').length, icon: PackageCheck, href: '/deals' }
      ]
      : [
        { label: c.users, value: stats?.adminStats?.users, icon: UsersRound, href: '/admin' },
        { label: c.listings, value: stats?.adminStats?.listings, icon: ClipboardList, href: '/admin' },
        { label: c.crops, value: stats?.adminStats?.crops, icon: PackageCheck, href: '/admin' },
        { label: c.openReports, value: stats?.adminStats?.openReports, icon: BadgeIndianRupee, href: '/admin' }
      ]

  const quickActions = isFarmer
    ? [
      { label: c.createListing, href: '/marketplace/listings', icon: Plus, primary: true },
      { label: c.matches, href: '/matches', icon: Search },
      { label: c.offers, href: '/offers', icon: HandCoins },
      { label: c.transport, href: '/transport', icon: Truck },
      { label: c.farm, href: '/farm', icon: Sprout }
    ]
    : isBuyer
      ? [
        { label: c.createRequirement, href: '/marketplace/requirements', icon: Plus, primary: true },
        { label: c.browse, href: '/marketplace/listings', icon: Search },
        { label: c.offers, href: '/offers', icon: HandCoins },
        { label: c.deals, href: '/deals', icon: PackageCheck }
      ]
      : isProvider
        ? [
          { label: c.transport, href: '/transport', icon: Truck, primary: true },
          { label: c.deals, href: '/deals', icon: PackageCheck },
          { label: c.profile, href: '/profile', icon: UsersRound }
        ]
        : [{ label: c.admin, href: '/admin', icon: UsersRound, primary: true }]

  return (
    <section className="dashboard-page page-stack">
      <div className="dashboard-welcome">
        <div>
          <p className="eyebrow">{c.greeting}</p>
          <h1>{user.name}</h1>
          <p>{intro}</p>
        </div>
        <InitialAvatar name={user.name} size="large" />
      </div>
      {error && <div className="inline-alert" role="alert">{c.statError} <button type="button" onClick={() => setRefresh(value => value + 1)}>{c.retry}</button></div>}
      {loading ? <SkeletonGrid count={4} /> : (
        <div className="metric-grid">
          {metrics.map(metric => {
            const Icon = metric.icon
            return (
              <Link to={metric.href} className="metric-card" key={metric.label}>
                <span className="metric-icon"><Icon aria-hidden="true" size={22} /></span>
                <span className="metric-label">{metric.label}</span>
                <strong>{metric.value ?? 0}</strong>
                <ArrowRight className="metric-arrow" aria-hidden="true" size={18} />
              </Link>
            )
          })}
        </div>
      )}
      {!loading && (isFarmer || isBuyer) && stats?.records?.length === 0 && (
        <EmptyState title={c.emptyTitle} description={c.emptyDescription}
          action={<Link className="button-primary" to="/marketplace/listings">{c.getStarted}<ArrowRight size={17} /></Link>} />
      )}
      <section className="quick-actions-section">
        <div className="section-heading">
          <p className="eyebrow">{c.quickActions}</p>
        </div>
        <div className="quick-action-grid">
          {quickActions.map(action => {
            const Icon = action.icon
            return (
              <Link to={action.href} key={action.label} className={`quick-action ${action.primary ? 'quick-action-primary' : ''}`}>
                <Icon aria-hidden="true" size={21} /><span>{action.label}</span><ArrowRight aria-hidden="true" size={17} />
              </Link>
            )
          })}
        </div>
      </section>
    </section>
  )
}
