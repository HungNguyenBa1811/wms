import type { VariantProps } from "class-variance-authority"
import { cn } from "cn"
import { Link, type LinkProps } from "react-router"
import { buttonVariants } from "./button-variants"

function LinkButton({ className, variant, size, ...props }: LinkProps & VariantProps<typeof buttonVariants>) {
  return <Link data-slot="button" className={cn(buttonVariants({ variant, size }), className)} {...props} />
}

export { LinkButton }
