# Frontend handoff

The branch is `feat/frontend-scaffold`. See [README.md](README.md) for setup and module conventions and [API_PLAN.md](API_PLAN.md) for the complete endpoint inventory.

## Working features

| Browser route | Gateway operation | Behaviour |
| --- | --- | --- |
| `/login` | `POST /api/auth/login` | Shows invalid credentials inline and redirects to orders after success |
| `/purchase-orders` | `GET /api/purchase-orders` | Lists orders, receipt status, line counts, creator, timestamp and receiver |
| `/inventory-lots` | `GET /api/inventory-lots` | Lists lot numbers, products, expiry dates and quantities in server order |

The app uses English labels and British date and number formatting. The left sidebar keeps each icon above its label. The sign-out button clears the local token and returns to the login page. Tables scroll horizontally within the content area on small screens.

The app router composes lazy feature routes. Page types follow the loader return types. The shared client stores the bearer token under `wms.token`, clears it on an authenticated 401 and redirects to login. A failed login stays on the form. List requests forward the navigation abort signal and preserve the URL query, including repeated sort keys.

## Where to resume

**Start with phase 1 of the [API plan](API_PLAN.md).** Three of 36 public operations are connected. The target backend is `master` at `f80e690`. The backend on this feature branch has 34 operations and an older registration policy. Use the target backend for account and receipt recovery work.

1. Extend [the client](src/shared/api/client.ts) to preserve structured validation errors and distinguish an empty success response from malformed JSON. Add tests for 204, 400, 401, 403, 409 and offline requests.
2. Add role-aware navigation and account screens in [auth](src/modules/auth). On the target backend, only admins create staff accounts. Users can change their own passwords. Enforce authorisation on the backend.
3. Build category and product lookups, then warehouse and supplier management. Reuse the selectors in the order form. Keep the seven internal service calls out of the browser.
4. Before implementing receipt actions, verify the target backend's recovery states. An inventory write may have succeeded after a browser timeout. Reload the order before deciding whether to receive, retry or reconcile.

## Verification

The refactor passed `npm run build` and `npm run lint`. Browser checks used mocked gateway responses. Live gateway integration and a committed browser test suite remain open.

| Smoke check | Expected result |
| --- | --- |
| Try invalid credentials, then sign in with a valid account | The error stays on the form, then the orders page opens |
| Open a list with filters and repeated sort parameters, then change page | Only the page parameter changes |
| Switch to Lots and test a single row, zero rows and a missing expiry | Counts use the correct singular or plural, the empty message appears and an undated lot reads “No expiry date” |
| Simulate an authenticated 401 and a list 503 separately | A 401 clears the token and returns to login. A 503 leaves the sidebar available for navigation |
| Tab through the sidebar and test at 320, 390 and 1366 pixels | Focus stays visible, long IDs wrap and the table can scroll without widening the page |
| Sign out and revisit a protected URL | The app returns to login |

Run live checks against an isolated environment. The repository's default UAT configuration can recreate tables on startup. Follow the repository's [frontend merge guidance](../README.md) when bringing this branch into `master`.
