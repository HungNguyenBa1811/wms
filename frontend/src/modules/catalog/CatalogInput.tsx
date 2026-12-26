import { Field, RecordSelect } from '~/shared/forms'
import { catalogPath } from './resources'
import type { CatalogField, Names } from './types'

interface CatalogInputProps {
  field: CatalogField
  value: string
  names: Names
  error?: string
}

export function CatalogInput({ field, value, names, error }: CatalogInputProps) {
  const { name, label, hint, reference } = field
  if (reference) {
    return (
      <RecordSelect
        key={value}
        name={name}
        label={label}
        source={catalogPath(reference, 'options')}
        initial={value ? { id: value, label: names[value] ?? value } : undefined}
        hint={hint}
        error={error}
      />
    )
  }
  return <Field name={name} label={label} hint={hint} error={error} defaultValue={value} autoComplete="off" {...field.input} />
}
