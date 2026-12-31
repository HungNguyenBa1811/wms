import { Form, useActionData, useLoaderData, useLocation, useNavigation } from 'react-router'
import { FormColumns, FormError, RequestKey, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Button, LinkButton } from '~/shared/ui'
import { CatalogInput } from './CatalogInput'
import { RecordNotes } from './RecordNotes'
import { catalogPath } from './resources'
import type { RecordFormData } from './types'

export function RecordFormPage() {
  const { t } = useTranslation()
  const { resource, record, names } = useLoaderData<RecordFormData>()
  const failure = useActionData<FormFailure>()
  const submitting = useNavigation().state !== 'idle'
  const { search } = useLocation()
  const noun = { record: t(`catalog.${resource.kind}.one`) }
  const cancelPath = record ? catalogPath(resource, record.id) : catalogPath(resource)

  return (
    <div key={resource.path + record?.id}>
      <h1 className="mt-0 mb-6 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">
        {record ? t('catalog.edit', noun) : t('catalog.new', noun)}
      </h1>
      <FormColumns
        form={
          <Form method="post" noValidate className="grid gap-5">
            {!record && <RequestKey />}
            {resource.fields.map((field) => {
              const value = String(record?.[field.name] ?? '')
              return (
                <div key={field.name}>
                  {field.permanent && <input type="hidden" name={`saved.${field.name}`} value={value} />}
                  <CatalogInput field={field} value={value} names={names} error={failure?.fields[field.name]} />
                </div>
              )
            })}
            <FormError failure={failure} />
            <div className="flex flex-wrap gap-3">
              <Button className="h-11 px-5" type="submit" disabled={submitting}>
                {submitting ? t('common.saving') : t('catalog.save', noun)}
              </Button>
              <LinkButton variant="ghost" className="h-11 px-5" to={cancelPath + search}>
                {t('common.cancel')}
              </LinkButton>
            </div>
          </Form>
        }
      >
        <RecordNotes kind={resource.kind} />
      </FormColumns>
    </div>
  )
}
