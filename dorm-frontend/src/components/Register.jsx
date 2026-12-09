import { useState } from 'react'
import { http, saveAuthSession } from '../api.js'

export default function Register({ onAuthenticated, onShowLogin }) {
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
    role: 'STUDENT',
  })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function update(field, value) {
    setForm((current) => ({ ...current, [field]: value }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const { data } = await http.post('/auth/register', form)
      saveAuthSession(data)
      onAuthenticated(data.user)
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Unable to create the account.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="auth-card">
      <span className="auth-kicker">Get started</span>
      <h2>Create your account</h2>
      {error && <p className="error" role="alert">{error}</p>}
      <form className="form" onSubmit={handleSubmit}>
        <div className="form-grid">
          <label>
            First name
            <input autoComplete="given-name" maxLength="100" value={form.firstName} onChange={(event) => update('firstName', event.target.value)} />
          </label>
          <label>
            Last name
            <input autoComplete="family-name" maxLength="100" value={form.lastName} onChange={(event) => update('lastName', event.target.value)} />
          </label>
          <label className="wide">
            Email
            <input type="email" autoComplete="email" required value={form.email} onChange={(event) => update('email', event.target.value)} />
          </label>
          <label className="wide">
            Password (at least 8 characters)
            <input type="password" autoComplete="new-password" minLength="8" maxLength="72" required value={form.password} onChange={(event) => update('password', event.target.value)} />
          </label>
          <label className="wide">
            Account type
            <select value={form.role} onChange={(event) => update('role', event.target.value)}>
              <option value="STUDENT">Student</option>
              <option value="OWNER">Owner</option>
            </select>
          </label>
        </div>
        <div className="form-actions">
          <button className="btn primary" type="submit" disabled={busy}>{busy ? 'Creating account…' : 'Register'}</button>
          <button className="btn" type="button" onClick={onShowLogin}>Back to log in</button>
        </div>
      </form>
    </section>
  )
}
