import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '~/shared/ui'

export interface Choice {
  value: string
  label: string
}

interface ChoiceFilterProps {
  label: string
  /** Shown when nothing is chosen */
  empty: string
  choices: Choice[]
  value: string
  onChange: (value: string) => void
}

export function ChoiceFilter({ label, empty, choices, value, onChange }: ChoiceFilterProps) {
  const items = [{ value: '', label: empty }, ...choices]
  return (
    <Select items={items} value={value} onValueChange={(next) => onChange(next ?? '')}>
      <SelectTrigger aria-label={label} className="h-10">
        <SelectValue className={value ? undefined : 'text-muted-foreground'} />
      </SelectTrigger>
      <SelectContent>
        {items.map((item) => (
          <SelectItem key={item.value} value={item.value}>{item.label}</SelectItem>
        ))}
      </SelectContent>
    </Select>
  )
}
