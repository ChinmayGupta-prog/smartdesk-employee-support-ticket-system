// React Query retry rule: a 4xx answer (403, 404, ...) will not change by asking again, so fail at once.
// Network errors and 5xx errors may be temporary, so keep React Query's usual 3 retries.
export const shouldRetry = (failureCount, error) => {
  const status = error?.response?.status

  if (status >= 400 && status < 500) {
    return false
  }

  return failureCount < 3
}
