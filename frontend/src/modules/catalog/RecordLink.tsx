import { TextLink, useLinkFromHere } from '~/shared/navigation'
import { catalogPath } from './resources'
import type { Names, Resource } from './types'

export function RecordLink({ resource, id, names }: { resource: Resource; id: string; names: Names }) {
  const linkFromHere = useLinkFromHere()
  return <TextLink to={linkFromHere(catalogPath(resource, id))}>{names[id] ?? id}</TextLink>
}
