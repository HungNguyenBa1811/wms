import { useLoaderData } from 'react-router'
import { catalogPath, productFilter, RecordFilters, warehouses } from '~/modules/catalog'
import { formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { useLinkFromHere } from '~/shared/navigation'
import { share, sum } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { stockRoute } from './routes'
import { SummaryTable } from './SummaryTable'

const filters = [productFilter]

export function StockPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof stockRoute.loader>()
  const linkFromHere = useLinkFromHere()
  const quantity = sum(data, (row) => row.totalQuantity)
  const lots = sum(data, (row) => row.lotCount)

  return (
    <>
      <ReportHeading title={t('reports.stock')}>{t('reports.stockNote')}</ReportHeading>
      <RecordFilters filters={filters} names={names} />
      <SummaryTable
        title={t('reports.stock')}
        name={t('fields.warehouseId')}
        figures={[t('fields.quantity'), t('fields.products'), t('fields.lots'), t('fields.share')]}
        rows={data.map((row) => ({
          id: row.warehouseId,
          name: names[row.warehouseId],
          to: linkFromHere(catalogPath(warehouses, row.warehouseId)),
          figures: [
            formatNumber(row.totalQuantity),
            formatNumber(row.productCount),
            formatNumber(row.lotCount),
            share(row.totalQuantity, quantity),
          ],
        }))}
        total={[formatNumber(quantity), '', formatNumber(lots), '']}
        empty={t('reports.stockEmpty')}
      />
    </>
  )
}
