import { useEffect, useRef } from 'react'
import { Input } from '~/shared/ui'

interface SearchFilterProps {
  label: string
  value: string
  onChange: (value: string) => void
}

const TYPING_DELAY = 300

export function SearchFilter({ label, value, onChange }: SearchFilterProps) {
  const input = useRef<HTMLInputElement>(null)
  const sent = useRef(value)
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined)

  useEffect(() => () => clearTimeout(timer.current), [])

  // Only a change from elsewhere, such as Back or Clear, may replace what is being typed
  useEffect(() => {
    if (value === sent.current) return
    sent.current = value
    input.current!.value = value
  }, [value])

  function send() {
    clearTimeout(timer.current)
    const text = input.current!.value.trim()
    if (text === sent.current) return
    sent.current = text
    onChange(text)
  }

  return (
    <div className="relative">
      <i className="fas fa-search pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-sm text-muted-foreground" aria-hidden />
      <Input
        ref={input}
        type="search"
        aria-label={`Search by ${label}`}
        placeholder={`Search by ${label}`}
        autoComplete="off"
        defaultValue={value}
        className="h-10 pl-9"
        onChange={() => {
          clearTimeout(timer.current)
          timer.current = setTimeout(send, TYPING_DELAY)
        }}
        onKeyDown={(event) => {
          if (event.key === 'Enter') send()
        }}
      />
    </div>
  )
}
