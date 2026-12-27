import { Radio } from "@base-ui/react/radio"
import { RadioGroup } from "@base-ui/react/radio-group"

interface SegmentedControlProps<Value> {
  "aria-labelledby": string
  value: Value
  options: { value: Value; label: string }[]
  onValueChange: (value: Value) => void
}

function SegmentedControl<Value extends string | number>({ options, ...props }: SegmentedControlProps<Value>) {
  return (
    <RadioGroup {...props} className="inline-flex max-w-full flex-wrap gap-1 rounded-lg border bg-background p-1">
      {options.map(({ value, label }) => (
        <Radio.Root
          key={value}
          value={value}
          className="inline-flex h-9 min-w-12 cursor-pointer items-center justify-center rounded-md px-3 text-sm font-medium text-muted-foreground transition-colors outline-none select-none hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring data-checked:bg-primary data-checked:text-primary-foreground"
        >
          {label}
        </Radio.Root>
      ))}
    </RadioGroup>
  )
}

export { SegmentedControl }
