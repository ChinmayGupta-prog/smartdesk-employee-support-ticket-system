// @vitest-environment jsdom
import React from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import '@testing-library/jest-dom/vitest'
import { Link, MemoryRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import App from './Routes'
import NotificationPanel from '../components/NotificationPanel'
import api from '../api/client'

vi.mock('../api/client', () => ({
  default: { get: vi.fn(), patch: vi.fn(), post: vi.fn() },
  errorMessage: () => 'Request failed',
}))
vi.mock('../components/Shell', () => ({ default: ({ children }) => <main>{children}</main> }))

let client
beforeEach(() => {
  vi.clearAllMocks()
  sessionStorage.setItem('user', JSON.stringify({ id: 1, role: 'ADMIN', fullName: 'QA Admin' }))
  client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  })
})
afterEach(() => {
  cleanup()
  client.clear()
  sessionStorage.clear()
})

function mount(component) {
  return render(<QueryClientProvider client={client}>{component}</QueryClientProvider>)
}

describe('pagination and search', () => {
  it('loads users from later pages and can return to page one', async () => {
    api.get.mockImplementation((path, config) => {
      if (path === '/admin-transfers') {
        return Promise.resolve({ data: [] })
      }

      const page = config.params.page
      return Promise.resolve({
        data: {
          totalPages: 2,
          content: [
            {
              id: page + 2,
              fullName: page ? 'Later user' : 'First user',
              role: 'EMPLOYEE',
              accountState: 'ACTIVE',
              active: true,
              email: 'qa@example.com',
              employeeId: 'QA',
              department: 'QA',
            },
          ],
        },
      })
    })
    mount(
      <MemoryRouter initialEntries={['/admin/users']}>
        <App />
      </MemoryRouter>,
    )
    expect(await screen.findByText('First user')).toBeInTheDocument()
    fireEvent.click(
      within(screen.getByRole('navigation', { name: 'User pages' })).getByRole('button', {
        name: 'Go to next page',
      }),
    )
    expect(await screen.findByText('Later user')).toBeInTheDocument()
    expect(api.get).toHaveBeenCalledWith(
      '/users',
      expect.objectContaining({ params: expect.objectContaining({ page: 1 }) }),
    )
    fireEvent.click(
      within(screen.getByRole('navigation', { name: 'User pages' })).getByRole('button', {
        name: 'Go to previous page',
      }),
    )
    expect(await screen.findByText('First user')).toBeInTheDocument()
  })

  it('resets ticket search to page one from a later page', async () => {
    api.get.mockResolvedValue({ data: { content: [], totalPages: 3 } })
    mount(
      <MemoryRouter initialEntries={['/tickets']}>
        <App />
      </MemoryRouter>,
    )
    const next = await screen.findByRole('button', { name: 'Go to next page' })
    fireEvent.click(next)
    await waitFor(() =>
      expect(api.get).toHaveBeenCalledWith('/tickets', {
        params: expect.objectContaining({ page: 1 }),
      }),
    )
    fireEvent.change(screen.getByLabelText('Search ticket or title'), {
      target: { value: 'printer' },
    })
    await waitFor(() =>
      expect(api.get).toHaveBeenLastCalledWith('/tickets', {
        params: expect.objectContaining({ page: 0, query: 'printer' }),
      }),
    )
  })

  it('clears the status filter and page when the Tickets menu link is used', async () => {
    api.get.mockResolvedValue({ data: { content: [], totalPages: 3 } })
    mount(
      <MemoryRouter initialEntries={['/tickets?status=OPEN']}>
        <Link to="/tickets">Tickets menu</Link>
        <App />
      </MemoryRouter>,
    )
    fireEvent.click(await screen.findByRole('button', { name: 'Go to next page' }))
    await waitFor(() =>
      expect(api.get).toHaveBeenLastCalledWith('/tickets', {
        params: expect.objectContaining({ page: 1, status: 'OPEN' }),
      }),
    )
    fireEvent.click(screen.getByText('Tickets menu'))
    await waitFor(() =>
      expect(api.get).toHaveBeenLastCalledWith('/tickets', {
        params: expect.objectContaining({ page: 0, status: undefined }),
      }),
    )
  })

  it('loads older notifications and marks one read on its page', async () => {
    let read = false
    api.get.mockImplementation((path, config) => {
      const page = config.params.page
      return Promise.resolve({
        data: {
          totalPages: 2,
          content: [
            {
              id: page + 10,
              message: page ? 'Older notification' : 'Recent notification',
              read: page ? read : false,
              createdAt: '2026-09-16T00:00:00Z',
            },
          ],
        },
      })
    })
    api.patch.mockImplementation(() => {
      read = true
      return Promise.resolve({ data: { read: true } })
    })
    mount(<NotificationPanel open close={() => {}} userId={1} />)
    expect(await screen.findByText('Recent notification')).toBeInTheDocument()
    fireEvent.click(
      within(screen.getByRole('navigation', { name: 'Notification pages' })).getByRole('button', {
        name: 'Go to next page',
      }),
    )
    expect(await screen.findByText('Older notification')).toBeInTheDocument()
    fireEvent.click(screen.getByText('Older notification'))
    await waitFor(() => expect(api.patch).toHaveBeenCalledWith('/notifications/11/read'))
    await waitFor(() =>
      expect(client.getQueryData(['notifications', 1, 2]).content[0].read).toBe(true),
    )
    expect(screen.getByText('Older notification')).toBeInTheDocument()
  })

  it('shows notification load errors without a misleading empty state', async () => {
    api.get.mockRejectedValue(new Error('offline'))
    mount(<NotificationPanel open close={() => {}} userId={1} />)
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    expect(screen.queryByText('No notifications on this page.')).not.toBeInTheDocument()
  })
})

