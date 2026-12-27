import { useSearchParams } from 'react-router'
import type { Page } from '~/shared/api'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'

export function Pager({ data }: { data: Page<unknown> }) {
  const { t } = useTranslation()
  const [params, setParams] = useSearchParams()

  function go(page: number) {
    params.set('page', String(page))
    setParams(params)
  }

  return (
    <div className="flex shrink-0 flex-wrap items-center justify-end gap-3 border-t py-3 text-sm">
      <Button
        variant="outline"
        size="icon"
        className="max-md:size-11"
        aria-label={t('nav.previousPage')}
        disabled={data.page === 0}
        onClick={() => go(data.page - 1)}
      >
        <i className="fas fa-chevron-left" aria-hidden />
      </Button>
      {t('nav.page', { page: data.page + 1, total: Math.max(data.totalPages, 1) })}
      <Button
        variant="outline"
        size="icon"
        className="max-md:size-11"
        aria-label={t('nav.nextPage')}
        disabled={data.page + 1 >= data.totalPages}
        onClick={() => go(data.page + 1)}
      >
        <i className="fas fa-chevron-right" aria-hidden />
      </Button>
    </div>
  )
}
