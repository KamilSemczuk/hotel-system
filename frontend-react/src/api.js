// Wszystkie wywołania backendu (Spring Boot) w jednym miejscu.
// Adresy są względne (/api/...), więc działają i w dev (proxy Vite), i w Dockerze (proxy nginx).

// Dane logowania HTTP Basic – trzymane w sessionStorage, więc znikają po zamknięciu karty
const AUTH_KEY = 'auth'
let authHeader = sessionStorage.getItem(AUTH_KEY)

async function request(path, options = {}) {
  const headers = { 'Content-Type': 'application/json' }
  if (authHeader) headers.Authorization = authHeader

  const res = await fetch(`/api${path}`, { headers, ...options })

  const text = await res.text()
  const data = text ? JSON.parse(text) : null

  if (!res.ok) {
    const error = new Error(data?.error ?? `Błąd serwera (${res.status})`)
    error.status = res.status
    error.fields = data?.fields
    throw error
  }
  return data
}

export const auth = {
  // Sprawdza login i hasło przez GET /api/me; przy błędzie nic nie zapamiętuje
  async login(username, password) {
    authHeader = 'Basic ' + btoa(`${username}:${password}`)
    try {
      const user = await request('/me')
      sessionStorage.setItem(AUTH_KEY, authHeader)
      return user
    } catch (err) {
      authHeader = null
      throw err.status === 401 ? new Error('Nieprawidłowy login lub hasło') : err
    }
  },

  // Przywraca zalogowanego użytkownika po odświeżeniu strony (null = niezalogowany)
  async current() {
    if (!authHeader) return null
    try {
      return await request('/me')
    } catch {
      this.logout()
      return null
    }
  },

  logout() {
    authHeader = null
    sessionStorage.removeItem(AUTH_KEY)
  },
}

export const api = {
  getRooms: () => request('/rooms'),
  getAvailableRooms: (from, to) => request(`/rooms/available?from=${from}&to=${to}`),

  getReservations: () => request('/reservations'),
  createReservation: (body) =>
    request('/reservations', { method: 'POST', body: JSON.stringify(body) }),
  cancelReservation: (id) => request(`/reservations/${id}/cancel`, { method: 'PATCH' }),
  checkIn: (id) => request(`/reservations/${id}/check-in`, { method: 'PATCH' }),
  checkOut: (id) => request(`/reservations/${id}/check-out`, { method: 'PATCH' }),

  getDailyReport: (date) => request(`/admin/reports/daily?date=${date}`),
}
