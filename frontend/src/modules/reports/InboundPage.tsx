import { useLoaderData } from 'react-router'
import { catalogPath, productFilter, products, RecordFilters, warehouseFilter, warehouses } from '~/modules/catalog'
import { formatDate, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { useLinkFromHere } from '~/shared/navigation'
import { periodFilter } from './filters'
import { InboundChart } from './InboundChart'
import { share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { inboundRoute } from './routes'
import { SummaryTable } from './SummaryTable'
import type { InboundSummary } from './types'

const filters = [periodFilter, warehouseFilter, productFilter]

export function InboundPage() {
  const { t } = useTranslation()
  const { data, period, names } = useLoaderData<typeof inboundRoute.loader>()
  const linkFromHere = useLinkFromHere()
  const columns = [t('fields.quantity'), t('fields.receiptLines'), t('fields.share')]
  const empty = t('reports.inboundEmpty')
  const total = sum(data.byDay, (day) => day.totalQuantity)
  const lines = sum(data.byDay, (day) => day.movementCount)
  const figures = (row: InboundSummary) => [
    formatNumber(row.totalQuantity),
    formatNumber(row.movementCount),
    share(row.totalQuantity, total),
  ]

  return (
    <>
      <ReportHeading title={t('reports.inbound')}>
        {t('reports.inboundSummary', {
          units: formatNumber(total),
          lines: formatNumber(lines),
          from: formatDate(period.from),
          to: formatDate(period.to),
        })}
      </ReportHeading>
      <RecordFilters filters={filters} names={names} defaultPeriod={period} />
      <InboundChart days={data.byDay} />
      <details className="mt-4">
        <summary className="w-fit cursor-pointer rounded-sm text-sm font-medium focus-visible:outline-2 focus-visible:outline-ring">
          {t('reports.figuresPerDay')}
        </summary>
        <div className="mt-3">
          <SummaryTable
            title={t('reports.perDay')}
            name={t('fields.date')}
            figures={columns}
            rows={data.byDay
              .filter((day) => day.movementCount > 0)
              .map((day) => ({ id: day.key, name: formatDate(day.key), figures: figures(day) }))}
            empty={empty}
          />
        </div>
      </details>
      <div className="mt-8 grid items-start gap-8 xl:grid-cols-2">
        <section>
          <h2 className="mt-0 mb-4 text-lg font-semibold">{t('reports.topWarehouses')}</h2>
          <SummaryTable
            title={t('reports.topWarehouses')}
            name={t('fields.warehouseId')}
            figures={columns}
            rows={data.byWarehouse.map((row) => ({
              id: row.key,
              name: names[row.key],
              to: linkFromHere(catalogPath(warehouses, row.key)),
              figures: figures(row),
            }))}
            empty={empty}
          />
        </section>
        <section>
          <h2 className="mt-0 mb-4 text-lg font-semibold">{t('reports.topProducts')}</h2>
          <SummaryTable
            title={t('reports.topProducts')}
            name={t('fields.productId')}
            figures={columns}
            rows={data.byProduct.map((row) => ({
              id: row.key,
              name: names[row.key],
              to: linkFromHere(catalogPath(products, row.key)),
              figures: figures(row),
            }))}
            empty={empty}
          />
        </section>
      </div>
    </>
  )
}
