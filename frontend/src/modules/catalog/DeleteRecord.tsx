import { useState } from 'react'
import { useNavigation, useSubmit } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
  Button,
} from '~/shared/ui'
import type { ResourceKind } from './types'

export function DeleteRecord({ kind, label }: { kind: ResourceKind; label: string }) {
  const { t } = useTranslation()
  const record = t(`catalog.${kind}.one`)
  const [open, setOpen] = useState(false)
  const submit = useSubmit()
  const deleting = useNavigation().formMethod === 'DELETE'

  function confirm() {
    setOpen(false)
    submit(null, { method: 'delete' })
  }

  return (
    <AlertDialog open={open} onOpenChange={setOpen}>
      <AlertDialogTrigger render={<Button variant="destructive" className="h-10 px-4" disabled={deleting} />}>
        <i className="fas fa-trash-alt" aria-hidden />
        {deleting ? t('catalog.deleting') : t('catalog.delete')}
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>{t('catalog.deleteTitle', { record })}</AlertDialogTitle>
          <AlertDialogDescription className="wrap-anywhere">
            {t('catalog.deleteHelp', { name: label })}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel className="h-10 px-4">{t('common.cancel')}</AlertDialogCancel>
          <AlertDialogAction variant="destructive" className="h-10 px-4" onClick={confirm}>
            {t('catalog.deleteRecord', { record })}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
