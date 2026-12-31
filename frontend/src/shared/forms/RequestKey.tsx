import { useState } from 'react'
import { newRequestKey } from './idempotency'

/** Keeps one key for as long as the form is open, so saving again cannot create a second record */
export function RequestKey() {
  const [key] = useState(newRequestKey)
  return <input type="hidden" name="requestKey" value={key} />
}
