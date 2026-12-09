import { useState } from 'react'
import { http, saveAuthSession } from '../api.js'

export default function Login({ onAuthenticated, onShowRegister }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const { data } = await http.post('/auth/login', { email, password })
      saveAuthSession(data)
      onAuthenticated(data.user)
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Unable to log in. Check your email and password.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="auth-card">
      <span className="auth-kicker">Welcome back</span>
      <h2>Log in to your account</h2>
      {error && <p className="error" role="alert">{error}</p>}
      <form className="form" onSubmit={handleSubmit}>
        <div className="form-grid">
          <label className="wide">
            Email
            <input type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
          </label>
          <label className="wide">
            Password
            <input type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} />
          </label>
        </div>
        <div className="form-actions">
          <button className="btn primary" type="submit" disabled={busy}>{busy ? 'Logging in…' : 'Log in'}</button>
        </div>
      </form>
      <p className="auth-switch">
        Don&apos;t have an account?{' '}
        <button type="button" className="auth-switch-link" onClick={onShowRegister}>
          Sign up
        </button>
      </p>
    </section>
  )
}
