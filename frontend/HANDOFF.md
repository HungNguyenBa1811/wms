# Frontend handoff

Work continues on `master`. See [README.md](README.md) for setup and module conventions and [API_PLAN.md](API_PLAN.md) for the complete endpoint inventory.

## Working features

| Browser route | Gateway operation | Behaviour |
| --- | --- | --- |
| `/login` | `POST /api/auth/login` | Can show the typed password. Shows invalid credentials inline, then returns to the requested page or opens the dashboard |
| `/dashboard` | `GET /api/reports/inbound`, `/api/reports/expiry`, `/api/purchase-orders`, `/api/inventory-lots` and `/api/stock-movements` | Charts of the last 30 days of receipts and of stock by expiry, counts that need attention, and the first rows of pending orders, unconfirmed receipts, lots to use first and recent movements. A failing service only affects its own cards |
| `/account/password` | `PUT /api/auth/password` | Changes the signed-in user's own password. Shows the role, the end of the session and what the role can do |
| `/account/staff/new` | `POST /api/auth/register`, `GET /api/auth/staff`, `PUT /api/auth/staff/{id}/lock`, `/role` and `/password` | Admins can create, filter and update non-admin roles, lock and unlock accounts and reset passwords |
| `/catalog/products`, `/catalog/categories`, `/catalog/warehouses`, `/catalog/suppliers` | `GET`, `POST`, `PUT` and `DELETE` on the matching `/api` path | Lists with one search box, plus a category filter for products, details, and create, edit and delete for admins and managers. Purchasing staff can also create and edit suppliers |
| `/purchase-orders` | `GET /api/purchase-orders` | Lists orders, receipt status, supplier, warehouse, line counts, creator, timestamp and receiver. Filters by status, supplier, warehouse and creation date, and sorts by age. The sidebar links to each status |
| `/purchase-orders/new` | `POST /api/purchase-orders` | Creates an order with one or more products. Each error appears on its own line |
| `/purchase-orders/:id` | `GET /api/purchase-orders/{id}`, `POST .../receive/retry` and `/reconcile` | Shows supplier, warehouse, line items, totals, receiver and the state of the receipt. While inventory has not answered, the page checks every second for 15 seconds and then every 10 seconds. Once the answer is overdue, the receiver can send the receipt again and an admin or manager can reconcile it |
| `/purchase-orders/:id/add-product` | `POST /api/purchase-orders/{id}/items` | Adds a product to a pending order |
| `/purchase-orders/:id/receive` | `POST /api/purchase-orders/{id}/receive` | Takes a lot number and an optional expiry date for every line. Opens the order, which waits for the answer. If inventory rejects a lot, the order is pending again and shows the reason |
| `/inventory-lots` | `GET /api/inventory-lots` | Lists lot numbers, products, warehouses, expiry dates and quantities in server order. Filters by lot number, warehouse, product and expiry. The sidebar links to expired and due lots |
| `/reports/daily-inbound` | `GET` and `POST /api/reports/daily-inbound` | Lists the stored figures per day. A row opens the movements behind it. An admin or manager can generate a day again from the button in the heading |
| `/settings` | None | Language, theme, rows per page, row height and a reset to defaults |
| `/reports/inbound` | `GET /api/reports/inbound` | Quantity per day as a chart, with the top 20 warehouses and products. Covers the last 30 days by default |
| `/reports/expiry` | `GET /api/reports/expiry` | Stock by days left until expiry |
| `/reports/stock` | `GET /api/reports/stock-summary` | Quantity, products and lots per warehouse |
| `/reports/balances` | `GET /api/inventory` | Quantity per product and warehouse. A row opens its lots |
| `/reports/suppliers` | `GET /api/purchase-orders/reports/suppliers` | Orders, value and average lead time per supplier |
| `/reports/movements` | `GET /api/stock-movements` and `/export` | All movements with filters and a CSV export |
| `/reports/movements/:id` | `GET /api/stock-movements/{id}` | Shows one movement, with links to its lot, product and warehouse |
| `/inventory-lots/:id` | `GET /api/inventory-lots/{id}`, `GET /api/stock-movements?lotId=` | Shows the lot and its latest 50 movements |

