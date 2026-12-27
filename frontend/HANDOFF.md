# Frontend handoff

The branch is `feat/frontend-scaffold`. See [README.md](README.md) for setup and module conventions and [API_PLAN.md](API_PLAN.md) for the complete endpoint inventory.

## Working features

| Browser route | Gateway operation | Behaviour |
| --- | --- | --- |
| `/login` | `POST /api/auth/login` | Shows invalid credentials inline, then returns to the requested page or opens the dashboard |
| `/dashboard` | `GET /api/reports/inbound`, `/api/reports/expiry`, `/api/purchase-orders`, `/api/inventory-lots` and `/api/stock-movements` | Charts of the last 30 days of receipts and of stock by expiry, counts that need attention, and the first rows of pending orders, unconfirmed receipts, lots to use first and recent movements. A failing service only affects its own cards |
| `/account/password` | `PUT /api/auth/password` | Changes the signed-in user's own password. Shows the role, the end of the session and what the role can do |
| `/account/staff/new` | `POST /api/auth/register`, `GET /api/auth/staff`, `PUT /api/auth/staff/{id}/lock` and `/password` | Lets an admin create, lock and unlock staff accounts and reset their passwords |
| `/catalog/products`, `/catalog/categories`, `/catalog/warehouses`, `/catalog/suppliers` | `GET`, `POST`, `PUT` and `DELETE` on the matching `/api` path | Lists with one search box, plus a category filter for products, details, and create, edit and delete for admins. The form explains what can be changed later. Staff can browse |
| `/purchase-orders` | `GET /api/purchase-orders` | Lists orders, receipt status, supplier, warehouse, line counts, creator, timestamp and receiver. Filters by status, supplier, warehouse and creation date. The sidebar links to each status |
| `/purchase-orders/:id` | `GET /api/purchase-orders/{id}` | Shows supplier, warehouse, line items, totals, receiver and the retry state. Read only |
| `/inventory-lots` | `GET /api/inventory-lots` | Lists lot numbers, products, warehouses, expiry dates and quantities in server order. Filters by lot number, warehouse, product and expiry. The sidebar links to expired and due lots |
| `/reports/daily-inbound` | `GET` and `POST /api/reports/daily-inbound` | Lists the stored figures per day. A row opens the movements behind it. An admin can generate a day again from the button in the heading |
| `/settings` | None | Language, theme, rows per page, row height and a reset to defaults |
| `/reports/inbound` | `GET /api/reports/inbound` | Quantity per day as a chart, with the top 20 warehouses and products. Covers the last 30 days by default |
| `/reports/expiry` | `GET /api/reports/expiry` | Stock by days left until expiry |
| `/reports/stock` | `GET /api/reports/stock-summary` | Quantity, products and lots per warehouse |
| `/reports/suppliers` | `GET /api/purchase-orders/reports/suppliers` | Orders, value and average lead time per supplier |
| `/reports/movements` | `GET /api/stock-movements` and `/export` | All movements with filters and a CSV export |
| `/inventory-lots/:id` | `GET /api/inventory-lots/{id}`, `GET /api/stock-movements?lotId=` | Shows the lot and its latest 50 movements |

The app is in English with British date and number formats by default. The settings page switches it to Vietnamese, which also applies to API messages and the CSV headers. The login page uses the last language chosen in the browser. The topbar and the sidebar share one background. The menu button switches the sidebar between closed, with icons only, and open, with labels and a second level of links. It starts open on the dashboard and closed elsewhere, and each of the two remembers a change until the page reloads. Below 48rem it always starts closed and covers the page when open. The topbar button switches between the dark theme, which is the default, and the light theme. The settings page can also follow the theme of the device. The settings are stored in the browser under `wms.settings.<username>`, so they do not move to another device. The user name in the topbar opens a menu, on hover or click, with **Change password**, **Settings** and **Sign out**. Signing out clears the local token and returns to the login page. Icons without a label show it in a tooltip. An unknown address and a failed request, from 4xx to 5xx, open an error page that keeps the menu and offers what can help. A paginated list fills the screen. Its rows scroll under fixed column headings, and the pager stays at the bottom. Below about 700 pixels of height on a phone, and on the staff page when its columns stack, the page itself scrolls. A click anywhere on a list row opens it. On small screens and in dashboard cards the rows become a list, and the tables of a detail page scroll horizontally within the content area.

