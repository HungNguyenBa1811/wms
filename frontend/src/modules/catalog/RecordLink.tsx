import { TextLink } from '~/shared/navigation'
import { catalogPath } from './resources'
import type { Names, Resource } from './types'

export function RecordLink({ resource, id, names }: { resource: Resource; id: string; names: Names }) {
  return <TextLink to={catalogPath(resource, id)}>{names[id] ?? id}</TextLink>
}
