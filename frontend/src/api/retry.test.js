// @vitest-environment jsdom
import { describe, expect, it } from 'vitest'
import { QueryClient } from '@tanstack/react-query'
import { shouldRetry } from './retry'

const httpError = (status) => ({ response: { status } })

describe('shouldRetry', () => {
  it('does not retry when the server answers with a 4xx error', () => {
    for (const status of [400, 401, 403, 404, 409, 422, 429]) {
      expect(shouldRetry(0, httpError(status))).toBe(false)
    }
  })
  it('retries network errors and 5xx errors up to 3 times', () => {
    for (const error of [
      new Error('Network Error'),
      httpError(500),
      httpError(502),
      httpError(503),
    ]) {
      expect(shouldRetry(0, error)).toBe(true)
      expect(shouldRetry(2, error)).toBe(true)
      expect(shouldRetry(3, error)).toBe(false)
    }
  })
  it('works inside React Query: a 404 is requested once, a 500 is retried', async () => {
    const run = async (status) => {
      let calls = 0
      const client = new QueryClient({
        defaultOptions: { queries: { retry: shouldRetry, retryDelay: 0 } },
      })
      await client
        .fetchQuery({
          queryKey: ['t', status],
          queryFn: () => {
            calls++
            return Promise.reject(httpError(status))
          },
        })
        .catch(() => {})
      return calls
    }

    expect(await run(404)).toBe(1)
    expect(await run(500)).toBe(4)
  })
})