The app is in English with British date and number formats by default. The settings page switches it to Vietnamese, which also applies to API messages and the CSV headers. The login page uses the last language chosen in the browser. The topbar and the sidebar share one background. The menu button switches the sidebar between closed, with icons only, and open, with labels and a second level of links. It starts open on the dashboard and closed elsewhere, and each of the two remembers a change until the page reloads. Below 48rem it always starts closed and covers the page when open. The topbar button switches between the dark theme, which is the default, and the light theme. The settings page can also follow the theme of the device. The settings are stored in the browser under `wms.settings.<username>`, so they do not move to another device. The user name in the topbar opens a menu, on hover or click, with **Change password**, **Settings** and **Sign out**. Signing out clears the local token and returns to the login page. Icons without a label show it in a tooltip. An unknown address and a failed request, from 4xx to 5xx, open an error page that keeps the menu and offers what can help. A paginated list fills the screen. Its rows scroll under fixed column headings, and the pager stays at the bottom. Below about 700 pixels of height on a phone, and on the staff page when its columns stack, the page itself scrolls. A click anywhere on a list row opens it. On small screens and in dashboard cards the rows become a list, and the tables of a detail page scroll horizontally within the content area.

The app router composes lazy feature routes. Page types follow the loader return types. The shared client stores the bearer token under `wms.token`, clears it on an authenticated 401 and redirects to login. The login page returns to the requested page afterwards and ignores addresses on other sites. The token's role and expiry only decide what the UI offers. The server enforces permissions. The role matrix is defined in [session.ts](src/modules/auth/session.ts). All four roles can browse operational data. `PURCHASING_STAFF` creates orders and adds products. `WAREHOUSE_STAFF` receives orders. Only the original receiver with receiving access can retry an overdue receipt. `MANAGER` can perform both jobs, reconcile receipts, manage the catalog and regenerate reports. `ADMIN` also manages non-admin accounts. When a role changes, existing tokens keep their old permissions until expiry. Sign in again to acquire a fresh token. A failed login stays on the form. List requests forward the navigation abort signal and preserve the URL query, including repeated sort keys.

## Where to resume

All 45 public operations of the [API plan](API_PLAN.md) are connected. The database must have the `is_locked` and `line_number` columns described in the [setup guide](../README.md).

1. Commit a browser test suite. The checks below still run by hand.
2. Wait for the answers to the [open questions](../docs/known-issues.md#câu-hỏi-cho-mentor) before adding partial receipts.

The forms for a pending order share one rule. After a failed save the loader reads the order again, and an order that is no longer pending opens its detail page. The outcome of an unanswered receipt is therefore read from the server, never guessed.

The API returns the lines of an order as they were entered. The forms still name their inputs after the line or the product, because a position changes when a line is removed.

Four backend behaviours shape the master data screens.

- An update accepts a blank name or code because the server only requires them on creation. The form blocks this, but a direct API call does not.
- A saved supplier phone cannot be removed. The server ignores a missing value and rejects an empty one.
- Deleted records keep their unique names and codes. A 409 on save may refer to a record that no list shows.
- Products carry only a category ID and the API cannot look up several IDs at once. The product list sends one request per distinct category on the page and shows the ID if that fails.

## Verification

The frontend passed `npm test`, `npm run build` and `npm run lint` on 31 December 2026. On the same day a browser received orders on the Docker system, with a wrong expiry date and with Inventory stopped, and reconciled an overdue order. Browser checks of the other screens used mocked responses.

| Smoke check | Expected result |
| --- | --- |
| Create an order with two lines, remove the first and submit | The error of a line stays with that line, then the order opens |
| Receive an order with a lot that is in stock with another expiry date | The order opens as **Receiving**, then becomes **Pending** again and names the date in stock |
| Stop Inventory, then receive an order | The order opens as **Receiving** and becomes **Received** without a reload after Inventory is back |
| Leave Inventory stopped for 5 minutes, start it and reconcile as an admin | The receipt is confirmed, or the order is pending again. Staff do not see the button |
| Receive an order, then go back | The form does not open again |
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

Run live checks against an isolated environment. The `seed` profile recreates every table on startup.
