import { Link, type LinkProps } from 'react-router'

export function TextLink(props: LinkProps) {
  return <Link className="underline underline-offset-4 focus-visible:outline-2 focus-visible:outline-ring" {...props} />
}
