import { useLoaderData, useLocation } from 'react-router'
import { ItemTable, ListHeading, ListPage } from '~/shared/lists'
import { LinkButton } from '~/shared/ui'
import { RecordFilters } from './RecordFilters'
import { catalogPath, displayValue } from './resources'
import type { ListData } from './types'

export function RecordListPage() {
  const { resource, page, names, canEdit } = useLoaderData<ListData>()
  const { search } = useLocation()
  const columns = resource.fields.filter(
    ({ name, detailOnly }) => !detailOnly && name !== 'name' && name !== resource.code,
  )

  return (
    <ListPage
      key={resource.path}
      data={page}
      header={
        <>
          <ListHeading title={resource.title} count={page.totalElements} unit={resource.singular} plural={resource.plural}>
            {canEdit && (
              <LinkButton className="h-10 px-4" to={catalogPath(resource, 'new') + search}>
                <i className="fas fa-plus" aria-hidden />
                New {resource.singular}
              </LinkButton>
            )}
          </ListHeading>
          <RecordFilters filters={resource.filters} names={names} />
        </>
      }
    >
      <ItemTable
        label={resource.title}
        name="Name"
        columns={columns}
        items={page.content.map((record) => ({
          id: record.id,
          title: String(record.name),
          note: resource.code && String(record[resource.code]),
          to: catalogPath(resource, record.id) + search,
          cells: columns.map((field) => displayValue(field, record, names)),
        }))}
        empty={`No ${resource.plural} found`}
      />
    </ListPage>
  )
}
