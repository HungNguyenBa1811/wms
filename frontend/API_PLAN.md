# WMS frontend API integration plan

Target the **45 public operations** exposed through the gateway. The frontend calls all of them. Write every UI text in English and Vietnamese, with English as the default, and retain the charcoal theme and the two-mode sidebar.

## Backend baseline

The frontend and the target backend are both on `master`. A backend older than `f80e690` exposes 34 operations and differs in availability and permissions.

| Area | Older backend | Target on master |
| --- | --- | --- |
| Account creation | Public registration | Only admins can create staff accounts |
| Password | No change endpoint | Authenticated users can change their own password |
| Receiving | Manual retry | Asynchronous receiving, manual retry, manager or admin reconciliation and `receiptOverdue` |
| Lot numbers | Older handling | Server trims and uppercases lot numbers |

Use the [gateway routes](../api-gateway/src/main/resources/application.yaml), service controllers, request and response DTOs, security rules and service tests at the target revision as the contract. Compare the [Postman collection](../postman/wms.postman_collection.json) and [receipt flow](../docs/receive-po.md) at that same revision before running scenarios. Relative links open the current checkout.

## Delivery order

Each row is a reviewable milestone. Counts track distinct HTTP method and path pairs. The last column counts operations that already have UI wiring, even when their screens still need work.

| Phase | Deliverable | Depends on | Operations | Wired today |
| --- | --- | --- | ---: | ---: |
| 1 | Shared API client, sign-in, password and staff accounts | Target backend | 6 | 6 |
| 2 | Categories, products, warehouses and suppliers | 1 | 20 | 20 |
| 3 | Purchase order search, detail, creation and line items | 2 | 4 | 4 |
| 4 | Stock balances, lots and movement history | 1 and lookup controls from 2 | 5 | 5 |
| 5 | Receive, retry and reconcile orders | 3 and 4 | 3 | 3 |
| 6 | Reports and the movement export | 4 and a received order for verification | 7 | 7 |
| **Total** | | | **45** | **45** |

Keep the sidebar short. Use **Dashboard**, **Orders**, **Lots**, **Catalog**, **Reports** and **Account**, with related pages on the second level of each section. Keep the existing URLs for purchase orders and lots. Keep **Change password**, **Settings** and **Sign out** in the account menu of the topbar. Preserve list filters and page numbers when opening a detail page and returning.

## 1. Session and shared request handling

| Gateway operation | Access | UI and result |
| --- | --- | --- |
| `POST /api/auth/login` | Public | Wired. Submit username and password, store the returned access token and return to the requested page. |
| `PUT /api/auth/password` | Signed in | Wired. Account → Change password. Send currentPassword and newPassword. Handle 204 and an incorrect current password. |
| `POST /api/auth/register` | Admin | Wired. Account → Staff accounts. Send username, email, password and a non-admin role. Show the created user on 201 and preserve the admin session. |
| `GET /api/auth/staff` | Admin | Wired. Paginated non-admin accounts with their locked state. Filter with `?role=`. |
| `PUT /api/auth/staff/{id}/role` | Admin | Send `role` with MANAGER, PURCHASING_STAFF or WAREHOUSE_STAFF. Existing JWTs retain their previous role until expiry. |
| `PUT /api/auth/staff/{id}/lock` | Admin | Wired. Send locked. An existing token stays valid until it expires. |
| `PUT /api/auth/staff/{id}/password` | Admin | Wired. Send newPassword. Handle 204. |

- Extend the [shared API client](src/shared/api/client.ts) with typed errors containing HTTP status, message, detail, code and data. Handle empty 204 responses, malformed gateway responses and offline failures. Keep forwarding the router's abort signal to reads. Never automatically replay writes after an uncertain response.
- Define loaders and actions in [feature modules](src/modules) and compose their routes in the [app router](src/app/router.tsx). Use the Vite proxy and the existing page envelope with content, page, size, totalElements and totalPages. Keep zero-based page, size, repeated sort keys and filters in the URL. Reset page to zero when filters change. The backend defaults to 20 rows.
- Read the token's role and expiry for navigation. Enforce permissions on the server. Redirect expired sessions on 401, keep invalid login feedback on the sign-in page and show a permission message on 403. Clear session-specific data on sign-out. There is no refresh or logout operation in this contract, and only staff accounts can be listed.
- Validate account names against the server's 3–50 character rule and allowed letters, digits, dots, underscores and hyphens. Require a valid email and a password of at least 8 characters and at most 72 UTF-8 bytes for new credentials. Handle duplicate names and emails on 409.

