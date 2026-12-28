import { useLoaderData } from 'react-router'
import { products, RecordLink, warehouses } from '~/modules/catalog'
import { formatDateTime, formatNumber } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { Detail, DetailList, EmptyRow } from '~/shared/lists'
import { BackLink, TextLink, useLinkFromHere } from '~/shared/navigation'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { formatExpiry } from './expiry'
import { Quantity } from './Quantity'
import { inventoryLotsRoute, movementsPath, type inventoryLotRoute } from './routes'

export function InventoryLotPage() {
  const { t } = useTranslation()
  const { lot, movements, names } = useLoaderData<typeof inventoryLotRoute.loader>()
  const linkFromHere = useLinkFromHere()

  return (
    <div className="max-w-4xl">
      <BackLink list={inventoryLotsRoute.path} listName={t('places.lots')} />
      <h1 className="m-0 text-2xl font-bold tracking-tight wrap-anywhere md:text-[2rem] md:leading-10">
        {t('lots.lot', { number: lot.lotNumber })}
      </h1>
      <DetailList>
        <Detail label={t('fields.productId')}><RecordLink resource={products} id={lot.productId} names={names} /></Detail>
        <Detail label={t('fields.warehouseId')}>
          <RecordLink resource={warehouses} id={lot.warehouseId} names={names} />
        </Detail>
        <Detail label={t('fields.quantity')}>{formatNumber(lot.quantity)}</Detail>
        <Detail label={t('fields.expiryDate')}>{formatExpiry(lot.expiryDate)}</Detail>
        <Detail label={t('lots.firstReceived')}>
          {lot.createdBy
            ? t('common.atBy', { time: formatDateTime(lot.createdAt), user: lot.createdBy })
            : formatDateTime(lot.createdAt)}
        </Detail>
      </DetailList>
      <h2 className="mt-8 mb-4 text-lg font-semibold">
        {t('reports.movements')}
        {movements.totalElements > movements.content.length && (
          <span className="ml-3 text-sm font-normal text-muted-foreground">
            {t('lots.movementsShown', {
              shown: movements.content.length,
              total: formatNumber(movements.totalElements),
            })}
          </span>
        )}
      </h2>
      <Table aria-label={t('reports.movements')}>
        <TableHeader>
          <TableRow>
            <TableHead>{t('fields.date')}</TableHead>
            <TableHead className="text-right">{t('fields.quantity')}</TableHead>
            <TableHead>{t('fields.reason')}</TableHead>
            <TableHead>{t('fields.by')}</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {movements.content.length === 0 && <EmptyRow columns={4}>{t('reports.movementsEmpty')}</EmptyRow>}
          {movements.content.map((movement) => (
            <TableRow key={movement.id}>
              <TableCell>
                <TextLink to={linkFromHere(`${movementsPath}/${movement.id}`)}>{formatDateTime(movement.createdAt)}</TextLink>
              </TableCell>
              <TableCell className="text-right"><Quantity movement={movement} /></TableCell>
              <TableCell className="min-w-48 wrap-anywhere whitespace-normal">{movement.reason}</TableCell>
              <TableCell>{movement.createdBy ?? '—'}</TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  )
}
