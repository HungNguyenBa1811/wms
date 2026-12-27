import { useEffect, useRef, useState, type UIEvent } from 'react'
import { useFetcher } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { Combobox, ComboboxContent, ComboboxInput, ComboboxItem, ComboboxList, ComboboxStatus } from '~/shared/ui'
import { FieldFrame } from './FieldFrame'

export interface Option {
  id: string
  label: string
}

export interface OptionPage {
  options: Option[]
  page: number
  hasMore: boolean
  error?: string
}

interface RecordSelectProps {
  name: string
  label: string
  /** Route whose loader answers ?search=&page= with an OptionPage */
  source: string
  initial?: Option
  placeholder?: string
  /** For a filter bar: a lower input, with the label left to screen readers */
  compact?: boolean
  onSelect?: (option: Option | null) => void
  hint?: string
  error?: string
}

const SEARCH_DELAY = 250

export function RecordSelect({
  name,
  label,
  source,
  initial,
  placeholder,
  compact,
  onSelect,
  hint,
  error,
}: RecordSelectProps) {
  const { t } = useTranslation()
  const fetcher = useFetcher<OptionPage>()
  const [selected, setSelected] = useState<Option | null>(initial ?? null)
  const [given, setGiven] = useState(initial)
  const [options, setOptions] = useState<Option[]>([])
  const search = useRef('')
  const timer = useRef<ReturnType<typeof setTimeout>>(undefined)
  const result = fetcher.data
  const [merged, setMerged] = useState<OptionPage>()
  const loading = fetcher.state !== 'idle'

  useEffect(() => () => clearTimeout(timer.current), [])

  // Each response replaces the previous one, so later pages are added to the list here
  if (result && result !== merged) {
    setMerged(result)
    if (!result.error) setOptions(result.page === 0 ? result.options : appendNew(options, result.options))
  }

  if (initial?.id !== given?.id) {
    setGiven(initial)
    setSelected(initial ?? null)
  }

  function load(page: number) {
    clearTimeout(timer.current)
    fetcher.load(`${source}?${new URLSearchParams({ search: search.current, page: String(page) })}`)
  }

  function loadMore({ currentTarget: list }: UIEvent<HTMLElement>) {
    const nearEnd = list.scrollHeight - list.scrollTop - list.clientHeight < 80
    if (nearEnd && !loading && result?.hasMore) load(result.page + 1)
  }

  function status() {
    if (loading || !result) return t('common.loading')
    return result.error ?? (options.length === 0 ? t('common.noMatches') : null)
  }

  return (
    <FieldFrame name={name} label={label} hideLabel={compact} hint={hint} error={error}>
      {(input) => (
        <>
          <input type="hidden" name={name} value={selected?.id ?? ''} />
          <Combobox
            items={options}
            filter={null}
            value={selected}
            itemToStringLabel={(option: Option) => option.label}
            isItemEqualToValue={(option: Option, value: Option) => option.id === value.id}
            onValueChange={(option) => {
              setSelected(option)
              onSelect?.(option)
            }}
            onOpenChange={(open) => {
              if (!open) return
              search.current = ''
              load(0)
            }}
            onInputValueChange={(value, { reason }) => {
              if (reason !== 'input-change') return
              search.current = value
              clearTimeout(timer.current)
              timer.current = setTimeout(() => load(0), SEARCH_DELAY)
            }}
          >
            <ComboboxInput className={compact ? 'h-10' : 'h-11'} placeholder={placeholder ?? t('common.search')} {...input} />
            <ComboboxContent aria-busy={loading || undefined}>
              <ComboboxList onScroll={loadMore}>
                {(option: Option) => (
                  <ComboboxItem key={option.id} value={option}>
                    {option.label}
                  </ComboboxItem>
                )}
              </ComboboxList>
              <ComboboxStatus>{status()}</ComboboxStatus>
            </ComboboxContent>
          </Combobox>
        </>
      )}
    </FieldFrame>
  )
}

function appendNew(current: Option[], next: Option[]) {
  const known = new Set(current.map((option) => option.id))
  return [...current, ...next.filter((option) => !known.has(option.id))]
}
