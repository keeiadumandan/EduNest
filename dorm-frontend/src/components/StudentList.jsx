import { useEffect, useState } from 'react'
import { api, num } from '../api.js'

const EMPTY = { firstName: '', lastName: '', yearLevel: '' }

export default function StudentList({ user }) {
  const [items, setItems] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = async () => {
    try {
      setItems(await api.list('students'))
      setError('')
    } catch (e) {
      setError(`Could not load students: ${e.message}`)
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })
  const reset = () => { setForm(EMPTY); setEditingId(null) }

  const canEditOwnProfile = user?.role === 'STUDENT'
    && editingId !== null
    && Number(user.id) === Number(editingId)

  const onSubmit = async (e) => {
    e.preventDefault()
    if (!canEditOwnProfile) return
    const body = {
      firstName: form.firstName,
      lastName: form.lastName,
      yearLevel: num(form.yearLevel),
    }
    try {
      await api.update('students', editingId, { ...body, studentId: editingId })
      reset()
      load()
    } catch (err) {
      setError(`Could not save student: ${err.message}`)
    }
  }

  const onEdit = (s) => {
    if (user?.role !== 'STUDENT' || Number(user.id) !== Number(s.studentId)) return
    setEditingId(s.studentId)
    setForm({
      firstName: s.firstName ?? '', lastName: s.lastName ?? '', yearLevel: s.yearLevel ?? '',
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  return (
    <section>
      <h2>Students</h2>
      {error && <div className="error">{error}</div>}

      {canEditOwnProfile && (
        <form className="form" onSubmit={onSubmit}>
          <h3>Edit my profile</h3>
          <div className="form-grid">
            <label>First name
              <input name="firstName" value={form.firstName} onChange={onChange} required />
            </label>
            <label>Last name
              <input name="lastName" value={form.lastName} onChange={onChange} required />
            </label>
            <label>Year level
              <input name="yearLevel" type="number" min="1" max="8"
                value={form.yearLevel} onChange={onChange} required />
            </label>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary">Save profile</button>
            <button type="button" className="btn" onClick={reset}>Cancel</button>
          </div>
        </form>
      )}

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th><th>First name</th><th>Last name</th><th>Email</th><th>Year</th>
              {user?.role === 'STUDENT' && <th>Actions</th>}
            </tr>
          </thead>
          <tbody>
            {items.map((s) => (
              <tr key={s.studentId}>
                <td>{s.studentId}</td><td>{s.firstName}</td><td>{s.lastName}</td>
                <td>{s.email}</td><td>{s.yearLevel}</td>
                {user?.role === 'STUDENT' && (
                  <td className="row-actions">
                    {Number(user.id) === Number(s.studentId) && (
                      <button className="btn small" onClick={() => onEdit(s)}>Edit</button>
                    )}
                  </td>
                )}
              </tr>
            ))}
            {!loading && items.length === 0 && (
              <tr><td colSpan={user?.role === 'STUDENT' ? 6 : 5} className="empty">No students found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  )
}
