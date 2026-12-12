import { useEffect, useState } from 'react'
import { auth } from './api.js'
import GuestPage from './pages/GuestPage.jsx'
import AdminPage from './pages/AdminPage.jsx'
import LoginPage from './pages/LoginPage.jsx'

export default function App() {
  const [view, setView] = useState('guest')
  const [user, setUser] = useState(null)

  // Po odświeżeniu strony przywracamy zalogowanego pracownika
  useEffect(() => {
    auth.current().then(setUser)
  }, [])

  function logout() {
    auth.logout()
    setUser(null)
  }

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="brand-mark">H</span>
          <span>Hotel Panorama</span>
        </div>
        <nav className="nav">
          <button
            className={view === 'guest' ? 'nav-link active' : 'nav-link'}
            onClick={() => setView('guest')}
          >
            Rezerwacja
          </button>
          <button
            className={view === 'admin' ? 'nav-link active' : 'nav-link'}
            onClick={() => setView('admin')}
          >
            Panel recepcji
          </button>
          {user && (
            <button className="nav-link" onClick={logout} title={`Zalogowany: ${user.username}`}>
              Wyloguj ({user.username})
            </button>
          )}
        </nav>
      </header>

      <main className="content">
        {view === 'guest' && <GuestPage />}
        {view === 'admin' && (user ? <AdminPage user={user} /> : <LoginPage onLogin={setUser} />)}
      </main>
    </div>
  )
}
