import { afterEach, expect, test } from 'vitest'
import { formatDate, formatMoney, formatNumber } from '~/shared/format'
import { en } from './en'
import { setLanguage, t } from './index'
import { vi } from './vi'

afterEach(() => setLanguage('en'))

const texts = (value: unknown, path = ''): [string, string][] =>
  typeof value === 'string'
    ? [[path, value]]
    : Object.entries(value as object).flatMap(([key, child]) => texts(child, `${path}.${key}`))

const variables = (text: string) => (text.match(/{{.+?}}/g) ?? []).sort()

test('a translation uses the same variables as the English text', () => {
  const english = Object.fromEntries(texts(en))
  for (const [path, text] of texts(vi)) expect(variables(text), path).toEqual(variables(english[path]))
})

test('counts follow the plural rules and the number format of the language', () => {
  const counts = () => [0, 1, 1234].map((count) => t('orders.count', { count }))
  expect(counts()).toEqual(['0 orders', '1 order', '1,234 orders'])
  setLanguage('vi')
  expect(counts()).toEqual(['0 đơn', '1 đơn', '1.234 đơn'])
})

test('dates and numbers follow the language', () => {
  const formats = () => [formatDate('2026-12-05'), formatNumber(1234), formatMoney(1234.5)]
  expect(formats()).toEqual(['5 Dec 2026', '1,234', '1,234.50'])
  setLanguage('vi')
  expect(formats()).toEqual(['5 thg 12, 2026', '1.234', '1.234,50'])
})

test('values are shown as typed', () => {
  expect(t('staff.lockUser', { username: '<b>$t(common.cancel)' })).toBe('Lock <b>$t(common.cancel)')
})
