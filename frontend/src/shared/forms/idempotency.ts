// crypto.randomUUID only exists on HTTPS and localhost
export function newRequestKey() {
  const hex = Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('')
  return hex.replace(/^(.{8})(.{4})(.{4})(.{4})(.{12})$/, '$1-$2-$3-$4-$5')
}

export function requestKeyHeader(form: FormData): Record<string, string> {
  const key = form.get('requestKey')
  return key ? { 'Idempotency-Key': String(key) } : {}
}
