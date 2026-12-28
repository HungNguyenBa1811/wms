import { catalogPath, products } from '~/modules/catalog'
import { Field, RecordSelect, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { lineField } from './lines'

export function OrderLineFields({ line, failure }: { line: string; failure?: FormFailure }) {
  const { t } = useTranslation()
  const field = (name: 'productId' | 'quantity' | 'unitCost') => ({
    name: lineField(line, name),
    label: t(`fields.${name}`),
    error: failure?.fields[lineField(line, name)],
  })

  return (
    <div className="grid min-w-0 flex-1 gap-4 @xl:grid-cols-[minmax(0,1fr)_7rem_9rem]">
      <input type="hidden" name="line" value={line} />
      <RecordSelect {...field('productId')} source={catalogPath(products, 'options')} />
      <Field {...field('quantity')} inputMode="numeric" autoComplete="off" />
      <Field {...field('unitCost')} inputMode="decimal" autoComplete="off" />
    </div>
  )
}
