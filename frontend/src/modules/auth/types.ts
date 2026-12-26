export interface Session {
  username: string
  role: 'ADMIN' | 'STAFF'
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
