import { useEffect } from 'react'
import { useFetcher, useLocation } from 'react-router'
import { localDay } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import { movementsCsvRoute } from './routes'

export function ExportButton() {
  const { t } = useTranslation()
  const fetcher = useFetcher<typeof movementsCsvRoute.loader>()
  const { search } = useLocation()
  const exporting = fetcher.state !== 'idle'
  const { csv, error } = fetcher.data ?? {}

  useEffect(() => {
    if (fetcher.data?.csv) save(fetcher.data.csv)
  }, [fetcher.data])

  return (
    <div className="flex flex-wrap items-center justify-end gap-3">
      <span role="status" className="text-sm text-muted-foreground">{!exporting && (error ?? (csv && t('reports.exported')))}</span>
      <Button
        type="button"
        variant="outline"
        className="h-10 px-4"
        disabled={exporting}
        onClick={() => fetcher.load(movementsCsvRoute.path + search)}
      >
        <i className="fas fa-file-csv" aria-hidden />
        {exporting ? t('reports.exporting') : t('reports.exportCsv')}
      </Button>
    </div>
  )
}

function save(csv: string) {
  // fetch drops the byte order mark, and Excel needs it to read UTF-8
  const url = URL.createObjectURL(new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = `stock-movements-${localDay()}.csv`
  link.click()
  URL.revokeObjectURL(url)
}
