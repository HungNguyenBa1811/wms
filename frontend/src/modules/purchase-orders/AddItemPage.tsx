import { Form, useActionData, useLoaderData, useLocation } from 'react-router'
import { FormError, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { FormActions } from './FormActions'
import { OrderLineFields } from './OrderLineFields'
import { OrderSummary } from './OrderSummary'
import { orderPath } from './requests'
import type { addItemRoute } from './routes'

export function AddItemPage() {
  const { t } = useTranslation()
  const { order, names } = useLoaderData<typeof addItemRoute.loader>()
  const failure = useActionData<FormFailure>()
  const { search } = useLocation()

  return (
    <div className="@container max-w-4xl">
      <h1 className="m-0 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('orders.addProduct')}</h1>
      <OrderSummary order={order} names={names} />
      <Form method="post" noValidate className="grid gap-6">
        <OrderLineFields line="0" failure={failure} />
        <p className="m-0 text-sm text-muted-foreground">{t('orders.linesNote')}</p>
        <FormError failure={failure} />
        <FormActions save={t('orders.addProduct')} cancelPath={orderPath(order.id) + search} />
      </Form>
    </div>
  )
}
