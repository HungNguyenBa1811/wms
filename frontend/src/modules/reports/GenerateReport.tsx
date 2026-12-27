import { useState } from 'react'
import { useFetcher, useLocation } from 'react-router'
import { localDay } from '~/shared/format'
import { Field, FormError, type FormFailure } from '~/shared/forms'
import { Button, Popover, PopoverContent, PopoverTrigger } from '~/shared/ui'

export function GenerateReport() {
  const { key } = useLocation()
  // A generated report opens at a new location, which closes the form
  const [openAt, setOpenAt] = useState<string>()

  return (
    <Popover open={openAt === key} onOpenChange={(open) => setOpenAt(open ? key : undefined)}>
      <PopoverTrigger render={<Button variant="outline" className="h-10 px-4" />}>
        <i className="fas fa-sync-alt" aria-hidden />
        Generate report
      </PopoverTrigger>
      <PopoverContent align="end" className="w-72 p-4">
        <GenerateForm />
      </PopoverContent>
    </Popover>
  )
}

function GenerateForm() {
  const fetcher = useFetcher<FormFailure>()
  const generating = fetcher.state !== 'idle'

  return (
    <fetcher.Form method="post" noValidate className="grid gap-4">
      <Field
        label="Day to report"
        name="reportDate"
        type="date"
        max={localDay()}
        defaultValue={localDay(-1)}
        hint="This replaces the figures of that day if they already exist"
        error={fetcher.data?.fields.reportDate}
      />
      <FormError failure={fetcher.data} />
      <Button type="submit" className="h-10" disabled={generating}>
        {generating ? 'Generating…' : 'Generate'}
      </Button>
    </fetcher.Form>
  )
}
