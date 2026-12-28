# WMS frontend

The warehouse UI, in English and Vietnamese, supports a dashboard, sign-in, password changes, staff account management, master data management, purchase orders and inventory lots with details, and reports. It uses React, React Router, strict TypeScript, Vite, Tailwind CSS, Recharts, React DayPicker, i18next and shadcn/ui with Base UI.

## Run locally

Use Node.js 22.12 or later and npm. Start the gateway and the services using the [repository setup guide](../README.md). Use an account from that environment.

From the repository root, run the following commands.

```sh
cd frontend
npm ci
npm run dev
```

Open the URL printed by Vite, usually `http://localhost:5173`. [vite.config.ts](vite.config.ts) forwards `/api` to `http://localhost:8080`. A production host must also route `/api` to the gateway and serve `index.html` for browser routes such as `/purchase-orders`.

| Command from `frontend/` | Purpose |
| --- | --- |
| `npm run dev` | Start Vite with hot reload |
| `npm run lint` | Check React rules, imports and code quality with Oxlint |
| `npm test` | Run the request and route tests with Vitest |
| `npm run build` | Type-check and build the production files in `dist/` |
| `npm run preview` | Serve the latest local build |

## Where code belongs

| Directory | Responsibility |
| --- | --- |
| [src/app](src/app) | Route composition, topbar, sidebar, navigation links and the error page |
| [src/modules/dashboard](src/modules/dashboard) | Charts, counts and short lists that link to the other modules |
| [src/modules/auth](src/modules/auth) | Login, session, route guards and the account screens |
| [src/modules/catalog](src/modules/catalog) | Products, categories, warehouses and suppliers, built from one set of pages |
| [src/modules/purchase-orders](src/modules/purchase-orders) | Order list, detail and forms, receipt recovery, status display and order types |
| [src/modules/inventory](src/modules/inventory) | Inventory lots, lot and movement details, expiry rules, loaders and types |
| [src/modules/reports](src/modules/reports) | Report pages, the quantity chart, period rules and the CSV export |
| [src/modules/settings](src/modules/settings) | The settings page |
| [src/shared/api](src/shared/api) | Gateway client, typed errors, paginated requests and the page envelope |
| [src/shared/filters](src/shared/filters) | Search box, choice list and period picker of a filter bar, and the period presets |
| [src/shared/forms](src/shared/forms) | Labelled fields, the two-column form layout, the searchable record selector, form errors and the mapping from server errors to fields |
| [src/shared/lists](src/shared/lists) | List heading, the item table, pagination, empty rows and the label and value list of a detail page |
| [src/shared/i18n](src/shared/i18n) | English and Vietnamese texts, and the current language |
| [src/shared/navigation](src/shared/navigation) | Text links, and back links that return to the page a record was opened from |
| [src/shared/settings](src/shared/settings) | Language, theme, rows per page and row height, stored in the browser per account |
| [src/shared/token](src/shared/token) | Access token storage and the claims in it |
| [src/shared/format](src/shared/format) | Date, time, number and money formats of the current language |
| [src/shared/ui](src/shared/ui) | Local shadcn components and their public exports |

Each folder above exposes its public API through `index.tsx`. The `~` alias points to `src`. Use named imports from the owning folder across boundaries and relative imports within it.

```tsx
import { purchaseOrdersRoute } from '~/modules/purchase-orders'
import { loadPage, type Page } from '~/shared/api'
import { ItemTable, ListPage } from '~/shared/lists'
import { Button, Table } from '~/shared/ui'
```

Keep barrels small and explicit. Export routes, types and components that callers actually need. Import a sibling from its file inside the same module to avoid a circular dependency through the barrel. Oxlint rejects deep alias imports such as `~/shared/ui/button`. Shared code should stay independent of business modules.

## Add a feature

1. Start with the owning module. Add a folder under `src/modules` for a new business area. Keep page components, DTOs, local controls and requests together.
2. Define the route in `routes.ts` with `satisfies RouteObject`. Follow the [inventory example](src/modules/inventory/routes.ts) to load the page lazily while its loader fetches data. Use `loadPage<T>` for paginated reads and `api<T>` for other requests. Both accept paths relative to `/api`. Pass `returnTo: request.url` to `api` so that an expired session comes back to the same page.
3. For a form, return a `SaveResult` from the route's action and turn caught errors into one with `toFormFailure`. Follow [account.ts](src/modules/auth/account.ts). It rethrows redirects, and its second argument explains what to do when the result of a write is unknown.
4. Explicitly export the route from the module's `index.tsx`. Register it in [app/router.tsx](src/app/router.tsx). For the sidebar, reference the route's path in [navigation.ts](src/app/navigation.ts). Pages and filtered views inside a section become its `children`, not tabs on the page. They show only in the open sidebar, so the page title must name the current view.
5. Add loading, empty and error states. Verify keyboard navigation and narrow screens. Preserve query parameters when paging. Cover requests and actions in a `*.test.ts` file next to the code. Update the [API plan](API_PLAN.md) when an operation becomes available.

