import { fieldFailure, toFormFailure, type FormFailure } from '~/shared/forms'

export type LineField = 'productId' | 'quantity' | 'unitCost' | 'lotNumber' | 'expiryDate'

export interface Line {
  key: string
  valueOf: (field: LineField) => string
}

/** The key stays with a line while others are added or removed, unlike its position */
export const lineField = (key: string, field: string) => `items[${key}].${field}`

/** Reads the lines of a form, each marked by a hidden input named "line" */
export const readLines = (form: FormData): Line[] =>
  form.getAll('line').map(String).map((key) => ({
    key,
    valueOf: (field) => String(form.get(lineField(key, field)) ?? '').trim(),
  }))

/** Moves server errors from the position of a line to its key */
export function toLinesFailure(error: unknown, lines: Line[], unknownOutcomeHint: string): FormFailure {
  const { message, fields } = toFormFailure(error, unknownOutcomeHint)
  const named = Object.entries(fields).map(([name, reason]) => {
    const [, position, field] = /^items\[(\d+)\]\.(\w+)$/.exec(name) ?? []
    const line = lines[Number(position)]
    return [line ? lineField(line.key, field) : name, reason]
  })
  return { message: fields.items ?? message, fields: Object.fromEntries(named) }
}

export function checkLines(lines: Line[], check: (line: Line) => Partial<Record<LineField, string>>) {
  return fieldFailure(
    Object.fromEntries(
      lines.flatMap((line) =>
        Object.entries(check(line)).map(([field, reason]) => [lineField(line.key, field), reason]),
      ),
    ),
  )
}
