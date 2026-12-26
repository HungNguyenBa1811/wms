export interface Session {
  username: string
  role: 'ADMIN' | 'STAFF'
}

export interface User {
  id: string
  username: string
  email: string
  role: Session['role']
  createdAt: string
}
