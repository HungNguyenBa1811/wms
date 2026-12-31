import { useRef, useState } from 'react'
import { Form, useActionData, useLocation } from 'react-router'
import { catalogPath, suppliers, warehouses } from '~/modules/catalog'
import { FormError, RecordSelect, RequestKey, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button } from '~/shared/ui'
import { FormActions } from './FormActions'
import { OrderLineFields } from './OrderLineFields'
import { purchaseOrdersRoute } from './routes'

export function NewOrderPage() {
  const { t } = useTranslation()
  const failure = useActionData<FormFailure>()
  const { search } = useLocation()
  const [lines, setLines] = useState([0])
  const addButton = useRef<HTMLButtonElement>(null)

  function remove(line: number) {
    setLines(lines.filter((other) => other !== line))
    // The button that had the focus is gone
    addButton.current?.focus()
  }

  return (
    <div className="@container max-w-4xl">
      <h1 className="mt-0 mb-6 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">{t('orders.new')}</h1>
      <Form method="post" noValidate className="grid gap-6">
        <RequestKey />
        <div className="grid gap-5 @xl:grid-cols-2">
          <RecordSelect
            name="supplierId"
            label={t('fields.supplierId')}
            source={catalogPath(suppliers, 'options')}
            error={failure?.fields.supplierId}
          />
          <RecordSelect
            name="warehouseId"
            label={t('fields.warehouseId')}
            source={catalogPath(warehouses, 'options')}
            error={failure?.fields.warehouseId}
          />
        </div>
        <section>
          <h2 className="mt-0 mb-1 text-lg font-semibold">{t('fields.lineItems')}</h2>
          <p className="mt-0 mb-4 text-sm text-muted-foreground">{t('orders.linesNote')}</p>
          <ul className="m-0 list-none divide-y border-y p-0">
            {lines.map((line, index) => (
              <li key={line} className="flex items-start gap-3 py-5">
                <OrderLineFields line={String(line)} failure={failure} />
                <Button
                  type="button"
                  variant="ghost"
                  size="icon"
                  className="mt-5.5 size-11"
                  aria-label={t('orders.removeLine', { number: index + 1 })}
                  disabled={lines.length === 1}
                  onClick={() => remove(line)}
                >
                  <i className="fas fa-trash-alt" aria-hidden />
                </Button>
              </li>
            ))}
          </ul>
          <Button
            ref={addButton}
            type="button"
            variant="outline"
            className="mt-4 h-10 px-4"
            onClick={() => setLines([...lines, Math.max(...lines) + 1])}
          >
            <i className="fas fa-plus" aria-hidden />
            {t('orders.addProduct')}
          </Button>
        </section>
        <FormError failure={failure} />
        <FormActions save={t('orders.create')} cancelPath={purchaseOrdersRoute.path + search} />
      </Form>
    </div>
  )
}
