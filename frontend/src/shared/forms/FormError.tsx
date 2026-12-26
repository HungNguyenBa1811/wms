import type { FormFailure } from './failure'

export function FormError({ failure }: { failure?: FormFailure }) {
  if (!failure) return null
  return (
    <p role="alert" className="text-sm wrap-anywhere text-destructive">
      {failure.message}
    </p>
  )
}
