import { useState } from 'react'
import { auth } from '../api.js'

export default function LoginPage({ onLogin }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function submit(e) {
    e.preventDefault()
    setLoading(true)
    try {
      onLogin(await auth.login(username, password))
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="page">
      <section className="card login">
        <h2>Panel recepcji – logowanie</h2>
        <p className="muted small">Konta testowe: recepcja / haslo123, manager / haslo123</p>
        {error && <div className="alert error">{error}</div>}
        <form className="guest-form" onSubmit={submit}>
          <label className="field">
            Login
            <input value={username} onChange={(e) => setUsername(e.target.value)} autoComplete="username" required />
          </label>
          <label className="field">
            Hasło
            <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" required />
          </label>
          <div className="form-actions">
            <button className="btn primary" disabled={loading}>{loading ? 'Loguję…' : 'Zaloguj'}</button>
          </div>
        </form>
      </section>
    </div>
  )
}
