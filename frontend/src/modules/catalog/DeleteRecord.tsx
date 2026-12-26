import { useState } from 'react'
import { useNavigation, useSubmit } from 'react-router'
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

export function DeleteRecord({ kind, label }: { kind: string; label: string }) {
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
        {deleting ? 'Deleting…' : 'Delete'}
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>Delete this {kind}?</AlertDialogTitle>
          <AlertDialogDescription className="wrap-anywhere">
            {label} will no longer be available. You cannot undo this here.
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel className="h-10 px-4">Cancel</AlertDialogCancel>
          <AlertDialogAction variant="destructive" className="h-10 px-4" onClick={confirm}>
            Delete {kind}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
