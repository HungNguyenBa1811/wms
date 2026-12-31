import { Form, useActionData, useLoaderData, useLocation } from 'react-router'
import { localDay } from '~/shared/format'
import { Field, FormError, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { FormActions } from './FormActions'
import { lineField } from './lines'
import { OrderSummary } from './OrderSummary'
import { ReceiptNotice } from './ReceiptNotice'
import { orderPath } from './requests'
import type { receiveOrderRoute } from './routes'

export function ReceiveOrderPage() {
  const { t } = useTranslation()
  const { order, names } = useLoaderData<typeof receiveOrderRoute.loader>()
  const failure = useActionData<FormFailure>()
  const { search } = useLocation()
  const field = (productId: string, name: 'lotNumber' | 'expiryDate') => ({
    name: lineField(productId, name),
    error: failure?.fields[lineField(productId, name)],
  })

  return (
    <div className="@container max-w-4xl">
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('orders.receiveTitle')}</h1>
      <OrderSummary order={order} names={names} />
      {!failure && <ReceiptNotice order={order} names={names} />}
      <Form method="post" noValidate className="grid gap-6">
        <section>
          <h2 className="mt-0 mb-1 text-lg font-semibold">{t('fields.lineItems')}</h2>
          <p className="mt-0 mb-4 text-sm text-muted-foreground">{t('orders.receiveNote')}</p>
          <ul className="m-0 list-none divide-y border-y p-0">
            {order.items.map(({ productId, quantity }) => (
              <li key={productId} className="grid gap-4 py-5 @xl:grid-cols-[minmax(0,1fr)_14rem_12rem]">
                <input type="hidden" name="line" value={productId} />
                <div className="wrap-anywhere">
                  <p className="m-0 font-semibold">{names[productId]}</p>
                  <p className="mt-1 mb-0 text-sm text-muted-foreground">
                    {t('orders.units', { count: quantity })}
                  </p>
                </div>
                <Field {...field(productId, 'lotNumber')} label={t('fields.lotNumber')} autoComplete="off" />
                <Field
                  {...field(productId, 'expiryDate')}
                  label={t('form.optional', { field: t('fields.expiryDate') })}
                  type="date"
                  min={localDay()}
                />
              </li>
            ))}
          </ul>
        </section>
        <FormError failure={failure} />
        <FormActions save={t('orders.receive')} cancelPath={orderPath(order.id) + search} />
      </Form>
    </div>
  )
}
