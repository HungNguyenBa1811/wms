import { cn } from 'cn'
import { useId, type ReactNode } from 'react'
import { isDefault, resetSettings, saveSettings, useSettings } from '~/shared/settings'
import { Button, Card, CardContent, CardHeader, CardTitle, SegmentedControl } from '~/shared/ui'

export function SettingsPage() {
  const settings = useSettings()

  return (
    <div className="@container">
      <h1 className="m-0 mb-6 text-2xl font-bold tracking-tight md:mb-8 md:text-[2rem] md:leading-10">Settings</h1>
      <div className="grid max-w-5xl items-start gap-6 @3xl:grid-cols-2">
        <SettingsCard title="Appearance">
          <Setting
            label="Theme"
            help="System follows the theme of your device."
            value={settings.theme}
            options={[
              { value: 'light', label: 'Light' },
              { value: 'dark', label: 'Dark' },
              { value: 'system', label: 'System' },
            ]}
            onChange={(theme) => saveSettings({ theme })}
          />
        </SettingsCard>
        <SettingsCard title="Lists" className="@3xl:col-start-2 @3xl:row-span-2 @3xl:row-start-1">
          <Setting
            label="Rows per page"
            help="This applies to every list that has pages."
            value={settings.pageSize}
            options={([10, 20, 50] as const).map((value) => ({ value, label: String(value) }))}
            onChange={(pageSize) => saveSettings({ pageSize })}
          />
          <Setting
            label="Row height"
            help="Compact rows fit more of the list on the screen."
            value={settings.density}
            options={[
              { value: 'comfortable', label: 'Comfortable' },
              { value: 'compact', label: 'Compact' },
            ]}
            onChange={(density) => saveSettings({ density })}
          />
        </SettingsCard>
        <SettingsCard title="Defaults">
          <p className="m-0 text-muted-foreground">These settings are saved in this browser for your account only.</p>
          <Button
            variant="outline"
            className="h-10 justify-self-start px-4"
            disabled={isDefault(settings)}
            onClick={resetSettings}
          >
            <i className="fas fa-undo" aria-hidden />
            Reset to defaults
          </Button>
        </SettingsCard>
      </div>
    </div>
  )
}

function SettingsCard({ title, className, children }: { title: string; className?: string; children: ReactNode }) {
  return (
    <Card className={cn('[--card-spacing:--spacing(5)]', className)}>
      <CardHeader>
        <CardTitle><h2 className="m-0 text-lg font-semibold">{title}</h2></CardTitle>
      </CardHeader>
      <CardContent className="grid gap-6">{children}</CardContent>
    </Card>
  )
}

interface SettingProps<Value> {
  label: string
  help: string
  value: Value
  options: { value: Value; label: string }[]
  onChange: (value: Value) => void
}

function Setting<Value extends string | number>({ label, help, value, options, onChange }: SettingProps<Value>) {
  const labelId = useId()
  return (
    <div className="grid justify-items-start gap-2">
      <div>
        <h3 id={labelId} className="m-0 text-sm font-medium">{label}</h3>
        <p className="mt-0.5 mb-0 text-muted-foreground">{help}</p>
      </div>
      <SegmentedControl aria-labelledby={labelId} value={value} options={options} onValueChange={onChange} />
    </div>
  )
}
