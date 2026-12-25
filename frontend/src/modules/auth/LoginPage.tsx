import { Form, useActionData, useNavigation } from 'react-router'
import { Button, Card, CardContent, CardHeader, CardTitle, Input, Label } from '~/shared/ui'

export function LoginPage() {
  const error = useActionData<string>()
  const submitting = useNavigation().state !== 'idle'

  return (
    <div className="grid min-h-screen place-items-center p-6">
      <Card className="w-full max-w-sm [--card-spacing:--spacing(6)]">
        <CardHeader>
          <CardTitle className="text-xl font-semibold">Sign in to WMS</CardTitle>
        </CardHeader>
        <CardContent>
          <Form method="post" className="grid gap-4">
            <div className="grid gap-2">
              <Label htmlFor="username">Username</Label>
              <Input className="h-11" id="username" name="username" autoComplete="username" required />
            </div>
            <div className="grid gap-2">
              <Label htmlFor="password">Password</Label>
              <Input className="h-11" id="password" name="password" type="password" autoComplete="current-password" required />
            </div>
            {error && (
              <p role="alert" className="text-sm text-destructive">
                {error}
              </p>
            )}
            <Button className="mt-2 h-11" type="submit" disabled={submitting}>
              <i className="fas fa-sign-in-alt" aria-hidden />
              {submitting ? 'Signing in…' : 'Sign in'}
            </Button>
          </Form>
        </CardContent>
      </Card>
    </div>
  )
}
