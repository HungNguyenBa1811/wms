import { CanDoLists } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import type { Resource } from './types'

export function RecordNotes({ resource }: { resource: Resource }) {
  return (
    <Card className="max-w-2xl">
      <CardHeader>
        <CardTitle><h2 className="m-0 text-lg font-semibold">About {resource.plural}</h2></CardTitle>
      </CardHeader>
      <CardContent>
        <CanDoLists {...resource.notes} />
      </CardContent>
    </Card>
  )
}