The app router composes lazy feature routes. Page types follow the loader return types. The shared client stores the bearer token under `wms.token`, clears it on an authenticated 401 and redirects to login. The login page returns to the requested page afterwards and ignores addresses on other sites. The token's role and expiry only decide what the UI offers. The server enforces permissions. A failed login stays on the form. List requests forward the navigation abort signal and preserve the URL query, including repeated sort keys.

## Where to resume

**Start with phase 3 of the [API plan](API_PLAN.md).** Phases 1, 2 and 6 are complete and 38 of 45 public operations are connected. The order and lot detail pages from phases 3 and 4 are done. The backend must have the `is_locked` column described in the [setup guide](../README.md).

1. Build the order form with `RecordSelect` and the `/catalog/<resource>/options` routes for suppliers, warehouses and products. Keep the seven internal service calls out of the browser.
2. Before implementing receipt actions, verify the target backend's recovery states. An inventory write may have succeeded after a browser timeout. Reload the order before deciding whether to receive, retry or reconcile.

Four backend behaviours shape the master data screens.

- An update accepts a blank name or code because the server only requires them on creation. The form blocks this, but a direct API call does not.
- A saved supplier phone cannot be removed. The server ignores a missing value and rejects an empty one.
- Deleted records keep their unique names and codes. A 409 on save may refer to a record that no list shows.
- Products carry only a category ID and the API cannot look up several IDs at once. The product list sends one request per distinct category on the page and shows the ID if that fails.

## Verification

Phases 1 and 2 passed `npm test`, `npm run build` and `npm run lint`. Browser checks used mocked gateway responses. Live gateway integration and a committed browser test suite remain open.

| Smoke check | Expected result |
| --- | --- |
| Try invalid credentials, then sign in with a valid account | The error stays on the form, then the dashboard opens |
| Open a list with filters and repeated sort parameters, then change page | Only the page parameter changes |
| Switch to Lots and test a single row, zero rows and a missing expiry | Counts use the correct singular or plural, the empty message appears and an undated lot reads “No expiry date” |
| Change the password with a wrong current password, then a correct one | The error keeps the input, then the page confirms the change |
| Open `/account/staff/new` as staff, then as an admin | Staff see a permission message, admins see the form |
| Type the start of a product code, then part of a name | The list follows without a button, and the box keeps the focus |
| Filter orders by supplier and a custom period, then go back | Each filter applies at once and Back undoes the last one |
| Filter products by category, open one, edit it and go back | The list keeps its filters and page |
| Delete a category that has products, then an unused one | The reason appears on the page, then the list opens without the deleted record |
| Simulate an authenticated 401 and a list 503 separately | A 401 clears the token and opens login, which returns to the same page after sign-in. A 503 shows the error page with **Try again** and leaves the sidebar available for navigation |
| Open an order, then one of its products, edit it and go back twice | The first link returns to the order, the second to the filtered list |
| Toggle the sidebar on the dashboard and on another page | The second level appears only when open and marks the current page |
| Tab through the sidebar and test at 320, 390 and 1366 pixels | Focus stays visible, long IDs wrap and the lists show each value with its label, without widening the page |
| Export movements with a filter, then open the file in a spreadsheet | The rows match the filter and accented text is readable |
| Lock a staff account, then sign in with it | The login form says that the account is locked |
| Choose 10 rows and compact rows, then open a list and sign in as another user | The list follows the choice, and the other user still has the defaults |
| Open a long list at 1366 x 650 and go to the next page | Only the rows scroll, the pager stays in view, and the next page starts at its first row |
| Choose Tiếng Việt, open a list, submit an empty form and sign out | Every label, date, number, API message and the login page are in Vietnamese |
| Switch the theme, then reload | The page opens in the chosen theme without a flash of the other one |
| Sign out and revisit a protected URL | The app returns to login |

Run live checks against an isolated environment. The `seed` profile recreates every table on startup. Follow the repository's [frontend merge guidance](../README.md) when bringing this branch into `master`.
