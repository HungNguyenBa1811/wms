import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { setToken } from '~/shared/token'
import { makeToken, stubStorage } from '~/test/browser'
import { isDefault, readSettings, resetSettings, saveSettings } from './settings'

const root = { classList: { toggle: vi.fn() }, dataset: {} as Record<string, string> }
const defaults = { theme: 'dark', pageSize: 20, density: 'comfortable' }

beforeEach(() => {
  stubStorage()
  setToken(makeToken({ sub: 'an' }))
  vi.stubGlobal('document', { documentElement: root })
  vi.stubGlobal('matchMedia', () => ({ matches: false }))
})
afterEach(() => vi.unstubAllGlobals())

test('each account keeps its own settings', () => {
  saveSettings({ pageSize: 50, density: 'compact' })
  expect(readSettings()).toEqual({ ...defaults, pageSize: 50, density: 'compact' })
  expect(root.dataset.density).toBe('compact')
  setToken(makeToken({ sub: 'binh' }))
  expect(readSettings()).toEqual(defaults)
  setToken(makeToken({ sub: 'an' }))
  resetSettings()
  expect(readSettings()).toEqual(defaults)
  expect(isDefault(readSettings())).toBe(true)
})

test('the system theme follows the device', () => {
  saveSettings({ theme: 'system' })
  expect(root.classList.toggle).toHaveBeenLastCalledWith('dark', false)
  expect(localStorage.getItem('wms.theme')).toBe('system')
})

test.each(['{', 'null', '{"theme":"pink","pageSize":5000}'])('ignores the unknown value %j', (saved) => {
  localStorage.setItem('wms.settings.an', saved)
  expect(readSettings()).toEqual(defaults)
})
