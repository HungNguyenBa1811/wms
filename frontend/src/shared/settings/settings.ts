import { useSyncExternalStore } from 'react'
import { readClaims } from '~/shared/token'

const choices = {
  theme: ['dark', 'light', 'system'],
  pageSize: [20, 10, 50],
  density: ['comfortable', 'compact'],
} as const

type Settings = { [Name in keyof typeof choices]: (typeof choices)[Name][number] }

const listeners = new Set<() => void>()
let cached: { saved: string | null; settings: Settings } | undefined

// People may share a computer, so each account has its own settings
const settingsKey = () => `wms.settings.${readClaims().sub}`

export function readSettings() {
  const saved = localStorage.getItem(settingsKey())
  if (!cached || cached.saved !== saved) cached = { saved, settings: parse(saved) }
  return cached.settings
}

export function saveSettings(changes: Partial<Settings>) {
  localStorage.setItem(settingsKey(), JSON.stringify({ ...readSettings(), ...changes }))
  changed()
}

export function resetSettings() {
  localStorage.removeItem(settingsKey())
  changed()
}

export function applySettings() {
  const { theme, density } = readSettings()
  const root = document.documentElement
  const dark = theme === 'system' ? matchMedia('(prefers-color-scheme: dark)').matches : theme === 'dark'
  root.classList.toggle('dark', dark)
  root.dataset.density = density
  // index.html reads this before the first paint, when no account is known yet
  localStorage.setItem('wms.theme', theme)
}

export const useSettings = () => useSyncExternalStore(subscribe, readSettings)

export const isDefault = (settings: Settings) => settingNames.every((name) => settings[name] === choices[name][0])

const settingNames = Object.keys(choices) as (keyof Settings)[]

function parse(saved: string | null) {
  let values: Record<string, unknown> = {}
  try {
    values = JSON.parse(saved ?? '{}') ?? {}
  } catch {
    // An unreadable value counts as no settings
  }
  return Object.fromEntries(
    settingNames.map((name) => [name, choices[name].find((choice) => choice === values[name]) ?? choices[name][0]]),
  ) as Settings
}

function changed() {
  applySettings()
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}