**Acceptance.** Staff cannot open an admin action by entering its URL. An admin can register a staff member without switching accounts. A changed password works on a fresh sign-in. Failed writes keep editable input visible.

## 2. Master data

All 20 operations are wired. All four roles can list and view records. Admins and managers can create, edit or soft-delete them. Purchasing staff can also create and edit suppliers. Build categories first because products reference them. Use the same list, detail, edit and delete conventions for all four resources.

| Resource | Browse and inspect | Create, edit and delete |
| --- | --- | --- |
| Categories | `GET /api/categories` · `GET /api/categories/{id}` | `POST /api/categories` · `PUT /api/categories/{id}` · `DELETE /api/categories/{id}` |
| Products | `GET /api/products` · `GET /api/products/{id}` | `POST /api/products` · `PUT /api/products/{id}` · `DELETE /api/products/{id}` |
| Warehouses | `GET /api/warehouses` · `GET /api/warehouses/{id}` | `POST /api/warehouses` · `PUT /api/warehouses/{id}` · `DELETE /api/warehouses/{id}` |
| Suppliers | `GET /api/suppliers` · `GET /api/suppliers/{id}` | `POST /api/suppliers` · `PUT /api/suppliers/{id}` · `DELETE /api/suppliers/{id}` |

| Resource | Search parameters | Form fields and rules |
| --- | --- | --- |
| Categories | search, name, description | Require name. Description is optional. |
| Products | search, name, productCode, categoryId, priceFrom, priceTo | Require productCode, name, categoryId and a positive price. Allow description. Limit price to 13 integer digits and two decimal places. |
| Warehouses | search, warehouseCode, name, location | All three fields are required on creation. |
| Suppliers | search, name, phone, email, address | Require name. Validate optional email and phone with 8–15 digits and an optional leading plus. |

The lists and selectors use `search`, which matches the start of a code or part of a name. The other text and price parameters have no control in the UI.

Use searchable, paginated selectors that display names and codes while sending IDs. Reuse loaded records across rows. Avoid fetching every page or issuing a lookup for each cell. Refresh affected lists and selectors after mutations. Handle 200 for create and edit, 204 for delete and 409 for duplicates or references that block deletion.

**Acceptance.** An admin can create all four records, edit them, delete an unused record and see why an in-use record cannot be deleted. Warehouse staff can browse the same data without write controls.

## 3. Purchase orders

Only admins, managers and purchasing staff can create orders and add items. All roles can read orders.

| Gateway operation | UI and result |
| --- | --- |
| `GET /api/purchase-orders` | Wired. Filters by status, supplierId, warehouseId, from and to, where the dates refer to creation, and sorts by oldest or newest first. Links to details. |
| `GET /api/purchase-orders/{id}` | Wired. Shows supplier, warehouse, items, quantities, costs, creator, receipt state and receiver when available. |
| `POST /api/purchase-orders` | Wired. Creates an order from supplierId, warehouseId and a non-empty items array, then opens it. |
| `POST /api/purchase-orders/{id}/items` | Wired. Adds a single product to a pending order, then opens the order. |

Each item carries productId, a positive integer quantity and a non-negative unitCost with at most 13 integer digits and two decimal places. Reject duplicate products. Map indexed validation details to the affected row. The API has no edit-line, remove-line or cancel operation.

**Acceptance.** Create a multi-line order, add a distinct product and reopen it from a filtered list. Test stale references, a duplicate product and a concurrent state change. On a state conflict, reload the order before offering another action.

## 4. Stock and traceability

| Gateway operation | Filters | UI and result |
| --- | --- | --- |
| `GET /api/inventory` | warehouseId, productId | Wired in Reports → Stock by product. A row opens the matching lots, which link to their movements. |
| `GET /api/inventory-lots` | warehouseId, productId, lotNumber, expiryBefore | Wired, with all filters. Preserve server ordering by earliest expiry, with undated lots last. |
| `GET /api/inventory-lots/{id}` | Path ID | Wired. Shows the lot, its product and warehouse, and its movements. |
| `GET /api/stock-movements` | warehouseId, productId, lotId, movementType, from, to | Wired in Reports → Stock movements, the lot detail and the dashboard. |
| `GET /api/stock-movements/{id}` | Path ID | Wired. Opens from the movement list, the lot detail and the dashboard. |

