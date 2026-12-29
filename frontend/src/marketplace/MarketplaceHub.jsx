import { NavLink } from 'react-router-dom'
import MarketplacePage from './MarketplacePage.jsx'

const COPY = {
  en: { listings: 'Crop listings', requirements: 'Buyer requirements' },
  hi: { listings: 'फसल सूची', requirements: 'खरीदार की माँग' }
}

export default function MarketplaceHub({ lang, user, kind = 'listings' }) {
  const c = COPY[lang] || COPY.en

  return (
    <section className="marketplace-hub">
      <div className="marketplace-switcher" role="tablist" aria-label={lang === 'hi' ? 'मार्केटप्लेस अनुभाग' : 'Marketplace sections'}>
        {['listings', 'requirements'].map(section => (
          <NavLink key={section} to={`/marketplace/${section}`} role="tab" aria-selected={kind === section}
            className={({ isActive }) => `marketplace-tab ${isActive ? 'is-active' : ''}`}>
            {c[section]}
          </NavLink>
        ))}
      </div>
      <MarketplacePage key={kind} kind={kind} lang={lang} user={user} />
    </section>
  )
}
