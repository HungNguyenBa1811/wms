import { useLoaderData, useLocation } from 'react-router'
import { EmptyRow, ListHeading, Pager } from '~/shared/lists'
import { TextLink } from '~/shared/navigation'
import { LinkButton, Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '~/shared/ui'
import { RecordFilters } from './RecordFilters'
import { catalogPath, displayValue } from './resources'
import type { ListData } from './types'

export function RecordListPage() {
  const { resource, page, names, canEdit } = useLoaderData<ListData>()
  const { search } = useLocation()
  const columns = resource.fields.filter((field) => !field.detailOnly)

  return (
    <div key={resource.path}>
      <ListHeading title={resource.title} count={page.totalElements} unit={resource.singular} plural={resource.plural}>
        {canEdit && (
          <LinkButton className="h-10 px-4" to={catalogPath(resource, 'new') + search}>
            <i className="fas fa-plus" aria-hidden />
            New {resource.singular}
          </LinkButton>
        )}
      </ListHeading>
      <RecordFilters filters={resource.filters} check={resource.checkFilters} names={names} />
      <Table aria-label={resource.title}>
        <TableHeader>
          <TableRow>
            {columns.map((field) => (
              <TableHead key={field.name} className={field.numeric ? 'text-right' : undefined}>{field.label}</TableHead>
            ))}
          </TableRow>
        </TableHeader>
        <TableBody>
          {page.content.length === 0 && <EmptyRow columns={columns.length}>{`No ${resource.plural} found`}</EmptyRow>}
          {page.content.map((record) => (
            <TableRow key={record.id}>
              {columns.map((field, index) => (
                <TableCell
                  key={field.name}
                  className={field.numeric ? 'text-right' : 'max-w-72 min-w-28 wrap-anywhere whitespace-normal'}
                >
                  {index === 0 ? (
                    <TextLink to={catalogPath(resource, record.id) + search}>{displayValue(field, record, names)}</TextLink>
                  ) : (
                    displayValue(field, record, names)
                  )}
                </TableCell>
              ))}
            </TableRow>
          ))}
        </TableBody>
      </Table>
      <Pager data={page} />
    </div>
  )
}
