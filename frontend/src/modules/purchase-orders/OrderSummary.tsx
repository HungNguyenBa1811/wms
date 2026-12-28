import type { Names } from '~/modules/catalog'
import { useTranslation } from '~/shared/i18n'
import { Detail, DetailList } from '~/shared/lists'
import type { PurchaseOrder } from './types'

/** Plain names, because a link would leave the form below it */
export function OrderSummary({ order, names }: { order: PurchaseOrder; names: Names }) {
  const { t } = useTranslation()
  return (
    <DetailList>
      <Detail label={t('orders.id')}>{order.id}</Detail>
      <Detail label={t('fields.supplierId')}>{names[order.supplierId]}</Detail>
      <Detail label={t('fields.warehouseId')}>{names[order.warehouseId]}</Detail>
    </DetailList>
  )
}
