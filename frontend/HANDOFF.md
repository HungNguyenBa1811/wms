# Frontend handoff

The branch is `feat/frontend-scaffold`. See [README.md](README.md) for setup and module conventions and [API_PLAN.md](API_PLAN.md) for the complete endpoint inventory.

## Working features

| Browser route | Gateway operation | Behaviour |
| --- | --- | --- |
| `/login` | `POST /api/auth/login` | Shows invalid credentials inline, then returns to the requested page or opens orders |
| `/account/password` | `PUT /api/auth/password` | Changes the signed-in user's own password |
| `/account/staff/new` | `POST /api/auth/register` | Lets an admin create a staff account without switching sessions |
| `/catalog/products`, `/catalog/categories`, `/catalog/warehouses`, `/catalog/suppliers` | `GET`, `POST`, `PUT` and `DELETE` on the matching `/api` path | Lists with filters, details, and create, edit and delete for admins. Staff can browse |
| `/purchase-orders` | `GET /api/purchase-orders` | Lists orders, receipt status, line counts, creator, timestamp and receiver |
| `/inventory-lots` | `GET /api/inventory-lots` | Lists lot numbers, products, expiry dates and quantities in server order |

The app uses English labels and British date and number formatting. The left sidebar keeps each icon above its label. The sign-out button clears the local token and returns to the login page. Tables scroll horizontally within the content area on small screens.

The app router composes lazy feature routes. Page types follow the loader return types. The shared client stores the bearer token under `wms.token`, clears it on an authenticated 401 and redirects to login. The login page returns to the requested page afterwards and ignores addresses on other sites. The token's role and expiry only decide what the UI offers. The server enforces permissions. A failed login stays on the form. List requests forward the navigation abort signal and preserve the URL query, including repeated sort keys.

## Where to resume

**Start with phase 3 of the [API plan](API_PLAN.md).** Phases 1 and 2 are complete and 25 of 36 public operations are connected. This branch contains the target backend, `master` at `f80e690`.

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
| Try invalid credentials, then sign in with a valid account | The error stays on the form, then the orders page opens |
| Open a list with filters and repeated sort parameters, then change page | Only the page parameter changes |
| Switch to Lots and test a single row, zero rows and a missing expiry | Counts use the correct singular or plural, the empty message appears and an undated lot reads “No expiry date” |
| Change the password with a wrong current password, then a correct one | The error keeps the input, then the page confirms the change |
| Open `/account/staff/new` as staff, then as an admin | Staff see a permission message, admins see the form |
| Filter products by category, open one, edit it and go back | The list keeps its filters and page |
| Delete a category that has products, then an unused one | The reason appears on the page, then the list opens without the deleted record |
| Simulate an authenticated 401 and a list 503 separately | A 401 clears the token and opens login, which returns to the same page after sign-in. A 503 leaves the sidebar available for navigation |
| Tab through the sidebar and test at 320, 390 and 1366 pixels | Focus stays visible, long IDs wrap and the table can scroll without widening the page |
| Sign out and revisit a protected URL | The app returns to login |

Run live checks against an isolated environment. The `seed` profile recreates every table on startup. Follow the repository's [frontend merge guidance](../README.md) when bringing this branch into `master`.
