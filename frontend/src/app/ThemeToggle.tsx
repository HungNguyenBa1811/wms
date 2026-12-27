import { saveSettings } from '~/shared/settings'
import { TopbarButton } from './TopbarButton'

function toggleTheme() {
  saveSettings({ theme: document.documentElement.classList.contains('dark') ? 'light' : 'dark' })
}

export function ThemeToggle() {
  return (
    <TopbarButton label="Switch theme" onClick={toggleTheme}>
      <span className="dark:hidden"><i className="fas fa-moon" aria-hidden /></span>
      <span className="hidden dark:inline"><i className="fas fa-sun" aria-hidden /></span>
    </TopbarButton>
  )
}
