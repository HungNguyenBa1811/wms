import { useEffect } from 'react'
import { useRevalidator } from 'react-router'
import { ApiError } from '~/shared/api'
import { getOrder } from './requests'
import type { PurchaseOrder } from './types'

const INTERVAL = 10_000

/** Reloads the page once an unconfirmed receipt has changed on the server */
export function useReceiptUpdates(order: PurchaseOrder) {
  const { revalidate } = useRevalidator()

  useEffect(() => {
    if (order.status !== 'RECEIVING') return
    const controller = new AbortController()
    const timer = setInterval(check, INTERVAL)

    async function check() {
      if (document.hidden) return
      try {
        const latest = await getOrder(order.id, { signal: controller.signal, returnTo: location.href })
        if (JSON.stringify(latest) !== JSON.stringify(order)) revalidate()
      } catch (error) {
        // A service that is down should not replace the page, but an expired session has to
        if (!controller.signal.aborted && !(error instanceof ApiError)) revalidate()
      }
    }

    return () => {
      clearInterval(timer)
      controller.abort()
    }
  }, [order, revalidate])
}
