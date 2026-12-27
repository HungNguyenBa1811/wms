import { Combobox as ComboboxPrimitive } from "@base-ui/react/combobox"
import { cn } from "cn"
import { useTranslation } from "~/shared/i18n"
import { Input } from "./input"

const iconButton =
  "grid size-8 place-items-center rounded-md text-muted-foreground hover:text-foreground focus-visible:outline-2 focus-visible:outline-ring"

const Combobox = ComboboxPrimitive.Root

function ComboboxInput({ className, ...props }: ComboboxPrimitive.Input.Props) {
  const { t } = useTranslation()
  return (
    <ComboboxPrimitive.InputGroup data-slot="combobox-input-group" className="relative">
      <ComboboxPrimitive.Input render={<Input />} className={cn("pr-19", className)} {...props} />
      <div className="absolute inset-y-0 right-1 flex items-center">
        <ComboboxPrimitive.Clear aria-label={t("common.clearSelection")} className={iconButton}>
          <i className="fas fa-times" aria-hidden />
        </ComboboxPrimitive.Clear>
        <ComboboxPrimitive.Trigger aria-label={t("common.showOptions")} className={iconButton}>
          <i className="fas fa-chevron-down text-xs" aria-hidden />
        </ComboboxPrimitive.Trigger>
      </div>
    </ComboboxPrimitive.InputGroup>
  )
}

function ComboboxContent({ className, ...props }: ComboboxPrimitive.Popup.Props) {
  return (
    <ComboboxPrimitive.Portal>
      <ComboboxPrimitive.Positioner sideOffset={6} align="start" className="isolate z-50">
        <ComboboxPrimitive.Popup
          data-slot="combobox-content"
          className={cn(
            "w-(--anchor-width) max-w-(--available-width) overflow-hidden rounded-lg bg-popover text-popover-foreground shadow-md ring-1 ring-foreground/10",
            className
          )}
          {...props}
        />
      </ComboboxPrimitive.Positioner>
    </ComboboxPrimitive.Portal>
  )
}

function ComboboxList({ className, ...props }: ComboboxPrimitive.List.Props) {
  return (
    <ComboboxPrimitive.List
      data-slot="combobox-list"
      className={cn(
        "max-h-[min(18rem,calc(var(--available-height)-2.5rem))] scroll-py-1 overflow-y-auto overscroll-contain p-1 data-empty:p-0",
        className
      )}
      {...props}
    />
  )
}

function ComboboxItem({ className, children, ...props }: ComboboxPrimitive.Item.Props) {
  return (
    <ComboboxPrimitive.Item
      data-slot="combobox-item"
      className={cn(
        "relative flex min-h-9 cursor-default items-center rounded-md py-1.5 pr-8 pl-2 text-sm wrap-anywhere outline-hidden select-none data-highlighted:bg-accent data-highlighted:text-accent-foreground",
        className
      )}
      {...props}
    >
      {children}
      <ComboboxPrimitive.ItemIndicator className="absolute right-2">
        <i className="fas fa-check text-xs" aria-hidden />
      </ComboboxPrimitive.ItemIndicator>
    </ComboboxPrimitive.Item>
  )
}

function ComboboxStatus({ className, ...props }: ComboboxPrimitive.Status.Props) {
  return (
    <ComboboxPrimitive.Status
      data-slot="combobox-status"
      className={cn("px-3 py-2 text-sm text-muted-foreground empty:hidden", className)}
      {...props}
    />
  )
}

export { Combobox, ComboboxContent, ComboboxInput, ComboboxItem, ComboboxList, ComboboxStatus }
