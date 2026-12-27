const MAX_PASSWORD_BYTES = 72

export function checkUsername(value: string) {
  if (!value.trim()) return 'Username is required'
  if (value.length < 3 || value.length > 50) return 'Username must be 3-50 characters'
  if (!/^[a-zA-Z0-9._-]+$/.test(value)) return "Username may only contain letters, digits, '.', '_' and '-'"
}

export function checkEmail(value: string) {
  if (!value.trim()) return 'Email is required'
  if (value.length > 255) return 'Email must be at most 255 characters'
  if (!/^[^\s@]+@[^\s@]+$/.test(value)) return 'Email is invalid'
}

export function checkNewPassword(value: string) {
  if (!value.trim()) return 'Password is required'
  if (value.length < 8) return 'Password must be at least 8 characters'
  if (new TextEncoder().encode(value).length > MAX_PASSWORD_BYTES)
    return 'Password is too long, so use at most 72 characters or fewer if some are accented'
}

export function checkConfirmation(password: string, confirmation: string) {
  if (password !== confirmation) return 'Passwords do not match'
}
