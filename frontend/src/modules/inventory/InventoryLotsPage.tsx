import { useLoaderData, useLocation, useSearchParams } from 'react-router'
import { productFilter, RecordFilters, warehouseFilter, type Filter } from '~/modules/catalog'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { expired, expiryChoices, formatExpiry } from './expiry'
import type { inventoryLotsRoute } from './routes'

function titleFor(expiryBefore: string | null) {
  if (!expiryBefore) return 'Inventory lots'
  if (expiryBefore === expired()) return 'Expired lots'
  const choice = expiryChoices().find(({ value }) => value === expiryBefore)
  return choice ? `Lots ${choice.label.toLowerCase()}` : `Lots expiring before ${formatExpiry(expiryBefore)}`
}

function filtersFor(expiryBefore: string | null): Filter[] {
  const choices = expiryChoices()
  if (expiryBefore && !choices.some(({ value }) => value === expiryBefore))
    choices.push({ value: expiryBefore, label: `Before ${formatExpiry(expiryBefore)}` })
  return [
    { type: 'search', name: 'lotNumber', label: 'lot number' },
    warehouseFilter,
    productFilter,
    { type: 'choice', name: 'expiryBefore', label: 'Expiry', empty: 'Any expiry date', choices },
  ]
}

const columns = [{ label: 'Warehouse' }, { label: 'Expiry date' }, { label: 'Quantity', numeric: true }]

export function InventoryLotsPage() {
  const { data, names } = useLoaderData<typeof inventoryLotsRoute.loader>()
  const { pathname, search } = useLocation()
  const expiryBefore = useSearchParams()[0].get('expiryBefore')
  const title = titleFor(expiryBefore)

  return (
    <ListPage
      data={data}
      header={
        <>
          <ListHeading title={title} count={data.totalElements} unit="lot" />
          <RecordFilters filters={filtersFor(expiryBefore)} names={names} />
        </>
      }
    >
      <ItemTable
        label={title}
        name="Product and lot"
        columns={columns}
        items={data.content.map((lot) => ({
          id: lot.id,
          title: names[lot.productId],
          note: `Lot ${lot.lotNumber}`,
          to: `${pathname}/${lot.id}${search}`,
          cells: [names[lot.warehouseId], formatExpiry(lot.expiryDate), lot.quantity.toLocaleString('en-GB')],
        }))}
        empty="No inventory lots found"
      />
    </ListPage>
  )
}
