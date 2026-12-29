import { renderToStaticMarkup } from 'react-dom/server'
import { describe, expect, it } from 'vitest'
import { StatusBadge } from './DesignSystem.jsx'

describe('StatusBadge', () => {
  it('localizes pending and paid states with their visual tone', () => {
    const pending = renderToStaticMarkup(<StatusBadge value="PENDING" lang="hi" />)
    const paid = renderToStaticMarkup(<StatusBadge value="PAID" lang="en" />)

    expect(pending).toContain('status-warning')
    expect(pending).toContain('लंबित')
    expect(paid).toContain('status-success')
    expect(paid).toContain('Paid')
  })
})
