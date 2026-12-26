import { Button } from '~/shared/ui'

// index.html reads the same key before the first paint
function toggleTheme() {
  const dark = document.documentElement.classList.toggle('dark')
  localStorage.setItem('wms.theme', dark ? 'dark' : 'light')
}

export function ThemeToggle() {
  return (
    <Button
      type="button"
      variant="ghost"
      size="icon"
      className="size-11 cursor-pointer text-lg hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground dark:hover:bg-sidebar-accent/60"
      aria-label="Switch between light and dark theme"
      title="Switch theme"
      onClick={toggleTheme}
    >
      <span className="dark:hidden"><i className="fas fa-moon" aria-hidden /></span>
      <span className="hidden dark:inline"><i className="fas fa-sun" aria-hidden /></span>
    </Button>
  )
}
