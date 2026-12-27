import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter, type Filter } from '~/modules/catalog'
import { formatNumber } from '~/shared/format'
import { t, useTranslation } from '~/shared/i18n'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { dueDays, dueWithin, expired, expiryChoices, formatExpiry } from './expiry'
import type { inventoryLotsRoute } from './routes'

function titleFor(expiryBefore: string | null) {
  if (!expiryBefore) return t('lots.title')
  if (expiryBefore === expired()) return t('lots.titleExpired')
  const days = dueDays.find((count) => dueWithin(count) === expiryBefore)
  return days ? t('lots.titleDue', { days }) : t('lots.titleBefore', { date: formatExpiry(expiryBefore) })
}

function filtersFor(expiryBefore: string | null): Filter[] {
  const choices = expiryChoices()
  if (expiryBefore && !choices.some(({ value }) => value === expiryBefore))
    choices.push({ value: expiryBefore, label: t('lots.before', { date: formatExpiry(expiryBefore) }) })
  return [
    { type: 'search', name: 'lotNumber', label: 'lots.search' },
    warehouseFilter,
    productFilter,
    { type: 'choice', name: 'expiryBefore', label: 'fields.expiry', empty: 'lots.anyExpiry', choices },
  ]
}

export function InventoryLotsPage() {
  const { t } = useTranslation()
  const { data, names } = useLoaderData<typeof inventoryLotsRoute.loader>()
  const { pathname, search } = useLocation()
  const expiryBefore = useSearchParams()[0].get('expiryBefore')
  const title = titleFor(expiryBefore)
  const columns = [
    { label: t('fields.warehouseId') },
    { label: t('fields.expiryDate') },
    { label: t('fields.quantity'), numeric: true },
  ]

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title={title} count={t('lots.count', { count: data.totalElements })} />
          <RecordFilters filters={filtersFor(expiryBefore)} names={names} />
        </>
      }
    >
      <ItemTable
        label={title}
        name={t('fields.productAndLot')}
        columns={columns}
        items={data.content.map((lot) => ({
          id: lot.id,
          title: names[lot.productId],
          note: t('lots.lot', { number: lot.lotNumber }),
          to: `${pathname}/${lot.id}${search}`,
          cells: [names[lot.warehouseId], formatExpiry(lot.expiryDate), formatNumber(lot.quantity)],
        }))}
        empty={t('lots.empty')}
      />
    </ListPage>
  )
}
