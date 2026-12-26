import { Form, useActionData, useLoaderData, useNavigation } from 'react-router'
import { isAdmin } from '~/modules/auth'
import { products, RecordFilters, RecordLink, warehouses } from '~/modules/catalog'
import { formatDate, localDay } from '~/shared/format'
import { Field, FormError, type FormFailure } from '~/shared/forms'
import { EmptyRow, Pager } from '~/shared/lists'
import { Button, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { dateFilter, productFilter, warehouseFilter } from './filters'
import { count } from './numbers'
import { ReportHeading } from './ReportHeading'
import type { dailyInboundRoute } from './routes'

const filters = [dateFilter, warehouseFilter, productFilter]
const wrap = 'min-w-32 py-2 wrap-anywhere whitespace-normal'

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
      <Table aria-label="Daily inbound">
        <TableHeader>
          <TableRow>
            <TableHead>Date</TableHead>
            <TableHead>Warehouse</TableHead>
            <TableHead>Product</TableHead>
            <TableHead className="text-right">Quantity</TableHead>
            <TableHead className="text-right">Receipt lines</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {data.content.length === 0 && <EmptyRow columns={5}>No figures for these filters</EmptyRow>}
          {data.content.map((row) => (
            <TableRow key={`${row.reportDate} ${row.warehouseId} ${row.productId}`}>
              <TableCell>{formatDate(row.reportDate)}</TableCell>
              <TableCell className={wrap}><RecordLink resource={warehouses} id={row.warehouseId} names={names} /></TableCell>
              <TableCell className={wrap}><RecordLink resource={products} id={row.productId} names={names} /></TableCell>
              <TableCell className="text-right">{count(row.totalQuantity)}</TableCell>
              <TableCell className="text-right">{count(row.movementCount)}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={data} />
    </>
  )
}
