// @vitest-environment jsdom
import React from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import '@testing-library/jest-dom/vitest'
import { MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import Shell from './Shell'
import api from '../api/client'

vi.mock('../api/client', () => ({
  default: { get: vi.fn(() => Promise.resolve({ data: 0 })), post: vi.fn() },
  errorMessage: () => 'Request failed',
}))
vi.mock('./NotificationPanel', () => ({ default: () => null }))

beforeEach(() => {
  sessionStorage.setItem(
    'user',
    JSON.stringify({ id: 1, role: 'EMPLOYEE', fullName: 'QA Employee' }),
  )
})
afterEach(() => {
  cleanup()
  sessionStorage.clear()
})
const mount = () =>
  render(
    <QueryClientProvider client={new QueryClient()}>
      <MemoryRouter>
        <Shell>
          <p>Page content</p>
        </Shell>
      </MemoryRouter>
    </QueryClientProvider>,
  )

describe('Shell layout', () => {
  it('does not offset the content a second time next to the sidebar', () => {
    mount()
    // The permanent sidebar already takes 220px of the flex row, so the content needs no extra left margin.
    expect(getComputedStyle(screen.getByRole('main')).marginLeft).not.toBe('220px')
  })

  it('has a menu button that opens the navigation on small screens', () => {
    mount()
    const links = () => screen.getAllByRole('link', { name: 'Tickets', hidden: true })
    expect(links()).toHaveLength(1)
    fireEvent.click(screen.getByRole('button', { name: 'Open menu' }))
    expect(links()).toHaveLength(2)
  })

  it('closes the phone menu after choosing a page', async () => {
    mount()
    fireEvent.click(screen.getByRole('button', { name: 'Open menu' }))
    const [, phoneLink] = screen.getAllByRole('link', { name: 'Tickets', hidden: true })
    fireEvent.click(phoneLink)
    await vi.waitFor(() =>
      expect(screen.getAllByRole('link', { name: 'Tickets', hidden: true })).toHaveLength(1),
    )
  })
})
