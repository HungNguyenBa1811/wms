import type { ComponentProps } from 'react'
import { useTranslation } from '~/shared/i18n'
import { staffRoles } from './types'

export function RoleSelect({ all, ...props }: ComponentProps<'select'> & { all?: boolean }) {
  const { t } = useTranslation()
  return (
    <select
      name="role"
      className="h-10 max-w-full rounded-lg border border-input bg-background px-3 text-sm text-foreground"
      {...props}
    >
      {all && <option value="">{t('staff.allRoles')}</option>}
      {staffRoles.map((role) => <option key={role} value={role}>{t(`auth.roles.${role}`)}</option>)}
    </select>
  )
}
