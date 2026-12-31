import { useActionData, useLoaderData, useLocation } from 'react-router'
import { can } from '~/modules/auth'
import { formatDateTime } from '~/shared/format'
import { FormError, type FormFailure } from '~/shared/forms'
import { useTranslation } from '~/shared/i18n'
import { Detail, DetailList } from '~/shared/lists'
import { BackLink } from '~/shared/navigation'
import { LinkButton } from '~/shared/ui'
import { DeleteRecord } from './DeleteRecord'
import { catalogPath, displayValue } from './resources'
import type { RecordData } from './types'

export function RecordPage() {
  const { t } = useTranslation()
  const { resource, record, names, canEdit } = useLoaderData<RecordData>()
  const failure = useActionData<FormFailure>()
  const { search } = useLocation()
  const created = formatDateTime(record.createdAt)

  return (
    <div className="max-w-2xl">
      <BackLink list={catalogPath(resource)} listName={t(`catalog.${resource.kind}.many`)} />
      <h1 className="m-0 text-2xl font-bold tracking-tight wrap-anywhere md:text-[2rem] md:leading-10">
        {resource.labelOf(record)}
      </h1>
      <DetailList>
        {resource.fields.map((field) => (
          <Detail key={field.name} label={t(`fields.${field.name}`)}>{displayValue(field, record, names)}</Detail>
        ))}
        <Detail label={t('fields.created')}>
          {record.createdBy ? t('common.atBy', { time: created, user: record.createdBy }) : created}
        </Detail>
      </DetailList>
      <FormError failure={failure} />
      {canEdit && (
        <div className="mt-4 flex flex-wrap gap-3">
          <LinkButton variant="outline" className="h-10 px-4" to={catalogPath(resource, record.id, 'edit') + search}>
            <i className="fas fa-pen" aria-hidden />
            {t('catalog.editAction')}
          </LinkButton>
          {can('manage') && <DeleteRecord kind={resource.kind} label={resource.labelOf(record)} />}
        </div>
      )}
    </div>
  )
}
