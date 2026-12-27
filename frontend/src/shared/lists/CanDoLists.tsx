import { useTranslation } from '~/shared/i18n'

export function CanDoLists({ can, cannot }: { can: readonly string[]; cannot: readonly string[] }) {
  const { t } = useTranslation()
  const never = t('common.never', { returnObjects: true })
  return (
    <div className="@container">
      <div className="grid gap-6 @md:grid-cols-2">
        <IconList title={t('common.canDo')} icon="fas fa-check" items={can} />
        <IconList title={t('common.cannotDo')} icon="fas fa-times" items={[...cannot, ...never]} />
      </div>
    </div>
  )
}

function IconList({ title, icon, items }: { title: string; icon: string; items: readonly string[] }) {
  return (
    <section>
      <h3 className="mt-0 mb-3 text-sm font-semibold">{title}</h3>
      <ul className="m-0 grid list-none gap-2 p-0 text-sm">
        {items.map((item) => (
          <li key={item} className="flex gap-2.5">
            <i className={`${icon} mt-1 w-3.5 shrink-0 text-center text-xs text-muted-foreground`} aria-hidden />
            {item}
          </li>
        ))}
      </ul>
    </section>
  )
}
