import { beforeEach, expect, test } from 'vitest'
import { setToken } from '~/shared/token'
import { makeToken, stubStorage } from '~/test/browser'
import { findCurrent, getSections } from './navigation'

beforeEach(stubStorage)

const childrenOf = (label: string) => getSections().find((section) => section.label === label)!.children!

test.each([
  ['Orders', '/purchase-orders', '', 'All'],
  ['Orders', '/purchase-orders', '?status=PENDING&page=2', 'Pending'],
  ['Orders', '/purchase-orders/o1', '?status=RECEIVED', 'Received'],
  ['Lots', '/inventory-lots', '?expiryBefore=1999-01-01', 'All'],
  ['Catalog', '/catalog/suppliers/s1/edit', '', 'Suppliers'],
  ['Reports', '/reports/inbound', '?from=2026-12-01', 'Inbound trend'],
  ['Account', '/catalog/products', '', undefined],
])('in %s, %s%s belongs to %s', (section, pathname, search, label) => {
  expect(findCurrent(childrenOf(section), { pathname, search })?.label).toBe(label)
})

test('only admins see the link that creates staff accounts', () => {
  setToken(makeToken({ role: 'WAREHOUSE_STAFF' }))
  expect(childrenOf('Account').map(({ label }) => label)).toEqual(['Change password'])
  setToken(makeToken({ role: 'ADMIN' }))
  expect(childrenOf('Account').map(({ label }) => label)).toEqual(['Change password', 'Staff accounts'])
})