Keep calendar dates as YYYY-MM-DD in requests. The expiry cutoff is exclusive. Use the server's page order across identical expiry dates. Display a readable fallback ID for unavailable historical references.

**Acceptance.** Navigate from a balance to its lots and movements without losing filters. Verify adjacent pages with tied expiry dates, undated lots, an empty result and a long ID on a narrow screen.

## 5. Receipt and recovery

| Gateway operation | Access | Request |
| --- | --- | --- |
| `POST /api/purchase-orders/{id}/receive` | Warehouse staff, manager or admin | Wired. Send items with productId, lotNumber and optional expiryDate for every order line exactly once. Answers 202 with the order in RECEIVING. |
| `POST /api/purchase-orders/{id}/receive/retry` | Original receiver with receiving access | Wired. No body. Resend the stored receipt once it is overdue. Answers 202. |
| `POST /api/purchase-orders/{id}/receive/reconcile` | Manager or admin | Wired. No body. Check an overdue receipt against inventory. |

Use the order detail response as the source of truth. Include receiptOverdue and lastError in the target type. After a timeout, unexpected response or conflict, reload the detail before allowing another submission. If the read fails, the error page replaces the form and **Try again** checks the state, so no write is possible until the outcome is known.

| Server state | Available actions |
| --- | --- |
| PENDING | Add a product or receive the complete order. Require a nonblank lot number of at most 100 characters. Reject past expiry dates. Quantities and the receiver come from the server. After a rejected receipt, show lastError and allow a correction. |
| RECEIVING | Lock line and lot edits. Say that inventory has not answered yet. Refresh while the page is visible and stop on a terminal state. Explain that only the original receiver can retry. The pending receiver ID is absent from the response, so handle the server's 409 if another user tries. |
| RECEIVING with receiptOverdue | Offer sending again and manager or admin reconciliation. Explain that reconciling can confirm the receipt or reopen the order. |
| RECEIVED | Show receivedBy and receivedAt. Disable receipt actions and refresh balances, lots and movements. |

**Acceptance.** Test normal receiving, double clicks, a lost response after inventory has posted, a lot expiry conflict, another user's retry, automatic recovery and both reconciliation outcomes. Verify one stock increase per order. If a late delivery is suspected after reopening, check movements before submitting different lots.

## 6. Reports

| Gateway operation | Access | UI and result |
| --- | --- | --- |
| `GET /api/reports/daily-inbound` | Signed in | Wired. Filter by from, to, warehouseId and productId. Show paginated reportDate, warehouse, product, totalQuantity and movementCount. |
| `POST /api/reports/daily-inbound` | Manager or admin | Wired. Send date as a required query parameter for today or earlier. The result is an array. Open the report of that day after generation. |
| `GET /api/reports/inbound` | Signed in | Wired. from and to are required and cover at most 366 days. groupBy is DAY, WAREHOUSE or PRODUCT. |
| `GET /api/reports/stock-summary` | Signed in | Wired. Optional productId. |
| `GET /api/reports/expiry` | Signed in | Wired. Optional warehouseId. Always returns six groups. |
| `GET /api/purchase-orders/reports/suppliers` | Signed in | Wired. from and to are required and cover at most 366 days. |
| `GET /api/stock-movements/export` | Signed in | Wired. Same filters as the movement list. Returns CSV, or 400 above 10,000 rows. |

**Acceptance.** Generate a report for a date with a known receipt and verify totals against inbound movements. Repeat generation to check that totals do not double. Test empty dates, future dates and staff access.

## Verification and release

- [ ] Add request tests for every operation above, covering method, URL, permissions, payload and response shape. Include 400 field errors, 401, 403, 404, 409, 5xx, network failures and 204 responses.
- [ ] Run browser flows for all four roles with mocked failures, then repeat successful workflows against the gateway with isolated test data. Verify keyboard navigation, phone widths, long identifiers, and labels, dates and counts in both languages.
- [x] Run `npm run build` and `npm run lint` in `frontend/`. Record the backend revision and test evidence for each milestone.
- [x] Recheck the operation inventory against the merged controllers. Keep all seven internal operations server-side. They cover product validation, product usage and stock checks, warehouse activity and usage checks, receipt posting and receipt status. The browser must never send the internal receipt key.
