import { useState } from 'react'
import type { DateRange } from 'react-day-picker'
import { dayOf, localDay } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { Button, Calendar, Popover, PopoverContent, PopoverTrigger } from '~/shared/ui'
import { MAX_DAYS, periodLabel, presets, type Period } from './period'

interface PeriodFilterProps {
  label: string
  /** Shown when no period is chosen. Without it a period is required. */
  empty?: string
  value: Period
  onChange: (value: Period) => void
}

const YEARS_BACK = 10

const dateOf = (day: string) => new Date(`${day}T00:00`)

export function PeriodFilter({ label, empty, value, onChange }: PeriodFilterProps) {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  // Set after the first click on the calendar, until the second one completes the range
  const [start, setStart] = useState<Date>()
  const today = dateOf(localDay())
  const chosen = value.from || value.to
  const text = chosen ? periodLabel(value) : empty
  const options = [...(empty ? [{ label: empty, from: '', to: '' }] : []), ...presets()]
  const range: DateRange | undefined = chosen
    ? { from: dateOf(value.from || value.to), to: dateOf(value.to || value.from) }
    : undefined

  function apply({ from, to }: Period) {
    setOpen(false)
    onChange({ from, to })
  }

  return (
    <Popover
      open={open}
      onOpenChange={(next) => {
        setOpen(next)
        setStart(undefined)
      }}
    >
      <PopoverTrigger
        render={<Button variant="outline" />}
        aria-label={`${label}: ${text}`}
        className="h-10 w-full justify-start gap-2.5 border-input bg-transparent px-3 text-base font-normal md:text-sm"
      >
        <i className="far fa-calendar-alt text-muted-foreground" aria-hidden />
        <span className={chosen ? 'truncate' : 'truncate text-muted-foreground'}>{text}</span>
      </PopoverTrigger>
      <PopoverContent aria-label={label} className="flex flex-col gap-3 sm:flex-row">
        <div className="grid grid-cols-2 content-start gap-1 sm:w-36 sm:grid-cols-1 sm:border-r sm:pr-3">
          {options.map((option) => (
            <Button
              key={option.label}
              variant="ghost"
              aria-pressed={option.label === text}
              className="h-9 justify-start px-3 font-normal aria-pressed:bg-muted aria-pressed:font-medium"
              onClick={() => apply(option)}
            >
              {option.label}
            </Button>
          ))}
        </div>
        <div>
          <Calendar
            mode="range"
            resetOnSelect
            required
            weekStartsOn={1}
            captionLayout="dropdown"
            startMonth={new Date(today.getFullYear() - YEARS_BACK, 0)}
            endMonth={today}
            disabled={{ after: today }}
            defaultMonth={range?.to ?? today}
            max={empty ? undefined : MAX_DAYS - 1}
            selected={start ? { from: start } : range}
            onSelect={({ from, to }) => {
              if (start && from && to) apply({ from: dayOf(from), to: dayOf(to) })
              else setStart(from)
            }}
          />
          <p className="mt-2 mb-0 px-1 text-xs text-muted-foreground">
            {start
              ? t('filters.chooseLastDay')
              : empty
                ? t('filters.chooseDays')
                : t('filters.chooseDaysUpTo', { max: MAX_DAYS })}
          </p>
        </div>
      </PopoverContent>
    </Popover>
  )
}
