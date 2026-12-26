import { useActionData, useLoaderData, useLocation } from 'react-router'
import { FormError, type FormFailure } from '~/shared/forms'
import { LinkButton } from '~/shared/ui'
import { BackLink } from './BackLink'
import { DeleteRecord } from './DeleteRecord'
import { catalogPath, displayValue } from './resources'
import type { RecordData } from './types'

export function RecordPage() {
  const { resource, record, names, canEdit } = useLoaderData<RecordData>()
  const failure = useActionData<FormFailure>()
  const { search } = useLocation()
  const created = new Date(record.createdAt).toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
  const details = [
    ...resource.fields.map((field) => [field.label, displayValue(field, record, names)]),
    ['Created', record.createdBy ? `${created} by ${record.createdBy}` : created],
  ]

  return (
    <div className="max-w-2xl">
      <BackLink to={catalogPath(resource) + search}>{`Back to ${resource.plural}`}</BackLink>
      <h1 className="m-0 text-2xl font-bold tracking-tight wrap-anywhere md:text-[2rem] md:leading-10">
        {resource.labelOf(record)}
      </h1>
      <dl className="my-6 border-t">
        {details.map(([label, value]) => (
          <div key={label} className="grid gap-x-6 gap-y-1 border-b py-3 sm:grid-cols-[10rem_1fr]">
            <dt className="text-sm text-muted-foreground">{label}</dt>
            <dd className="m-0 wrap-anywhere">{value}</dd>
          </div>
        ))}
      </dl>
      <FormError failure={failure} />
      {canEdit && (
        <div className="mt-4 flex flex-wrap gap-3">
          <LinkButton variant="outline" className="h-10 px-4" to={catalogPath(resource, record.id, 'edit') + search}>
            <i className="fas fa-pen" aria-hidden />
            Edit
          </LinkButton>
          <DeleteRecord kind={resource.singular} label={resource.labelOf(record)} />
        </div>
      )}
    </div>
  )
}