## Add or change a text

Every text lives in [en.ts](src/shared/i18n/en.ts) and [vi.ts](src/shared/i18n/vi.ts) under the same key. English is the default. `npm run build` fails when Vietnamese misses a key, and a test fails when its variables differ.

- In a component, take `t` from `useTranslation()`, so that it renders again when the language changes. Elsewhere, import `t` from `~/shared/i18n`.
- Call `t` while rendering or handling a request, never in a constant at the top of a file, because that text would keep the first language. Store the key there instead, typed as `TextKey`.
- Give a count both a `_one` and an `_other` key in English and only `_other` in Vietnamese, and pass `count`.
- Format dates and numbers with `~/shared/format`, which follows the language.
- The API client sends the language as `Accept-Language`, so show messages from the server as they are. Names and reasons stored in the database are not translated.

## Change master data

[resources.ts](src/modules/catalog/resources.ts) describes the fields, filters and rules of each resource. The list, detail and form pages read that description, so a new field usually needs a change in that file and a label under `fields` in the texts. The form notes are the `can` and `cannot` texts of the resource.

- To pick a record in another form, use `RecordSelect` with a route that returns an `OptionPage`. Each resource already serves one at `/catalog/<resource>/options`.
- On update the API ignores missing fields and accepts blank ones. The form therefore checks required fields itself and sends a cleared optional field as an empty string. Mark a field `permanent` when the API rejects an empty string.

## Build a form with lines

Follow [lines.ts](src/modules/purchase-orders/lines.ts). Each line has a hidden `line` input with its key, and `lineField` names its other inputs. `toLinesFailure` moves a server error from the position of a line to its key.

## Build a list or detail page

- To filter another page, pass `Filter` entries to `RecordFilters`. A filter is a search box, a record, a choice or a period. Each change applies at once, goes back to the first page and stays in the URL. A period without `empty` is required and shows `defaultPeriod` until the user picks one. Follow [PurchaseOrdersPage.tsx](src/modules/purchase-orders/PurchaseOrdersPage.tsx).
- Draw a list with `ItemTable`. Lead with the name people recognise and put the code or ID in `note`. A click anywhere on the row opens `to`, so do not add other links to the cells. In a narrow container the same rows become a list. Wrap a paginated one in `ListPage`, which fills the screen, scrolls the rows inside it and keeps the heading, filters and pager in view.
- Show a column for each record that a list can be filtered by, so that the result can be checked.
- When a page outside the list opens a record, wrap the path in `useLinkFromHere`. `RecordLink` already does. `BackLink` on the record then leads back to that page, and otherwise to the list with its filters. A new kind of page needs an entry in [back.ts](src/shared/navigation/back.ts) and a name under `places` in the texts.
- Write a hint or note as one complete sentence without a colon.
- `loadPage` adds the chosen number of rows and moves to the last page when the requested one no longer exists.
- An error thrown by a loader opens [ErrorPage](src/app/ErrorPage.tsx) next to the sidebar. [errors.ts](src/app/errors.ts) chooses the text for each status.
- To show the name behind an ID, load it with `lookupLabels` and render `RecordLink`. It falls back to the ID.

## Use shadcn/ui

Check [the UI barrel](src/shared/ui/index.tsx) before adding a primitive. For a missing component, run the local CLI from `frontend/`, for example `npx shadcn add dialog`. Review the generated files and dependency changes before accepting replacements. The command may wait for an answer before it overwrites a file such as `button.tsx`. `npx shadcn view dialog` prints the source without writing anything.

- [components.json](components.json) targets `src/shared/ui` with the Base Nova style. Re-export the components you use from that folder's `index.tsx`. Use relative imports for other primitives inside the same folder.
- Keep business logic and domain labels in feature modules. Use the semantic colour variables in [index.css](src/index.css), which define the light and dark themes. Check both when you add a colour.
- Follow the repository's Font Awesome 5 convention for library icons. Replace any generated Lucide imports before linting. The sidebar uses local SVGs.

## Draw a chart

Use Recharts through `ChartContainer` from `~/shared/ui`. [QuantityChart.tsx](src/modules/reports/QuantityChart.tsx) draws one series over days or categories. Keep the same figures in a table on the page, so that they can be read without the chart. Load chart pages lazily, because Recharts is larger than the rest of a page.

See [HANDOFF.md](HANDOFF.md) for verification steps, backend compatibility and open work.
