import { Form, useActionData, useLoaderData, useLocation, useNavigation } from 'react-router'
import { FormError, type FormFailure } from '~/shared/forms'
import { Button, LinkButton } from '~/shared/ui'
import { CatalogInput } from './CatalogInput'
import { catalogPath } from './resources'
import type { RecordFormData } from './types'

export function RecordFormPage() {
  const { resource, record, names } = useLoaderData<RecordFormData>()
  const failure = useActionData<FormFailure>()
  const submitting = useNavigation().state !== 'idle'
  const { search } = useLocation()
  const cancelPath = record ? catalogPath(resource, record.id) : catalogPath(resource)

  return (
    <div key={resource.path + record?.id} className="max-w-md">
      <h1 className="mt-0 mb-6 text-2xl font-bold tracking-tight md:text-[2rem] md:leading-10">
        {record ? 'Edit' : 'New'} {resource.singular}
      </h1>
      <Form method="post" noValidate className="grid gap-5">
        {resource.fields.map((field) => {
          const value = String(record?.[field.name] ?? '')
          return (
            <div key={field.name}>
              {field.permanent && <input type="hidden" name={`saved.${field.name}`} value={value} />}
              <CatalogInput
                field={field.required ? field : { ...field, label: `${field.label} (optional)` }}
                value={value}
                names={names}
                error={failure?.fields[field.name]}
              />
            </div>
          )
        })}
        <FormError failure={failure} />
        <div className="flex flex-wrap gap-3">
          <Button className="h-11 px-5" type="submit" disabled={submitting}>
            {submitting ? 'Saving…' : `Save ${resource.singular}`}
          </Button>
          <LinkButton variant="ghost" className="h-11 px-5" to={cancelPath + search}>Cancel</LinkButton>
        </div>
      </Form>
    </div>
  )
}
