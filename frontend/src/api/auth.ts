import { http, toApiError } from './http'

export interface CurrentUser {
  id: string
  email: string
  handle: string
  displayName: string
  bio: string
  profilePublic: boolean
}

export interface SessionInfo {
  authenticated: boolean
  user: CurrentUser | null
}

export interface RegisterInput {
  email: string
  handle: string
  displayName: string
  password: string
}

export interface LoginInput {
  email: string
  password: string
}

async function call<T>(request: Promise<{ data: T }>): Promise<T> {
  try {
    return (await request).data
  } catch (error) {
    throw toApiError(error)
  }
}

export const authApi = {
  /** Who is signed in. Also makes the backend issue the CSRF cookie. */
  getSession: () => call(http.get<SessionInfo>('/auth/session')),
  register: (input: RegisterInput) => call(http.post<SessionInfo>('/auth/register', input)),
  login: (input: LoginInput) => call(http.post<SessionInfo>('/auth/login', input)),
  logout: () => call(http.post<void>('/auth/logout'))
}
