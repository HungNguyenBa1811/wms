import { useNavigation } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { Button, LinkButton } from '~/shared/ui'

export function FormActions({ save, cancelPath }: { save: string; cancelPath: string }) {
  const { t } = useTranslation()
  const submitting = useNavigation().state !== 'idle'
  return (
    <div className="flex flex-wrap gap-3">
      <Button className="h-11 px-5" type="submit" disabled={submitting}>
        {submitting ? t('common.saving') : save}
      </Button>
      <LinkButton variant="ghost" className="h-11 px-5" to={cancelPath}>{t('common.cancel')}</LinkButton>
    </div>
  )
}
