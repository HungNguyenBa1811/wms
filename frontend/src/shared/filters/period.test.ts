import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { periodLabel, presets } from './period'

beforeEach(() => vi.useFakeTimers({ toFake: ['Date'], now: new Date(2027, 0, 31, 9) }))
afterEach(() => vi.useRealTimers())

test('presets count back from today and cross into the previous year', () => {
  expect(Object.fromEntries(presets().map(({ label, from, to }) => [label, `${from} ${to}`]))).toEqual({
    Today: '2027-01-31 2027-01-31',
    Yesterday: '2027-01-30 2027-01-30',
    'Last 7 days': '2027-01-25 2027-01-31',
    'Last 30 days': '2027-01-02 2027-01-31',
    'This month': '2027-01-01 2027-01-31',
    'Last month': '2026-12-01 2026-12-31',
  })
})

test.each([
  ['2027-01-25', '2027-01-31', 'Last 7 days'],
  ['2026-12-05', '2026-12-05', '5 Dec 2026'],
  ['2026-12-05', '2026-12-09', '5 Dec 2026 to 9 Dec 2026'],
  ['2026-12-05', '', 'From 5 Dec 2026'],
  ['', '2026-12-05', 'Until 5 Dec 2026'],
])('%j to %j reads %s', (from, to, label) => {
  expect(periodLabel({ from, to })).toBe(label)
})
