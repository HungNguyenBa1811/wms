export const staffRoles = ['WAREHOUSE_STAFF', 'PURCHASING_STAFF', 'MANAGER'] as const
export type Role = 'ADMIN' | (typeof staffRoles)[number]

export interface Session {
  username: string
  role: Role
  expiresAt: string
}

export interface User {
  id: string
  username: string
  email: string
  role: Session['role']
  locked: boolean
  createdAt: string
}
