import { useLoaderData } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { inventoryLotsRoute } from '~/modules/inventory'
import { formatDateTime, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import type { balancesRoute } from './routes'

const filters = [warehouseFilter, productFilter]

export function BalancesPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof balancesRoute.loader>()

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title={t('reports.balances')} count={t('reports.balancesCount', { count: data.totalElements })} />
          <RecordFilters filters={filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={t('reports.balances')}
        name={t('fields.productId')}
        columns={[
          { label: t('fields.warehouseId') },
          { label: t('fields.quantity'), numeric: true },
          { label: t('fields.updated') },
        ]}
        items={data.content.map(({ id, warehouseId, productId, quantity, updatedAt }) => ({
          id,
          title: names[productId],
          to: `${inventoryLotsRoute.path}?${new URLSearchParams({ warehouseId, productId })}`,
          cells: [names[warehouseId], formatNumber(quantity), formatDateTime(updatedAt)],
        }))}
        empty={t('reports.stockEmpty')}
      />
    </ListPage>
  )
}
