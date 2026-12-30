import { cn } from 'cn'
import { useState, type ComponentProps } from 'react'
import { useTranslation } from '~/shared/i18n'
import { Input } from '~/shared/ui'
import { FieldFrame } from './FieldFrame'

type PasswordFieldProps = Omit<ComponentProps<'input'>, 'id' | 'type'> & { name: string; label: string; error?: string }

export function PasswordField({ name, label, error, className, ...props }: PasswordFieldProps) {
  const { t } = useTranslation()
  const [visible, setVisible] = useState(false)

  return (
    <FieldFrame name={name} label={label} error={error}>
      {(input) => (
        <div className="relative">
          <Input
            className={cn('h-11 pr-12', className)}
            name={name}
            type={visible ? 'text' : 'password'}
            {...input}
            {...props}
          />
          <button
            type="button"
            aria-label={t('auth.showPassword')}
            aria-pressed={visible}
            aria-controls={name}
            className="absolute inset-y-0 right-0 grid w-12 cursor-pointer place-items-center rounded-lg text-muted-foreground outline-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-inset"
            onClick={() => setVisible(!visible)}
          >
            <i className={visible ? 'fas fa-eye-slash' : 'fas fa-eye'} aria-hidden />
          </button>
        </div>
      )}
    </FieldFrame>
  )
}
