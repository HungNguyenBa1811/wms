import { useLocation, useNavigation, useSearchParams } from 'react-router'
import { ChoiceFilter, PeriodFilter, SearchFilter, type Period } from '~/shared/filters'
import { RecordSelect } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import { catalogPath } from './resources'
import type { Filter, Names } from './types'

interface RecordFiltersProps {
  filters: Filter[]
  names: Names
  /** Shown while the URL sets no period */
  defaultPeriod?: Period
}

const paramsOf = (filter: Filter) => (filter.type === 'period' ? ['from', 'to'] : [filter.name])

export function RecordFilters({ filters, names, defaultPeriod }: RecordFiltersProps) {
  const { t } = useTranslation()
  const [params, setParams] = useSearchParams()
  const { pathname } = useLocation()
  const pending = useNavigation().location
  const active = filters.flatMap(paramsOf).filter((name) => params.get(name))
  const valueOf = (name: string) => params.get(name) ?? ''

  function update(values: Record<string, string>, replace = false) {
    // A second change can come before the first one has loaded
    const next = new URLSearchParams(pending?.pathname === pathname ? pending.search : params)
    next.delete('page')
    for (const [name, value] of Object.entries(values)) {
      if (value) next.set(name, value)
      else next.delete(name)
    }
    setParams(next, { replace })
  }

  function input(filter: Filter) {
    switch (filter.type) {
      case 'search':
        return (
          <SearchFilter
            label={t(filter.label)}
            value={valueOf(filter.name)}
            onChange={(value) => update({ [filter.name]: value }, true)}
          />
        )
      case 'record': {
        const id = valueOf(filter.name)
        return (
          <RecordSelect
            compact
            name={filter.name}
            label={t(`fields.${filter.name}`)}
            placeholder={t('filters.all', { records: t(`catalog.${filter.reference.kind}.many`) })}
            source={catalogPath(filter.reference, 'options')}
            initial={id ? { id, label: names[id] ?? id } : undefined}
            onSelect={(option) => update({ [filter.name]: option?.id ?? '' })}
          />
        )
      }
      case 'choice':
        return (
          <ChoiceFilter
            label={t(filter.label)}
            empty={t(filter.empty)}
            choices={filter.choices}
            value={valueOf(filter.name)}
            onChange={(value) => update({ [filter.name]: value })}
          />
        )
      case 'period': {
        const chosen = { from: valueOf('from'), to: valueOf('to') }
        return (
          <PeriodFilter
            label={t(filter.label)}
            empty={filter.empty && t(filter.empty)}
            value={{ from: chosen.from || (defaultPeriod?.from ?? ''), to: chosen.to || (defaultPeriod?.to ?? '') }}
            onChange={update}
          />
        )
      }
    }
  }

  return (
    <div role="search" className="mb-6 flex flex-wrap items-center gap-3">
      {filters.map((filter) => (
        <div key={filter.name} className={filter.type === 'search' ? 'w-full sm:w-80' : 'w-full sm:w-60'}>
          {input(filter)}
        </div>
      ))}
      {active.length > 0 && (
        <Button
          type="button"
          variant="ghost"
          className="h-10 px-4"
          onClick={() => update(Object.fromEntries(active.map((name) => [name, ''])))}
        >
          {t('filters.clear')}
        </Button>
      )}
    </div>
  )
}
