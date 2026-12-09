import { useEffect, useState } from 'react'
import { api, num } from '../api.js'

const EMPTY = {
  dormId: '',
  rating: '',
  noiseRating: '',
  internetSpeedRating: '',
  comment: '',
}

export default function ReviewList() {
  const [items, setItems] = useState([])
  const [dorms, setDorms] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [dormSearch, setDormSearch] = useState('')
  const [showDormSuggestions, setShowDormSuggestions] = useState(false)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = async () => {
    try {
      const [reviews, availableDorms] = await Promise.all([
        api.list('reviews'),
        api.list('dorms'),
      ])
      setItems(reviews)
      setDorms(availableDorms)
      setError('')
    } catch (e) {
      setError(`Could not load reviews: ${e.message}`)
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })
  const onDormSearchChange = (e) => {
    const value = e.target.value
    setDormSearch(value)
    setForm((current) => ({ ...current, dormId: '' }))
    setShowDormSuggestions(true)
  }
  const selectDorm = (dorm) => {
    setForm((current) => ({ ...current, dormId: String(dorm.dormId) }))
    setDormSearch(dorm.name)
    setShowDormSuggestions(false)
  }
  const reset = () => {
    setForm(EMPTY)
    setDormSearch('')
    setShowDormSuggestions(false)
    setEditingId(null)
  }

  const onSubmit = async (e) => {
    e.preventDefault()
    if (!form.dormId) {
      setError('Choose a dorm from the suggestions before submitting.')
      return
    }
    const body = {
      dorm: { dormId: num(form.dormId) },
      rating: num(form.rating),
      noiseRating: num(form.noiseRating),
      internetSpeedRating: num(form.internetSpeedRating),
      comment: form.comment,
    }
    try {
      if (editingId !== null) await api.update('reviews', editingId, { ...body, reviewId: editingId })
      else await api.create('reviews', body)
      reset()
      load()
    } catch (err) {
      setError(`Could not save review: ${err.message}`)
    }
  }

  const onEdit = (review) => {
    setEditingId(review.reviewId)
    setDormSearch(
      dorms.find((dorm) => String(dorm.dormId) === String(review.dormId))?.name
        ?? review.dormName
        ?? '',
    )
    setShowDormSuggestions(false)
    setForm({
      dormId: String(review.dormId ?? ''),
      rating: review.rating ?? '',
      noiseRating: review.noiseRating ?? '',
      internetSpeedRating: review.internetSpeedRating ?? '',
      comment: review.comment ?? '',
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const onDelete = async (id) => {
    if (!window.confirm('Delete this review?')) return
    try {
      await api.remove('reviews', id)
      if (editingId === id) reset()
      load()
    } catch (err) {
      setError(`Could not delete review: ${err.message}`)
    }
  }

  const searchTerm = dormSearch.trim().toLowerCase()
  const matchingDorms = searchTerm
    ? dorms.filter((dorm) => dorm.name?.toLowerCase().includes(searchTerm)).slice(0, 8)
    : []

  return (
    <section>
      <h2>Reviews</h2>
      {error && <div className="error">{error}</div>}

      <form className="form" onSubmit={onSubmit}>
        <h3>{editingId !== null ? 'Edit your review' : 'Add a review'}</h3>
        <div className="form-grid">
          <label className="dorm-autocomplete">Dorm name
            <input
              type="text"
              value={dormSearch}
              onChange={onDormSearchChange}
              onFocus={() => setShowDormSuggestions(true)}
              onBlur={(event) => {
                if (!event.currentTarget.parentElement.contains(event.relatedTarget)) {
                  setShowDormSuggestions(false)
                }
              }}
              placeholder="Search for a dorm"
              autoComplete="off"
              role="combobox"
              aria-autocomplete="list"
              aria-expanded={showDormSuggestions && Boolean(dormSearch.trim())}
              aria-controls="review-dorm-suggestions"
              required
            />
            {showDormSuggestions && dormSearch.trim() && (
              <div id="review-dorm-suggestions" className="dorm-suggestions" role="listbox">
                {matchingDorms.map((dorm) => (
                  <button
                    key={dorm.dormId}
                    type="button"
                    className="dorm-suggestion"
                    role="option"
                    aria-selected={String(dorm.dormId) === form.dormId}
                    onMouseDown={(event) => event.preventDefault()}
                    onClick={() => selectDorm(dorm)}
                  >
                    {dorm.name}
                  </button>
                ))}
                {matchingDorms.length === 0 && (
                  <div className="dorm-suggestions-empty">No matching dorms found.</div>
                )}
              </div>
            )}
          </label>
          <label>Overall rating (1-5)
            <input name="rating" type="number" min="1" max="5" step="1"
              value={form.rating} onChange={onChange} required />
          </label>
          <label>Noise level (1-5)
            <input name="noiseRating" type="number" min="1" max="5" step="1"
              value={form.noiseRating} onChange={onChange} required />
          </label>
          <label>Internet speed (1-5)
            <input name="internetSpeedRating" type="number" min="1" max="5" step="1"
              value={form.internetSpeedRating} onChange={onChange} required />
          </label>
          <label className="wide">Comment
            <textarea name="comment" rows="3" value={form.comment} onChange={onChange} />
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
              <th>Student</th><th>Dorm</th><th>Rating</th><th>Noise</th>
              <th>Internet</th><th>Comment</th><th></th>
            </tr>
          </thead>
          <tbody>
            {items.map((review) => (
              <tr key={review.reviewId}>
                <td>{review.studentFirstName || 'You'}</td>
                <td>{review.dormName || '—'}</td>
                <td>{review.rating}/5</td>
                <td>{review.noiseRating}/5</td>
                <td>{review.internetSpeedRating}/5</td>
                <td className="comment">{review.comment}</td>
                <td className="row-actions">
                  <button type="button" className="btn small" onClick={() => onEdit(review)}>Edit</button>
                  <button type="button" className="btn small danger" onClick={() => onDelete(review.reviewId)}>Delete</button>
                </td>
              </tr>
            ))}
            {!loading && !error && items.length === 0 && (
              <tr><td colSpan="7" className="empty">No reviews yet. Add one above.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  )
}
