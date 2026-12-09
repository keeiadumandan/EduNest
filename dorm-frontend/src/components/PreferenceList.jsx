import { useEffect, useState } from 'react'
import { api, num } from '../api.js'

const LEARNING_STYLE_OPTIONS = [
  { label: 'Visual', key: 'visual' },
  { label: 'Auditory', key: 'auditory' },
  { label: 'Reading/Writing', key: 'readingwriting' },
  { label: 'Kinesthetic', key: 'kinesthetic' },
]
const NOISE_LEVELS = [
  { label: 'Silent', value: 'SILENT' },
  { label: 'Quiet', value: 'QUIET' },
  { label: 'Moderate', value: 'MODERATE' },
  { label: 'Loud', value: 'LOUD' },
]
const EMPTY = {
  styleId: '', preferredNoiseLevel: 'QUIET', needsSharedStudySpace: false,
  studyStartHour: '', studyEndHour: '', budgetMax: '', maxDistanceKm: '',
}

const normalizeStyleName = (name = '') => name.toLowerCase().replace(/[^a-z]/g, '')
const toTimeInputValue = (hour) => (
  hour === null || hour === undefined || hour === '' ? '' : `${String(hour).padStart(2, '0')}:00`
)
const toApiHour = (time) => (time ? Number(time.split(':')[0]) : null)

export default function PreferenceList() {
  const [items, setItems] = useState([])
  const [learningStyles, setLearningStyles] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = async () => {
    try {
      const [preferencesResult, stylesResult] = await Promise.allSettled([
        api.list('studentpreferences'),
        api.list('learningstyles'),
      ])
      if (preferencesResult.status === 'rejected') throw preferencesResult.reason
      setItems(preferencesResult.value)
      if (stylesResult.status === 'rejected') {
        setLearningStyles([])
        setError(`Could not load learning styles: ${stylesResult.reason.message}`)
        return
      }
      setLearningStyles(stylesResult.value)
      setError('')
    } catch (e) {
      setError(`Could not load preferences: ${e.message}`)
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const onChange = (e) => {
    const { name, value, type, checked } = e.target
    setForm({ ...form, [name]: type === 'checkbox' ? checked : value })
  }
  const reset = () => { setForm(EMPTY); setEditingId(null) }

  const onSubmit = async (e) => {
    e.preventDefault()
    const body = {
      style: { styleId: Number(form.styleId) },
      preferredNoiseLevel: form.preferredNoiseLevel,
      needsSharedStudySpace: form.needsSharedStudySpace,
      studyStartHour: toApiHour(form.studyStartHour),
      studyEndHour: toApiHour(form.studyEndHour),
      budgetMax: num(form.budgetMax),
      maxDistanceKm: num(form.maxDistanceKm),
    }
    try {
      if (editingId !== null) await api.update('studentpreferences', editingId, { ...body, prefId: editingId })
      else await api.create('studentpreferences', body)
      reset()
      load()
    } catch (err) {
      setError(`Could not save preference: ${err.message}`)
    }
  }

  const onEdit = (p) => {
    setEditingId(p.prefId)
    setForm({
      styleId: p.style?.styleId ?? '',
      preferredNoiseLevel: p.preferredNoiseLevel ?? 'QUIET',
      needsSharedStudySpace: !!p.needsSharedStudySpace,
      studyStartHour: toTimeInputValue(p.studyStartHour),
      studyEndHour: toTimeInputValue(p.studyEndHour),
      budgetMax: p.budgetMax ?? '',
      maxDistanceKm: p.maxDistanceKm ?? '',
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const onDelete = async (id) => {
    if (!window.confirm('Delete this preference?')) return
    try {
      await api.remove('studentpreferences', id)
      if (editingId === id) reset()
      load()
    } catch (err) {
      setError(`Could not delete preference: ${err.message}`)
    }
  }

  const styleOptions = learningStyles
    .map((style) => {
      const normalizedName = normalizeStyleName(style.styleName)
      const knownStyle = LEARNING_STYLE_OPTIONS.find((option) => option.key === normalizedName)
      return {
        id: style.styleId,
        label: knownStyle?.label ?? style.styleName,
        order: knownStyle ? LEARNING_STYLE_OPTIONS.indexOf(knownStyle) : LEARNING_STYLE_OPTIONS.length,
      }
    })
    .sort((a, b) => a.order - b.order)

  return (
    <section className="learner-profile">
      <h2>Learner Profile</h2>
      {error && <div className="error">{error}</div>}

      <form className="form" onSubmit={onSubmit}>
        <h3>{editingId !== null ? `Edit preference #${editingId}` : 'Add a preference'}</h3>
        <div className="form-grid">
          <label>Learning Style
            <select name="styleId" value={form.styleId} onChange={onChange} required>
              <option value="">
                {loading ? 'Loading learning styles...' : styleOptions.length ? 'Choose a learning style' : 'No learning styles available'}
              </option>
              {styleOptions.map((style) => (
                <option key={style.id} value={String(style.id)}>{style.label}</option>
              ))}
            </select>
          </label>
          <label>Preferred noise level
            <select name="preferredNoiseLevel" value={form.preferredNoiseLevel} onChange={onChange}>
              {NOISE_LEVELS.map((level) => (
                <option key={level.value} value={level.value}>{level.label}</option>
              ))}
            </select>
          </label>
          <label>Study start time
            <input name="studyStartHour" type="time" step="3600"
              value={form.studyStartHour} onChange={onChange} />
          </label>
          <label>Study end time
            <input name="studyEndHour" type="time" step="3600"
              value={form.studyEndHour} onChange={onChange} />
          </label>
          <label>Maximum budget
            <input name="budgetMax" type="number" step="0.01" min="0"
              value={form.budgetMax} onChange={onChange} />
          </label>
          <label>Maximum distance (km)
            <input name="maxDistanceKm" type="number" step="0.1" min="0"
              value={form.maxDistanceKm} onChange={onChange} />
          </label>
          <label className="checkbox">
            <input name="needsSharedStudySpace" type="checkbox"
              checked={form.needsSharedStudySpace} onChange={onChange} />
            Needs shared study space
          </label>
        </div>
        <div className="form-actions">
          <button type="submit" className="btn primary">{editingId !== null ? 'Update' : 'Create'}</button>
          {editingId !== null && <button type="button" className="btn" onClick={reset}>Cancel</button>}
        </div>
      </form>

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Style</th><th>Noise</th><th>Shared space</th>
              <th>Study hours</th><th>Max budget</th><th>Max km</th><th></th>
            </tr>
          </thead>
          <tbody>
            {items.map((p) => (
              <tr key={p.prefId}>
                <td>{p.prefId}</td>
                <td>{p.style ? `${p.style.styleName ?? 'Style'} (#${p.style.styleId})` : ''}</td>
                <td>{p.preferredNoiseLevel}</td>
                <td>{p.needsSharedStudySpace ? 'Yes' : 'No'}</td>
                <td>{toTimeInputValue(p.studyStartHour) || '—'} – {toTimeInputValue(p.studyEndHour) || '—'}</td>
                <td>{p.budgetMax}</td><td>{p.maxDistanceKm}</td>
                <td className="row-actions">
                  <button className="btn small" onClick={() => onEdit(p)}>Edit</button>
                  <button className="btn small danger" onClick={() => onDelete(p.prefId)}>Delete</button>
                </td>
              </tr>
            ))}
            {!loading && items.length === 0 && (
              <tr><td colSpan="8" className="empty">No preferences yet. Add one above.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  )
}
