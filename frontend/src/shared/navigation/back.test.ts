import { expect, test } from 'vitest'
import { readBack, withoutBack } from './back'

const read = (to: string) => readBack(`?${new URLSearchParams({ page: '2', back: to })}`)

test('names the page that opened a record and keeps its own way back', () => {
  const order = '/purchase-orders/o1?status=PENDING&back=%2Fdashboard'
  expect(read(order)).toEqual({ to: order, label: 'purchase order' })
  expect(readBack(order.slice(order.indexOf('?')))).toEqual({ to: '/dashboard', label: 'dashboard' })
  expect(read('/account')?.label).toBe('previous page')
})

test.each(['https://evil.test', '//evil.test', '/\\evil.test', 'javascript:alert(1)', ''])('ignores %j', (to) => {
  expect(read(to)).toBeUndefined()
})

test('leaves the other parameters alone', () => {
  expect(readBack('?page=2')).toBeUndefined()
  expect(withoutBack('?name=To&back=/dashboard')).toBe('?name=To')
  expect(withoutBack('?back=/dashboard')).toBe('')
})
