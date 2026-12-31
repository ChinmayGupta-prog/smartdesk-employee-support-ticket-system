// @vitest-environment jsdom
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import axios, { AxiosError } from 'axios'
import api from './client'

// The page request always gets 401 (expired access token); each test decides what the refresh call answers.
const answer = (config, status) =>
  Promise.reject(
    new AxiosError(
      'failed',
      'ERR',
      config,
      null,
      status ? { status, data: {}, config } : undefined,
    ),
  )

beforeEach(() => {
  for (const key of ['accessToken', 'refreshToken', 'user']) {
    sessionStorage.setItem(key, 'x')
  }

  api.defaults.adapter = (config) => answer(config, 401)
})
afterEach(() => {
  vi.restoreAllMocks()
  sessionStorage.clear()
})

describe('expired access token', () => {
  it.each([
    ['is offline', undefined],
    ['is restarting', 502],
  ])('keeps the session when the server %s', async (_, status) => {
    vi.spyOn(axios, 'post').mockImplementation(() => answer({}, status))
    await expect(api.get('/tickets')).rejects.toBeTruthy()
    expect(sessionStorage.getItem('refreshToken')).toBe('x')
  })

  it('signs out when the server refuses the session', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => {}) // jsdom cannot really change page
    vi.spyOn(axios, 'post').mockImplementation(() => answer({}, 401))
    await expect(api.get('/tickets')).rejects.toBeTruthy()
    expect(sessionStorage.getItem('refreshToken')).toBeNull()
  })
})
