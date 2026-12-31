import { useEffect } from 'react'
import { useRevalidator } from 'react-router'
import { ApiError } from '~/shared/api'
import { getOrder } from './requests'
import type { PurchaseOrder } from './types'

// Inventory usually answers within a second, or not until someone has fixed it
const FAST_CHECKS = 15
const FAST = 1_000
const SLOW = 10_000

/** Reloads the page once Inventory has answered */
export function useReceiptUpdates(order: PurchaseOrder) {
  const { revalidate } = useRevalidator()

  useEffect(() => {
    if (order.status !== 'RECEIVING') return
    const controller = new AbortController()
    let checks = 0
    let timer = setTimeout(check, FAST)

    async function check() {
      try {
        if (document.hidden) return
        const latest = await getOrder(order.id, { signal: controller.signal, returnTo: location.href })
        if (JSON.stringify(latest) !== JSON.stringify(order)) revalidate()
      } catch (error) {
        // A service that is down should not replace the page, but an expired session has to
        if (!controller.signal.aborted && !(error instanceof ApiError)) revalidate()
      } finally {
        if (!controller.signal.aborted) timer = setTimeout(check, ++checks < FAST_CHECKS ? FAST : SLOW)
      }
    }

    return () => {
      clearTimeout(timer)
      controller.abort()
    }
  }, [order, revalidate])
}
