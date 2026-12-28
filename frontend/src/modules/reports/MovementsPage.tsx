import { useLoaderData, useLocation } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { Quantity } from '~/modules/inventory'
import { formatDateTime } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { ExportButton } from './ExportButton'
import { optionalPeriodFilter } from './filters'
import type { movementsRoute } from './routes'

const filters = [optionalPeriodFilter, warehouseFilter, productFilter]

export function MovementsPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof movementsRoute.loader>()
  const { pathname, search } = useLocation()
  const columns = [
    { label: t('fields.date') },
    { label: t('fields.warehouseId') },
    { label: t('fields.quantity'), numeric: true },
    { label: t('fields.reason') },
    { label: t('fields.by') },
  ]

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading
            title={t('reports.movements')}
            count={t('reports.movementsCount', { count: data.totalElements })}
          >
            <ExportButton />
          </ListHeading>
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={t('reports.movements')}
        name={t('fields.productAndLot')}
        columns={columns}
        items={data.content.map((movement) => ({
          id: movement.id,
          title: names[movement.productId],
          note: t('lots.lot', { number: movement.lotNumber }),
          to: `${pathname}/${movement.id}${search}`,
          cells: [
            formatDateTime(movement.createdAt),
            names[movement.warehouseId],
            <Quantity key="quantity" movement={movement} />,
            movement.reason,
            movement.createdBy ?? '—',
          ],
        }))}
        empty={t('reports.movementsEmpty')}
      />
    </ListPage>
  )
}
