import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router'
import { Button } from '~/shared/ui'
import { CatalogInput } from './CatalogInput'
import { checkField } from './resources'
import type { CatalogField, Names, Resource } from './types'

interface RecordFiltersProps {
  filters: CatalogField[]
  check?: Resource['checkFilters']
  names: Names
  /** Shown for a filter that the URL does not set */
  defaults?: Record<string, string>
}

export function RecordFilters({ filters, check, names, defaults = {} }: RecordFiltersProps) {
  const [params, setParams] = useSearchParams()
  const [errors, setErrors] = useState<Record<string, string | undefined>>({})
  const [wide] = useState(() => matchMedia('(min-width: 48rem)').matches)
  const [clears, setClears] = useState(0)
  const form = useRef<HTMLFormElement>(null)
  const applied = useRef(params)
  const active = filters.filter((field) => params.get(field.name)).length

  // Browser history changes the filters without remounting the inputs. Text not applied yet is kept.
  useEffect(() => {
    for (const { name, reference } of filters) {
      const input = form.current?.elements.namedItem(name)
      const changed = params.get(name) !== applied.current.get(name)
      if (changed && !reference && input instanceof HTMLInputElement) input.value = params.get(name) ?? defaults[name] ?? ''
    }
    applied.current = params
  }, [params, filters, defaults])

  function apply(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    const values = Object.fromEntries(filters.map(({ name }) => [name, String(data.get(name) ?? '').trim()]))
    const found = Object.fromEntries(filters.map((field) => [field.name, checkField(field, values[field.name])]))
    const problems = Object.values(found).some(Boolean) ? found : (check?.(values) ?? {})
    setErrors(problems)
    if (!Object.values(problems).some(Boolean)) update(values)
  }

  function update(values: Record<string, string>) {
    const next = new URLSearchParams(params)
    next.delete('page')
    for (const { name } of filters) {
      if (values[name]) next.set(name, values[name])
      else next.delete(name)
    }
    if (next.toString() !== params.toString()) setParams(next)
  }

  function clear() {
    setErrors({})
    setClears(clears + 1)
    update({})
  }

  return (
    <details className="mb-6" open={wide || active > 0}>
      <summary className="mb-3 w-fit cursor-pointer rounded-sm text-sm font-medium focus-visible:outline-2 focus-visible:outline-ring">
        Filters{active > 0 && ` (${active} active)`}
      </summary>
      <form ref={form} noValidate role="search" onSubmit={apply}>
        <div key={clears} className="grid grid-cols-[repeat(auto-fill,minmax(11rem,1fr))] gap-4">
          {filters.map((field) => (
            <CatalogInput
              key={field.name}
              field={field}
              value={params.get(field.name) ?? defaults[field.name] ?? ''}
              names={names}
              error={errors[field.name]}
            />
          ))}
        </div>
        <div className="mt-4 flex gap-3">
          <Button type="submit" variant="outline" className="h-10 px-4">
            <i className="fas fa-search" aria-hidden />
            Apply filters
          </Button>
          <Button type="button" variant="ghost" className="h-10 px-4" onClick={clear}>
            Clear
          </Button>
        </div>
      </form>
    </details>
  )
}
