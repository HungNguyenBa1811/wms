import type { ReactNode } from 'react'
import { Label } from '~/shared/ui'

interface FieldFrameProps {
  name: string
  label: string
  hideLabel?: boolean
  hint?: string
  error?: string
  children: (input: { id: string; 'aria-invalid'?: true; 'aria-describedby'?: string }) => ReactNode
}

export function FieldFrame({ name, label, hideLabel, hint, error, children }: FieldFrameProps) {
  const note = error ?? hint
  const noteId = `${name}-note`

  return (
    <div className="grid content-start gap-2">
      <Label htmlFor={name} className={hideLabel ? 'sr-only' : undefined}>{label}</Label>
      {children({ id: name, 'aria-invalid': error ? true : undefined, 'aria-describedby': note ? noteId : undefined })}
      {note && (
        <p id={noteId} className={error ? 'text-sm text-destructive' : 'text-sm text-muted-foreground'}>
          {note}
        </p>
      )}
    </div>
  )
}
