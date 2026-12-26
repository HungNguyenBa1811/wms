import type { ComponentProps } from 'react'
import { Input, Label } from '~/shared/ui'

type FieldProps = Omit<ComponentProps<'input'>, 'id'> & { name: string; label: string; hint?: string; error?: string }

export function Field({ name, label, hint, error, ...props }: FieldProps) {
  const note = error ?? hint
  const noteId = `${name}-note`

  return (
    <div className="grid gap-2">
      <Label htmlFor={name}>{label}</Label>
      <Input
        className="h-11"
        id={name}
        name={name}
        aria-invalid={error ? true : undefined}
        aria-describedby={note ? noteId : undefined}
        {...props}
      />
      {note && (
        <p id={noteId} className={error ? 'text-sm text-destructive' : 'text-sm text-muted-foreground'}>
          {note}
        </p>
      )}
    </div>
  )
}
