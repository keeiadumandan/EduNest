import { useEffect, useState } from 'react'
import { http, saveAuthSession } from '../api.js'

const EMPTY_PROFILE = { firstName: '', lastName: '', email: '' }

export default function Profile({ user, onUserUpdated, onDeleted }) {
  const [profile, setProfile] = useState(EMPTY_PROFILE)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState(false)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    http.get(`/students/${user.id}`)
      .then(({ data }) => {
        if (cancelled) return
        setProfile({
          firstName: data.firstName ?? '',
          lastName: data.lastName ?? '',
          email: data.email ?? '',
        })
        setError('')
      })
      .catch((requestError) => {
        if (cancelled) return
        setError(requestError.response?.data?.detail || 'Could not load your profile.')
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => { cancelled = true }
  }, [user.id])

  function onChange(event) {
    setProfile((current) => ({ ...current, [event.target.name]: event.target.value }))
    setSuccess('')
  }

  async function onSubmit(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setSuccess('')
    try {
      const { data } = await http.put(`/students/${user.id}`, profile)
      saveAuthSession(data)
      setProfile({
        firstName: data.user.firstName ?? '',
        lastName: data.user.lastName ?? '',
        email: data.user.email ?? '',
      })
      onUserUpdated(data.user)
      setSuccess('Your profile has been updated.')
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not save your profile.')
    } finally {
      setSaving(false)
    }
  }

  async function deleteAccount() {
    const confirmed = window.confirm(
      'Delete your account permanently? Your preferences, reviews, study logs, saved dorms, matches, and message history will also be deleted. Owners must delete all their dorm listings before deleting their account.',
    )
    if (!confirmed) return

    setDeleting(true)
    setError('')
    try {
      await http.delete('/students/me')
      onDeleted()
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not delete your account.')
      setDeleting(false)
    }
  }

  return (
    <section>
      <h2>Profile</h2>
      {error && <div className="error" role="alert">{error}</div>}
      {success && <p className="success-message" role="status">{success}</p>}
      {loading ? (
        <p>Loading your profile…</p>
      ) : (
        <>
          <form className="form profile-form" onSubmit={onSubmit}>
            <div className="form-grid">
              <label>First name
                <input
                  name="firstName"
                  autoComplete="given-name"
                  maxLength="100"
                  value={profile.firstName}
                  onChange={onChange}
                  required
                />
              </label>
              <label>Last name
                <input
                  name="lastName"
                  autoComplete="family-name"
                  maxLength="100"
                  value={profile.lastName}
                  onChange={onChange}
                  required
                />
              </label>
              <label className="wide">Email
                <input
                  name="email"
                  type="email"
                  autoComplete="email"
                  maxLength="254"
                  value={profile.email}
                  onChange={onChange}
                  required
                />
              </label>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn primary" disabled={saving}>
                {saving ? 'Saving…' : 'Save Changes'}
              </button>
            </div>
          </form>

          <section className="profile-danger-zone" aria-labelledby="delete-account-heading">
            <div>
              <h3 id="delete-account-heading">Delete account</h3>
              <p className="muted">
                This permanently removes your account and its personal records. Owners must remove their dorm listings first.
              </p>
            </div>
            <button
              type="button"
              className="btn danger"
              onClick={deleteAccount}
              disabled={deleting}
            >
              {deleting ? 'Deleting…' : 'Delete Account'}
            </button>
          </section>
        </>
      )}
    </section>
  )
}
