import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import { en } from './en'
import { vi } from './vi'

const locales = { en: 'en-GB', vi: 'vi-VN' }

export type Language = keyof typeof locales

i18n.use(initReactI18next).init({
  resources: { en: { translation: en }, vi: { translation: vi } },
  // index.html sets it from the last visit, and tests have no document
  lng: globalThis.document?.documentElement.lang || 'en',
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
})

export const getLanguage = () => i18n.language as Language

/** Locale for dates and numbers */
export const getLocale = () => locales[getLanguage()]

export function setLanguage(language: Language) {
  if (language !== getLanguage()) i18n.changeLanguage(language)
}
