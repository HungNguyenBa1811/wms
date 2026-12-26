import { Outlet } from 'react-router'
import { SectionTabs } from '~/shared/navigation'
import { catalogPath, resources } from './resources'

export function CatalogLayout() {
  return (
    <>
      <div className="mb-6 md:mb-8">
        <SectionTabs
          label="Catalog"
          links={resources.map((resource) => ({ to: catalogPath(resource), label: resource.title }))}
        />
      </div>
      <Outlet />
    </>
  )
}
