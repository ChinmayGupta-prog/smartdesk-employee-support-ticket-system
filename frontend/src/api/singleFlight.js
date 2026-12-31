import { useCallback, useRef, useState } from 'react'

// Lets only one request run at a time.
// The ref changes immediately, so a second click in the same instant is ignored before React has re-rendered.
// The state is what makes buttons look disabled. Both are released when the task ends, even if it fails.
export function useSingleFlight() {
  const running = useRef(false)
  const [busy, setBusy] = useState(false)
  const run = useCallback(async (task) => {
    if (running.current) {
      return
    }

    running.current = true
    setBusy(true)

    try {
      return await task()
    } finally {
      running.current = false
      setBusy(false)
    }
  }, [])
  return { busy, run }
}
