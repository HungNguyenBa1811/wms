import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { t } from '~/shared/i18n'
import { setToken } from '~/shared/token'
import { makeToken, stubRoot, stubStorage } from '~/test/browser'
import { isDefault, readSettings, resetSettings, saveSettings } from './settings'

let root: ReturnType<typeof stubRoot>
const defaults = { language: 'en', theme: 'dark', pageSize: 20, density: 'comfortable' }

beforeEach(() => {
  stubStorage()
  setToken(makeToken({ sub: 'an' }))
  root = stubRoot()
  vi.stubGlobal('matchMedia', () => ({ matches: false }))
})
afterEach(() => {
  resetSettings()
  vi.unstubAllGlobals()
})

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

test('the language changes at once and is remembered for the login page', () => {
  saveSettings({ language: 'vi' })
  expect(t('auth.signIn')).toBe('Đăng nhập')
  expect(root.lang).toBe('vi')
  expect(localStorage.getItem('wms.language')).toBe('vi')
  resetSettings()
  expect(t('auth.signIn')).toBe('Sign in')
})

test('the system theme follows the device', () => {
  saveSettings({ theme: 'system' })
  expect(root.classList.toggle).toHaveBeenLastCalledWith('dark', false)
  expect(localStorage.getItem('wms.theme')).toBe('system')
})

test.each(['{', 'null', '{"theme":"pink","pageSize":5000,"language":"fr"}'])('ignores the unknown value %j', (saved) => {
  localStorage.setItem('wms.settings.an', saved)
  expect(readSettings()).toEqual(defaults)
})
