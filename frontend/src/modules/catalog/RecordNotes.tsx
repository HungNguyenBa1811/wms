import { useTranslation } from '~/shared/i18n'
import { CanDoLists } from '~/shared/lists'
import { Card, CardContent, CardHeader, CardTitle } from '~/shared/ui'
import type { ResourceKind } from './types'

export function RecordNotes({ kind }: { kind: ResourceKind }) {
  const { t } = useTranslation()
  return (
    <Card className="max-w-2xl">
      <CardHeader>
        <CardTitle>
          <h2 className="m-0 text-lg font-semibold">{t('catalog.about', { records: t(`catalog.${kind}.many`) })}</h2>
        </CardTitle>
      </CardHeader>
      <CardContent>
        <CanDoLists
          can={t(`catalog.${kind}.can`, { returnObjects: true })}
          cannot={t(`catalog.${kind}.cannot`, { returnObjects: true })}
        />
      </CardContent>
    </Card>
  )
}
