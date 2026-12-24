import { useSearchParams } from 'react-router'
import { Button } from '~/components/ui/button'
import type { Page } from '~/types'

export function Pager({ data }: { data: Page<unknown> }) {
  const [params, setParams] = useSearchParams()

  function go(page: number) {
    params.set('page', String(page))
    setParams(params)
  }

  return (
    <div className="mt-4 flex items-center gap-3 text-sm">
      <Button variant="outline" size="icon" aria-label="Trang trước" disabled={data.page === 0} onClick={() => go(data.page - 1)}>
        <i className="fas fa-chevron-left" aria-hidden />
      </Button>
      Trang {data.page + 1} / {Math.max(data.totalPages, 1)}
      <Button
        variant="outline"
        size="icon"
        aria-label="Trang sau"
        disabled={data.page + 1 >= data.totalPages}
        onClick={() => go(data.page + 1)}
      >
        <i className="fas fa-chevron-right" aria-hidden />
      </Button>
      <span className="text-muted-foreground">{data.totalElements} dòng</span>
    </div>
  )
}
