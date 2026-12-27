import type { ComponentProps } from 'react'
import { Button, Tooltip, TooltipContent, TooltipTrigger } from '~/shared/ui'

/** An icon button whose label shows as a tooltip */
export function TopbarButton({ label, ...props }: Omit<ComponentProps<typeof Button>, 'className'> & { label: string }) {
  return (
    <Tooltip>
      <TooltipTrigger
        render={
          <Button
            type="button"
            variant="ghost"
            size="icon"
            aria-label={label}
            className="size-11 shrink-0 cursor-pointer text-lg hover:bg-sidebar-accent/60 hover:text-sidebar-accent-foreground aria-expanded:bg-sidebar-accent/60 dark:hover:bg-sidebar-accent/60"
            {...props}
          />
        }
      />
      <TooltipContent>{label}</TooltipContent>
    </Tooltip>
  )
}
