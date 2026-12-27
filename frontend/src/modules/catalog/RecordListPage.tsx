import { useLoaderData, useLocation } from 'react-router'
import { useTranslation } from '~/shared/i18n'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { LinkButton } from '~/shared/ui'
import { RecordFilters } from './RecordFilters'
import { catalogPath, displayValue } from './resources'
import type { ListData } from './types'

export function RecordListPage() {
  const { t } = useTranslation()
  const { resource, page, names, canEdit } = useLoaderData<ListData>()
  const { search } = useLocation()
  const { kind } = resource
  const title = t(`catalog.${kind}.title`)
  const columns = resource.fields.filter(
    ({ name, detailOnly }) => !detailOnly && name !== 'name' && name !== resource.code,
  )

  return (
    <ListPage
      key={resource.path}
      data={page}
      header={
        <>
          <ListHeading title={title} count={t(`catalog.${kind}.count`, { count: page.totalElements })}>
            {canEdit && (
              <LinkButton className="h-10 px-4" to={catalogPath(resource, 'new') + search}>
                <i className="fas fa-plus" aria-hidden />
                {t('catalog.new', { record: t(`catalog.${kind}.one`) })}
              </LinkButton>
            )}
          </ListHeading>
          <RecordFilters filters={resource.filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={title}
        name={t('fields.name')}
        columns={columns.map(({ name, numeric }) => ({ label: t(`fields.${name}`), numeric }))}
        items={page.content.map((record) => ({
          id: record.id,
          title: String(record.name),
          note: resource.code && String(record[resource.code]),
          to: catalogPath(resource, record.id) + search,
          cells: columns.map((field) => displayValue(field, record, names)),
        }))}
        empty={t('catalog.empty', { records: t(`catalog.${kind}.many`) })}
      />
    </ListPage>
  )
}
