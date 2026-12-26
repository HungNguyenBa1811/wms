import type { ComponentProps } from 'react'
import { Input } from '~/shared/ui'
import { FieldFrame } from './FieldFrame'

type FieldProps = Omit<ComponentProps<'input'>, 'id'> & { name: string; label: string; hint?: string; error?: string }

export function Field({ name, label, hint, error, ...props }: FieldProps) {
  return (
    <FieldFrame name={name} label={label} hint={hint} error={error}>
      {(input) => <Input className="h-11" name={name} {...input} {...props} />}
    </FieldFrame>
  )
}