describe('ticket detail errors', () => {
  it('shows an error message instead of a blank page when the ticket cannot be loaded', async () => {
    api.get.mockRejectedValue(new Error('not found'))
    mount(
      <MemoryRouter initialEntries={['/tickets/999']}>
        <App />
      </MemoryRouter>,
    )
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    expect(screen.getByRole('link', { name: 'Back to tickets' })).toHaveAttribute(
      'href',
      '/tickets',
    )
  })
})

describe('promoted agent and their own tickets', () => {
  const creator = { id: 5, fullName: 'Promoted Agent' }
  const other = { id: 6, fullName: 'Other Agent' }
  const ticket = (over = {}) => ({
    id: 7,
    ticketNumber: 'SD-7',
    title: 'Printer',
    description: 'Offline',
    priority: 'MEDIUM',
    status: 'RESOLVED',
    category: 'IT',
    employee: creator,
    assignedAgent: other,
    resolution: 'Fixed',
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    comments: [],
    attachments: [],
    history: [],
    ...over,
  })

  const open = (user, t) => {
    sessionStorage.setItem('user', JSON.stringify(user))
    api.get.mockImplementation((path) =>
      Promise.resolve({ data: path === '/users/agents' ? [creator, other] : t }),
    )
    mount(
      <MemoryRouter initialEntries={['/tickets/7']}>
        <App />
      </MemoryRouter>,
    )
  }

  it('lets an agent close or reopen a resolved ticket they created', async () => {
    open({ id: 5, role: 'SUPPORT_AGENT', fullName: 'Promoted Agent' }, ticket())
    expect(await screen.findByRole('button', { name: 'Close ticket' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Reopen' })).toBeInTheDocument()
  })

  it('hides agent actions on a ticket the agent created', async () => {
    open(
      { id: 5, role: 'SUPPORT_AGENT', fullName: 'Promoted Agent' },
      ticket({ status: 'IN_PROGRESS', assignedAgent: creator }),
    )
    await screen.findByText('Printer')
    expect(screen.queryByRole('button', { name: /Move to/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Resolve ticket' })).not.toBeInTheDocument()
  })

  it('still shows agent actions on a ticket assigned to the agent by someone else', async () => {
    open(
      { id: 6, role: 'SUPPORT_AGENT', fullName: 'Other Agent' },
      ticket({ status: 'IN_PROGRESS' }),
    )
    expect(await screen.findByRole('button', { name: 'Resolve ticket' })).toBeInTheDocument()
    expect(
      await screen.findByRole('button', { name: /Move to WAITING FOR EMPLOYEE/ }),
    ).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Close ticket' })).not.toBeInTheDocument()
  })

  it('does not offer the ticket creator in the admin assign list', async () => {
    open(
      { id: 1, role: 'ADMIN', fullName: 'QA Admin' },
      ticket({ status: 'OPEN', assignedAgent: null }),
    )
    fireEvent.mouseDown(await screen.findByRole('combobox'))
    const options = within(await screen.findByRole('listbox'))
      .getAllByRole('option')
      .map((o) => o.textContent)
    expect(options).toEqual(['Other Agent'])
  })

  it('tells the admin to reassign a ticket that is assigned to its creator', async () => {
    open(
      { id: 1, role: 'ADMIN', fullName: 'QA Admin' },
      ticket({ status: 'ASSIGNED', assignedAgent: creator }),
    )
    expect(await screen.findByText(/assigned to the person who created it/i)).toBeInTheDocument()
  })

  it("marks an agent's own tickets in the list", async () => {
    sessionStorage.setItem(
      'user',
      JSON.stringify({ id: 5, role: 'SUPPORT_AGENT', fullName: 'Promoted Agent' }),
    )
    api.get.mockResolvedValue({
      data: {
        totalPages: 1,
        content: [
          ticket({ status: 'OPEN', assignedAgent: null }),
          ticket({ id: 8, ticketNumber: 'SD-8', employee: { id: 1, fullName: 'Someone' } }),
        ],
      },
    })
    mount(
      <MemoryRouter initialEntries={['/tickets']}>
        <App />
      </MemoryRouter>,
    )
    expect(await screen.findAllByText('Created by you')).toHaveLength(1)
  })

  it('calls the agent dashboard card "Assigned"', async () => {
    sessionStorage.setItem(
      'user',
      JSON.stringify({ id: 5, role: 'SUPPORT_AGENT', fullName: 'Promoted Agent' }),
    )
    api.get.mockImplementation((path) =>
      Promise.resolve({ data: path === '/tickets/stats' ? {} : { content: [] } }),
    )
    mount(
      <MemoryRouter initialEntries={['/agent/dashboard']}>
        <App />
      </MemoryRouter>,
    )
    expect(await screen.findByText('Assigned')).toBeInTheDocument()
    expect(screen.queryByText('Assigned to me')).not.toBeInTheDocument()
  })
})

// ---- Bug 10: one request per click ----
const deferred = () => {
  let resolve
  let reject
  const promise = new Promise((a, b) => {
    resolve = a
    reject = b
  })
  return { promise, resolve, reject }
}

// Two clicks inside one act(): React cannot re-render in between, so only a synchronous guard can stop the second one.
const fastDoubleClick = async (button) => {
  act(() => {
    button.click()
    button.click()
  })
  // React Query starts the request a moment later, so wait before counting.
  await act(async () => {
    await new Promise((resolve) => setTimeout(resolve, 30))
  })
}

describe('ticket page buttons send one request', () => {
  const creator = { id: 5, fullName: 'Creator' }
  const agentUser = { id: 6, fullName: 'Other Agent' }
  const ticket = (over = {}) => ({
    id: 7,
    ticketNumber: 'SD-7',
    title: 'Printer',
    description: 'Offline',
    priority: 'MEDIUM',
    status: 'OPEN',
    category: 'IT',
    employee: creator,
    assignedAgent: null,
    resolution: null,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    comments: [],
    attachments: [],
    history: [],
    ...over,
  })

  const open = (user, t) => {
    sessionStorage.setItem('user', JSON.stringify(user))
    api.get.mockImplementation((path) =>
      Promise.resolve({ data: path === '/users/agents' ? [agentUser] : t }),
    )
    mount(
      <MemoryRouter initialEntries={['/tickets/7']}>
        <App />
      </MemoryRouter>,
    )
  }

  const employee = { id: 5, role: 'EMPLOYEE', fullName: 'Creator' }

  it('sends a comment once when Send is double-clicked quickly', async () => {
    open(employee, ticket())
    const d = deferred()
    api.post.mockReturnValue(d.promise)
    fireEvent.change(await screen.findByLabelText('Add a comment'), {
      target: { value: 'Any update?' },
    })
    await fastDoubleClick(screen.getByRole('button', { name: 'Send' }))
    expect(api.post).toHaveBeenCalledTimes(1)
    await act(async () => {
      d.resolve({ data: ticket() })
    })
  })

  it('disables the buttons while a request runs, re-enables them after a failure and keeps the typed comment', async () => {
    open(employee, ticket())
    const d = deferred()
    api.post.mockReturnValueOnce(d.promise)
    const box = await screen.findByLabelText('Add a comment')
    fireEvent.change(box, { target: { value: 'Any update?' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeDisabled())
    expect(screen.getByText('Upload file').closest('label')).toHaveAttribute(
      'aria-disabled',
      'true',
    )
    await act(async () => {
      d.reject(new Error('boom'))
    })
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    expect(box).toHaveValue('Any update?')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeEnabled())
    api.post.mockResolvedValueOnce({ data: ticket() })
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    await waitFor(() => expect(api.post).toHaveBeenCalledTimes(2))
  })

  it('assigns once when Assign is double-clicked quickly', async () => {
    open({ id: 1, role: 'ADMIN', fullName: 'QA Admin' }, ticket())
    api.post.mockReturnValue(new Promise(() => {}))
    fireEvent.mouseDown(await screen.findByRole('combobox'))
    fireEvent.click(
      within(await screen.findByRole('listbox')).getByRole('option', { name: 'Other Agent' }),
    )
    await fastDoubleClick(screen.getByRole('button', { name: 'Assign' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })

  it('moves to the next status once when "Move to…" is double-clicked quickly', async () => {
    open(
      { id: 6, role: 'SUPPORT_AGENT', fullName: 'Other Agent' },
      ticket({ status: 'ASSIGNED', assignedAgent: agentUser }),
    )
    api.post.mockReturnValue(new Promise(() => {}))
    await fastDoubleClick(await screen.findByRole('button', { name: 'Move to IN PROGRESS' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })

  it('resolves once when "Resolve ticket" is double-clicked quickly', async () => {
    open(
      { id: 6, role: 'SUPPORT_AGENT', fullName: 'Other Agent' },
      ticket({ status: 'IN_PROGRESS', assignedAgent: agentUser }),
    )
    api.post.mockReturnValue(new Promise(() => {}))
    fireEvent.change(await screen.findByLabelText('Final resolution'), {
      target: { value: 'Fixed' },
    })
    await fastDoubleClick(screen.getByRole('button', { name: 'Resolve ticket' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })

  it.each(['Close ticket', 'Reopen'])(
    'sends once when "%s" is double-clicked quickly',
    async (name) => {
      open(employee, ticket({ status: 'RESOLVED', assignedAgent: agentUser }))
      api.post.mockReturnValue(new Promise(() => {}))
      await fastDoubleClick(await screen.findByRole('button', { name }))
      expect(api.post).toHaveBeenCalledTimes(1)
    },
  )

  describe('upload', () => {
    const pick = (input) => {
      const setter = vi.fn()
      Object.defineProperty(input, 'value', {
        configurable: true,
        get: () => 'C:\\fakepath\\a.txt',
        set: setter,
      })
      fireEvent.change(input, {
        target: { files: [new File(['x'], 'a.txt', { type: 'text/plain' })] },
      })
      return setter
    }

    it('uploads once even if the change event fires twice quickly', async () => {
      open(employee, ticket())
      api.post.mockReturnValue(new Promise(() => {}))
      const input = (await screen.findByText('Upload file')).closest('label').querySelector('input')
      act(() => {
        pick(input)
        pick(input)
      })
      await act(async () => {
        await new Promise((resolve) => setTimeout(resolve, 30))
      })
      expect(api.post).toHaveBeenCalledTimes(1)
    })
    it('resets the file input after an upload so the same file can be chosen again', async () => {
      open(employee, ticket())
      api.post.mockResolvedValue({ data: {} })
      const input = (await screen.findByText('Upload file')).closest('label').querySelector('input')
      const setter = pick(input)
      await waitFor(() => expect(setter).toHaveBeenCalledWith(''))
    })
    it('also resets the file input when the upload fails', async () => {
      open(employee, ticket())
      api.post.mockRejectedValue(new Error('too big'))
      const input = (await screen.findByText('Upload file')).closest('label').querySelector('input')
      const setter = pick(input)
      await waitFor(() => expect(setter).toHaveBeenCalledWith(''))
      expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    })
  })
})

describe('Users page buttons send one request', () => {
  const people = [
    {
      id: 2,
      fullName: 'Active Employee',
      role: 'EMPLOYEE',
      accountState: 'ACTIVE',
      active: true,
      email: 'a@example.com',
      employeeId: 'E-2',
      department: 'IT',
    },
    {
      id: 3,
      fullName: 'Pending Person',
      role: 'EMPLOYEE',
      accountState: 'PENDING_ACTIVATION',
      active: false,
      email: 'p@example.com',
      employeeId: 'E-3',
      department: 'IT',
    },
  ]
  beforeEach(() => {
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    api.get.mockImplementation((path) =>
      Promise.resolve({
        data: path === '/admin-transfers' ? [] : { totalPages: 1, content: people },
      }),
    )
    mount(
      <MemoryRouter initialEntries={['/admin/users']}>
        <App />
      </MemoryRouter>,
    )
  })

  it('disables Disable once, sends one request, and enables it again after a failure', async () => {
    const d = deferred()
    api.patch.mockReturnValueOnce(d.promise)
    const button = await screen.findByRole('button', { name: 'Disable' })
    await fastDoubleClick(button)
    expect(api.patch).toHaveBeenCalledTimes(1)
    await waitFor(() => expect(screen.getByRole('button', { name: 'Disable' })).toBeDisabled())
    expect(screen.getByRole('button', { name: 'Promote' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'New code' })).toBeDisabled()
    await act(async () => {
      d.reject(new Error('boom'))
    })
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Disable' })).toBeEnabled())
  })

  it('promotes once when Promote is double-clicked quickly', async () => {
    api.patch.mockReturnValue(new Promise(() => {}))
    await fastDoubleClick(await screen.findByRole('button', { name: 'Promote' }))
    expect(api.patch).toHaveBeenCalledTimes(1)
  })

  it('requests a new code once when New code is double-clicked quickly', async () => {
    api.post.mockReturnValue(new Promise(() => {}))
    await fastDoubleClick(await screen.findByRole('button', { name: 'New code' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })

  it('creates once when Create is double-clicked quickly', async () => {
    api.post.mockReturnValue(new Promise(() => {}))
    fireEvent.click(await screen.findByRole('button', { name: 'Create employee' }))
    await fastDoubleClick(await screen.findByRole('button', { name: 'Create' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })
})

// ---- Follow-up fixes after bug 10 ----
describe('new ticket page', () => {
  it('creates only one ticket when the form is submitted twice instantly', async () => {
    sessionStorage.setItem('user', JSON.stringify({ id: 5, role: 'EMPLOYEE', fullName: 'Creator' }))
    api.get.mockResolvedValue({ data: [] })
    api.post.mockReturnValue(new Promise(() => {}))
    mount(
      <MemoryRouter initialEntries={['/tickets/new']}>
        <App />
      </MemoryRouter>,
    )
    const form = (await screen.findByRole('button', { name: 'Create ticket' })).closest('form')
    act(() => {
      fireEvent.submit(form)
      fireEvent.submit(form)
    })
    await act(async () => {
      await new Promise((resolve) => setTimeout(resolve, 30))
    })
    expect(api.post).toHaveBeenCalledTimes(1)
    expect(screen.getByRole('button', { name: 'Create ticket' })).toBeDisabled()
  })
})

describe('ticket page text boxes and messages', () => {
  const creator = { id: 5, fullName: 'Creator' }
  const agentUser = { id: 6, fullName: 'Other Agent' }
  const ticket = (over = {}) => ({
    id: 7,
    ticketNumber: 'SD-7',
    title: 'Printer',
    description: 'Offline',
    priority: 'MEDIUM',
    status: 'OPEN',
    category: 'IT',
    employee: creator,
    assignedAgent: null,
    resolution: null,
    createdAt: '2026-01-01T00:00:00Z',
    updatedAt: '2026-01-01T00:00:00Z',
    comments: [],
    attachments: [],
    history: [],
    ...over,
  })

  const open = (user, t) => {
    sessionStorage.setItem('user', JSON.stringify(user))
    api.get.mockImplementation((path) =>
      Promise.resolve({ data: path === '/users/agents' ? [agentUser] : t }),
    )
    mount(
      <MemoryRouter initialEntries={['/tickets/7']}>
        <App />
      </MemoryRouter>,
    )
  }

  const agent = { id: 6, role: 'SUPPORT_AGENT', fullName: 'Other Agent' }

  it('keeps the comment text after Reopen and clears it only after Send', async () => {
    open(
      { id: 5, role: 'EMPLOYEE', fullName: 'Creator' },
      ticket({ status: 'RESOLVED', assignedAgent: agentUser }),
    )
    api.post.mockResolvedValue({ data: ticket() })
    const box = await screen.findByLabelText('Add a comment')
    fireEvent.change(box, { target: { value: 'Thanks' } })
    fireEvent.click(screen.getByRole('button', { name: 'Reopen' }))
    await waitFor(() => expect(api.post).toHaveBeenCalledTimes(1))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeEnabled())
    expect(box).toHaveValue('Thanks')
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    await waitFor(() => expect(box).toHaveValue(''))
  })

  it('keeps the comment after Assign', async () => {
    open({ id: 1, role: 'ADMIN', fullName: 'QA Admin' }, ticket())
    api.post.mockResolvedValue({ data: ticket() })
    const box = await screen.findByLabelText('Add a comment')
    fireEvent.change(box, { target: { value: 'Please look' } })
    fireEvent.mouseDown(screen.getByRole('combobox'))
    fireEvent.click(
      within(await screen.findByRole('listbox')).getByRole('option', { name: 'Other Agent' }),
    )
    fireEvent.click(screen.getByRole('button', { name: 'Assign' }))
    await waitFor(() => expect(api.post).toHaveBeenCalledTimes(1))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeEnabled())
    expect(box).toHaveValue('Please look')
  })

  it('keeps both texts after Move to, clears the resolution only after Resolve, and the comment only after Send', async () => {
    open(agent, ticket({ status: 'IN_PROGRESS', assignedAgent: agentUser }))
    api.post.mockResolvedValue({ data: ticket() })
    const box = await screen.findByLabelText('Add a comment')
    const res = screen.getByLabelText('Final resolution')
    fireEvent.change(box, { target: { value: 'Working on it' } })
    fireEvent.change(res, { target: { value: 'Replaced toner' } })
    fireEvent.click(screen.getByRole('button', { name: 'Move to WAITING FOR EMPLOYEE' }))
    await waitFor(() => expect(api.post).toHaveBeenCalledTimes(1))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeEnabled())
    expect(box).toHaveValue('Working on it')
    expect(res).toHaveValue('Replaced toner')
    fireEvent.click(screen.getByRole('button', { name: 'Resolve ticket' }))
    await waitFor(() => expect(res).toHaveValue(''))
    expect(box).toHaveValue('Working on it')
  })

  it('does not clear the resolution when a comment is sent', async () => {
    open(agent, ticket({ status: 'IN_PROGRESS', assignedAgent: agentUser }))
    api.post.mockResolvedValue({ data: ticket() })
    const box = await screen.findByLabelText('Add a comment')
    const res = screen.getByLabelText('Final resolution')
    fireEvent.change(box, { target: { value: 'Hi' } })
    fireEvent.change(res, { target: { value: 'Draft answer' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    await waitFor(() => expect(box).toHaveValue(''))
    expect(res).toHaveValue('Draft answer')
  })

  it('clears an old error message after a successful upload', async () => {
    open({ id: 5, role: 'EMPLOYEE', fullName: 'Creator' }, ticket())
    const input = (await screen.findByText('Upload file')).closest('label').querySelector('input')
    const pick = () =>
      fireEvent.change(input, {
        target: { files: [new File(['x'], 'a.txt', { type: 'text/plain' })] },
      })
    api.post.mockRejectedValueOnce(new Error('too big'))
    pick()
    expect(await screen.findByRole('alert')).toHaveTextContent('Request failed')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Send' })).toBeDisabled()) // no text typed, so still disabled
    api.post.mockResolvedValueOnce({ data: {} })
    pick()
    await waitFor(() => expect(screen.queryByRole('alert')).not.toBeInTheDocument())
  })
})

describe('administrator handover button', () => {
  it('sends one transfer request when Confirm transfer is double-clicked quickly', async () => {
    const people = [
      {
        id: 1,
        fullName: 'QA Admin',
        role: 'ADMIN',
        administratorState: 'ACTIVE',
        active: true,
        email: 'a@x.com',
        employeeId: 'A-1',
      },
      {
        id: 9,
        fullName: 'New Admin',
        role: 'ADMIN',
        administratorState: 'PENDING',
        active: true,
        email: 'n@x.com',
        employeeId: 'A-9',
      },
    ]
    api.get.mockImplementation((path) =>
      Promise.resolve({
        data: path === '/admin-transfers' ? [] : { totalPages: 1, content: people },
      }),
    )
    api.post.mockReturnValue(new Promise(() => {}))
    mount(
      <MemoryRouter initialEntries={['/admin/users']}>
        <App />
      </MemoryRouter>,
    )
    fireEvent.click(await screen.findByRole('button', { name: 'Transfer control' }))
    await fastDoubleClick(await screen.findByRole('button', { name: 'Confirm transfer' }))
    expect(api.post).toHaveBeenCalledTimes(1)
  })
})

describe('server starting message on the login page', () => {
  const message = /The server is starting/
  const wait = (ms) => act(() => vi.advanceTimersByTimeAsync(ms))
  const openLogin = () =>
    mount(
      <MemoryRouter initialEntries={['/login']}>
        <App />
      </MemoryRouter>,
    )
  beforeEach(() => {
    sessionStorage.clear()
    vi.useFakeTimers()
  })
  afterEach(() => vi.useRealTimers())

  it('stays hidden when the server answers quickly', async () => {
    api.get.mockResolvedValue({ data: { status: 'ok' } })
    openLogin()
    await wait(20000)
    expect(api.get).toHaveBeenCalledTimes(1)
    expect(api.get).toHaveBeenCalledWith('/health')
    expect(screen.queryByText(message)).not.toBeInTheDocument()
  })

  it('appears after 5 seconds, keeps asking, and disappears when the server is ready', async () => {
    api.get
      .mockRejectedValueOnce(new Error('Network Error'))
      .mockRejectedValueOnce({ response: { status: 502 } })
      .mockResolvedValue({ data: { status: 'ok' } })
    openLogin()
    await wait(4000)
    expect(screen.queryByText(message)).not.toBeInTheDocument()
    await wait(2000)
    expect(screen.getByText(message)).toBeInTheDocument()
    await wait(5000)
    expect(api.get).toHaveBeenCalledTimes(3)
    expect(screen.queryByText(message)).not.toBeInTheDocument()
  })

  it('stops asking after leaving the page', async () => {
    api.get.mockRejectedValue(new Error('Network Error'))
    const page = openLogin()
    await wait(1000)
    page.unmount()
    await wait(30000)
    expect(api.get).toHaveBeenCalledTimes(1)
  })
})

describe('demo login buttons', () => {
  const open = (path) =>
    mount(
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>,
    )
  const demoButtons = () =>
    screen.queryAllByRole('button', { name: /^Try as/ }).map((b) => b.textContent)

  const setDemo = () => {
    vi.stubEnv('VITE_DEMO_EMPLOYEE_EMAIL', 'demo.employee@example.com')
    vi.stubEnv('VITE_DEMO_AGENT_EMAIL', 'demo.agent@example.com')
    vi.stubEnv('VITE_DEMO_PASSWORD', 'Demo@12345')
  }

  beforeEach(() => {
    sessionStorage.clear()
    api.get.mockResolvedValue({ data: { status: 'ok' } })
  })
  afterEach(() => vi.unstubAllEnvs())

  it('stay hidden without the demo settings', () => {
    vi.stubEnv('VITE_DEMO_EMPLOYEE_EMAIL', 'demo.employee@example.com')
    vi.stubEnv('VITE_DEMO_AGENT_EMAIL', '')
    vi.stubEnv('VITE_DEMO_PASSWORD', '')
    open('/login')
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeInTheDocument()
    expect(demoButtons()).toEqual([])
  })

  it('appear on the login page only, with no administrator button', () => {
    setDemo()
    open('/login')
    expect(demoButtons()).toEqual(['Try as Employee', 'Try as Agent'])
    cleanup()
    open('/activate')
    expect(demoButtons()).toEqual([])
  })

  it.each([
    ['Try as Employee', 'demo.employee@example.com'],
    ['Try as Agent', 'demo.agent@example.com'],
  ])('%s signs in with its own account', async (label, email) => {
    setDemo()
    api.post.mockRejectedValue(new Error('refused'))
    open('/login')
    fireEvent.click(screen.getByRole('button', { name: label }))
    expect(await screen.findByText('Request failed')).toBeInTheDocument()
    expect(api.post).toHaveBeenCalledTimes(1)
    expect(api.post).toHaveBeenCalledWith('/auth/login', { email, password: 'Demo@12345' })
  })
})
