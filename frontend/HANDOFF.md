# Frontend handoff

The branch is `feat/frontend-scaffold`. See [README.md](README.md) for setup and module conventions and [API_PLAN.md](API_PLAN.md) for the complete endpoint inventory.

## Working features

| Browser route | Gateway operation | Behaviour |
| --- | --- | --- |
| `/login` | `POST /api/auth/login` | Shows invalid credentials inline, then returns to the requested page or opens orders |
| `/account/password` | `PUT /api/auth/password` | Changes the signed-in user's own password |
| `/account/staff/new` | `POST /api/auth/register` | Lets an admin create a staff account without switching sessions |
| `/purchase-orders` | `GET /api/purchase-orders` | Lists orders, receipt status, line counts, creator, timestamp and receiver |
| `/inventory-lots` | `GET /api/inventory-lots` | Lists lot numbers, products, expiry dates and quantities in server order |

The app uses English labels and British date and number formatting. The left sidebar keeps each icon above its label. The sign-out button clears the local token and returns to the login page. Tables scroll horizontally within the content area on small screens.

The app router composes lazy feature routes. Page types follow the loader return types. The shared client stores the bearer token under `wms.token`, clears it on an authenticated 401 and redirects to login. The login page returns to the requested page afterwards and ignores addresses on other sites. The token's role and expiry only decide what the UI offers. The server enforces permissions. A failed login stays on the form. List requests forward the navigation abort signal and preserve the URL query, including repeated sort keys.

## Where to resume

**Start with phase 2 of the [API plan](API_PLAN.md).** Phase 1 is complete and five of 36 public operations are connected. This branch contains the target backend, `master` at `f80e690`.

1. Build category and product lookups, then warehouse and supplier management. Reuse the selectors in the order form. Keep the seven internal service calls out of the browser.
2. Before implementing receipt actions, verify the target backend's recovery states. An inventory write may have succeeded after a browser timeout. Reload the order before deciding whether to receive, retry or reconcile.

## Verification

Phase 1 passed `npm test`, `npm run build` and `npm run lint`. Browser checks used mocked gateway responses. Live gateway integration and a committed browser test suite remain open.

| Smoke check | Expected result |
| --- | --- |
| Try invalid credentials, then sign in with a valid account | The error stays on the form, then the orders page opens |
| Open a list with filters and repeated sort parameters, then change page | Only the page parameter changes |
| Switch to Lots and test a single row, zero rows and a missing expiry | Counts use the correct singular or plural, the empty message appears and an undated lot reads “No expiry date” |
| Change the password with a wrong current password, then a correct one | The error keeps the input, then the page confirms the change |
| Open `/account/staff/new` as staff, then as an admin | Staff see a permission message, admins see the form |
| Simulate an authenticated 401 and a list 503 separately | A 401 clears the token and opens login, which returns to the same page after sign-in. A 503 leaves the sidebar available for navigation |
| Tab through the sidebar and test at 320, 390 and 1366 pixels | Focus stays visible, long IDs wrap and the table can scroll without widening the page |
| Sign out and revisit a protected URL | The app returns to login |

Run live checks against an isolated environment. The repository's default UAT configuration can recreate tables on startup. Follow the repository's [frontend merge guidance](../README.md) when bringing this branch into `master`.
