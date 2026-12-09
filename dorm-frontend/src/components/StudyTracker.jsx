import { useEffect, useState } from 'react'
import { createStudyLog, getStudyLogs } from '../api.js'

const today = () => {
  const date = new Date()
  const localOffset = date.getTimezoneOffset() * 60_000
  return new Date(date.getTime() - localOffset).toISOString().slice(0, 10)
}

const EMPTY_FORM = { subject: '', hours: '', gpa: '', studyDate: today() }

export default function StudyTracker() {
  const [form, setForm] = useState(EMPTY_FORM)
  const [logs, setLogs] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  async function loadLogs() {
    try {
      setLogs(await getStudyLogs())
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not load study logs.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { loadLogs() }, [])

  function onChange(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
  }

  async function onSubmit(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    try {
      await createStudyLog({ ...form, hours: Number(form.hours), gpa: Number(form.gpa) })
      setForm(EMPTY_FORM)
      await loadLogs()
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not save this study session.')
    } finally {
      setSaving(false)
    }
  }

  const totalHours = logs.reduce((total, log) => total + Number(log.hours), 0)

  return (
    <section>
      <h2>Study Tracker</h2>
      {error && <div className="error" role="alert">{error}</div>}
      <form className="form" onSubmit={onSubmit}>
        <h3>Log a study session</h3>
        <div className="form-grid">
          <label>Subject
            <input name="subject" value={form.subject} onChange={onChange} maxLength="120" required />
          </label>
          <label>Hours studied
            <input name="hours" type="number" min="0.01" max="24" step="0.01" value={form.hours} onChange={onChange} required />
          </label>
          <label>Current GPA (0-5)
            <input name="gpa" type="number" min="0" max="5" step="0.01" value={form.gpa} onChange={onChange} required />
          </label>
          <label>Date
            <input name="studyDate" type="date" max={today()} value={form.studyDate} onChange={onChange} required />
          </label>
        </div>
        <div className="form-actions">
          <button className="btn primary" type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save session'}</button>
        </div>
      </form>

      <h3>Study history <span className="muted">({totalHours.toFixed(2)} hours total)</span></h3>
      <div className="table-wrap">
        <table>
          <thead><tr><th>Date</th><th>Subject</th><th>Hours</th><th>GPA</th></tr></thead>
          <tbody>
            {logs.map((log) => (
              <tr key={log.studyLogId}>
                <td>{log.studyDate}</td>
                <td>{log.subject}</td>
                <td>{Number(log.hours).toFixed(2)}</td>
                <td>{log.gpa == null ? '—' : Number(log.gpa).toFixed(2)}</td>
              </tr>
            ))}
            {!loading && logs.length === 0 && <tr><td colSpan="4" className="empty">No study sessions logged yet.</td></tr>}
            {loading && <tr><td colSpan="4" className="empty">Loading study history…</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  )
}
