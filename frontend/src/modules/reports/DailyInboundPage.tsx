import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { isAdmin } from '~/modules/auth'
import { productFilter, RecordFilters, warehouseFilter } from '~/modules/catalog'
import { formatDate, localDay } from '~/shared/format'
import { Field, FormError, type FormFailure } from '~/shared/forms'
import { ItemTable, Pager } from '~/shared/lists'
import { Button } from '~/shared/ui'
import { optionalPeriodFilter } from './filters'
import { count } from './numbers'
import { ReportHeading } from './ReportHeading'
import { movementsRoute, type dailyInboundRoute } from './routes'
import type { DailyInbound } from './types'

const filters = [optionalPeriodFilter, warehouseFilter, productFilter]
const columns = [
  { label: 'Warehouse' },
  { label: 'Product' },
  { label: 'Quantity', numeric: true },
  { label: 'Receipt lines', numeric: true },
]

function movementsPath({ reportDate, warehouseId, productId }: DailyInbound) {
  return `${movementsRoute.path}?${new URLSearchParams({ from: reportDate, to: reportDate, warehouseId, productId })}`
}

export function DailyInboundPage() {
  const { data, names } = useLoaderData<typeof dailyInboundRoute.loader>()
  const failure = useActionData<FormFailure>()
  const generating = useNavigation().formMethod === 'POST'

  return (
    <>
      <ReportHeading title="Daily inbound">
        Goods received per day, warehouse and product. Each day is added automatically at 01:00 the next morning.
      </ReportHeading>
      {isAdmin() && (
        <Form method="post" noValidate className="mb-6 rounded-lg border p-4">
          <h2 className="m-0 mb-3 text-base font-semibold">Generate a report</h2>
          <div className="flex flex-wrap items-end gap-3">
            <Field
              label="Day to report"
              name="reportDate"
              type="date"
              max={localDay()}
              defaultValue={localDay(-1)}
              error={failure?.fields.reportDate}
            />
            <Button type="submit" variant="outline" className="h-11 px-4" disabled={generating}>
              {generating ? 'Generating…' : 'Generate'}
            </Button>
          </div>
          <p className="mt-3 mb-0 text-sm text-muted-foreground">Replaces the figures of that day if they already exist.</p>
          <FormError failure={failure} />
        </Form>
      )}
      <RecordFilters filters={filters} names={names} />
      <ItemTable
        label="Daily inbound"
        name="Date"
        columns={columns}
        items={data.content.map((row) => ({
          id: `${row.reportDate} ${row.warehouseId} ${row.productId}`,
          title: formatDate(row.reportDate),
          to: movementsPath(row),
          cells: [names[row.warehouseId], names[row.productId], count(row.totalQuantity), count(row.movementCount)],
        }))}
        empty="No figures for these filters"
      />
      <Pager data={data} />
    </>
  )
}
