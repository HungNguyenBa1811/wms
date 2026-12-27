import { expect, test } from 'vitest'
import { describeError } from './errors'

test.each([
  [undefined, 'Something went wrong on this page', true],
  [0, 'Cannot reach the server', true],
  [400, 'This address is not valid', undefined],
  [403, 'You do not have permission to open this page', undefined],
  [404, 'Page not found', undefined],
  [418, 'The request was not accepted', undefined],
  [500, 'Something went wrong on the server', true],
  [503, 'A service is not responding', true],
  [599, 'Something went wrong on the server', true],
])('status %s reads "%s"', (status, title, retry) => {
  expect(describeError(status)).toMatchObject({ title })
  expect(describeError(status).retry).toBe(retry)
})
