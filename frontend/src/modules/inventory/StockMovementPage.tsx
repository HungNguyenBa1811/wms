import { useLoaderData } from 'react-router'
import { products, RecordLink, warehouses } from '~/modules/catalog'
import { formatDateTime } from '~/shared/format'
import { useTranslation } from '~/shared/i18n'
import { Detail, DetailList } from '~/shared/lists'
import { BackLink, TextLink, useLinkFromHere } from '~/shared/navigation'
import { formatExpiry } from './expiry'
import { Quantity } from './Quantity'
import { inventoryLotsRoute, movementsPath, type stockMovementRoute } from './routes'

export function StockMovementPage() {
  const { t } = useTranslation()
  const { movement, names } = useLoaderData<typeof stockMovementRoute.loader>()
  const linkFromHere = useLinkFromHere()

  return (
    <div className="max-w-4xl">
      <BackLink list={movementsPath} listName={t('places.movements')} />
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('lots.movement')}</h1>
      <DetailList>
        <Detail label={t('fields.quantity')}><Quantity movement={movement} /></Detail>
        <Detail label={t('fields.productId')}>
          <RecordLink resource={products} id={movement.productId} names={names} />
        </Detail>
        <Detail label={t('fields.warehouseId')}>
          <RecordLink resource={warehouses} id={movement.warehouseId} names={names} />
        </Detail>
        <Detail label={t('fields.lotNumber')}>
          <TextLink to={linkFromHere(`${inventoryLotsRoute.path}/${movement.lotId}`)}>{movement.lotNumber}</TextLink>
        </Detail>
        <Detail label={t('fields.expiryDate')}>{formatExpiry(movement.expiryDate)}</Detail>
        <Detail label={t('fields.reason')}>{movement.reason}</Detail>
        <Detail label={t('fields.date')}>
          {movement.createdBy
            ? t('common.atBy', { time: formatDateTime(movement.createdAt), user: movement.createdBy })
            : formatDateTime(movement.createdAt)}
        </Detail>
      </DetailList>
    </div>
  )
}
