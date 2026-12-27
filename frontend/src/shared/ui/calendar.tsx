import { cn } from "cn"
import { useEffect, useRef, type ComponentProps } from "react"
import { DayPicker, getDefaultClassNames, type DayButton } from "react-day-picker"
import { enGB } from "react-day-picker/locale/en-GB"
import { vi } from "react-day-picker/locale/vi"
import { getLanguage, useTranslation } from "~/shared/i18n"
import { Button } from "./button"
import { buttonVariants } from "./button-variants"

const locales = { en: enGB, vi }
const chevrons = { left: "fa-chevron-left", right: "fa-chevron-right", up: "fa-chevron-up", down: "fa-chevron-down" }

function Calendar({ className, classNames, components, ...props }: ComponentProps<typeof DayPicker>) {
  useTranslation()
  const defaults = getDefaultClassNames()
  const arrow = cn(buttonVariants({ variant: "ghost" }), "z-10 size-(--cell-size) p-0 aria-disabled:opacity-50")

  return (
    <DayPicker
      showOutsideDays
      locale={locales[getLanguage()]}
      className={cn("[--cell-radius:var(--radius-md)] [--cell-size:--spacing(9)]", className)}
      classNames={{
        root: cn("w-fit", defaults.root),
        months: cn("relative", defaults.months),
        month: cn("flex w-full flex-col gap-3", defaults.month),
        nav: cn("absolute inset-x-0 top-0 flex justify-between", defaults.nav),
        button_previous: cn(arrow, defaults.button_previous),
        button_next: cn(arrow, defaults.button_next),
        month_caption: cn("flex h-(--cell-size) items-center justify-center px-(--cell-size)", defaults.month_caption),
        dropdowns: cn("flex items-center justify-center gap-1 font-medium", defaults.dropdowns),
        dropdown_root: cn(
          "relative rounded-(--cell-radius) px-2 py-1 hover:bg-muted has-focus-visible:outline-2 has-focus-visible:outline-ring",
          defaults.dropdown_root
        ),
        dropdown: cn("absolute inset-0 w-full cursor-pointer bg-popover opacity-0", defaults.dropdown),
        caption_label: cn("flex items-center gap-1.5 text-sm font-medium", defaults.caption_label),
        month_grid: cn("w-full border-collapse", defaults.month_grid),
        weekdays: cn("flex", defaults.weekdays),
        weekday: cn("w-(--cell-size) text-xs font-normal text-muted-foreground", defaults.weekday),
        week: cn("mt-1 flex", defaults.week),
        day: cn("size-(--cell-size) p-0 text-center", defaults.day),
        range_start: cn("rounded-l-(--cell-radius) bg-muted", defaults.range_start),
        range_middle: cn("bg-muted", defaults.range_middle),
        range_end: cn("rounded-r-(--cell-radius) bg-muted", defaults.range_end),
        today: cn("font-bold underline underline-offset-4", defaults.today),
        outside: cn("text-muted-foreground", defaults.outside),
        disabled: cn("opacity-50", defaults.disabled),
        hidden: cn("invisible", defaults.hidden),
        ...classNames,
      }}
      components={{
        Chevron: ({ orientation = "down" }) => <i className={`fas ${chevrons[orientation]} text-xs`} aria-hidden />,
        DayButton: CalendarDayButton,
        ...components,
      }}
      {...props}
    />
  )
}

function CalendarDayButton({ className, day: _day, modifiers, ...props }: ComponentProps<typeof DayButton>) {
  const ref = useRef<HTMLButtonElement>(null)
  useEffect(() => {
    if (modifiers.focused) ref.current?.focus()
  }, [modifiers.focused])

  return (
    <Button
      ref={ref}
      variant="ghost"
      data-range-end={modifiers.range_start || modifiers.range_end || undefined}
      className={cn(
        "size-(--cell-size) rounded-(--cell-radius) p-0 font-[inherit] data-range-end:bg-primary data-range-end:text-primary-foreground",
        className
      )}
      {...props}
    />
  )
}

export { Calendar }
