import { useCallback, useEffect, useState } from 'react'
import { api, getSavedDorms, num, removeSavedDorm, saveDorm } from '../api.js'
import Chat from './Chat.jsx'
import DormCard from './DormCard.jsx'
import DormDetails from './DormDetails.jsx'
import Icon from './Icon.jsx'
import MapView from './MapView.jsx'
import { formatPrice, NOISE_ICONS, NOISE_LABELS } from '../photos.js'

const NOISE_LEVELS = ['SILENT', 'QUIET', 'MODERATE', 'LOUD'] // adjust to match your backend enum
const EMPTY = {
  name: '', address: '', distanceToCampusKm: '', basePrice: '',
  latitude: '', longitude: '', overallNoiseLevel: 'QUIET', contactEmail: '', imageUrl: '',
}

export default function DormList({ user }) {
  const [items, setItems] = useState([])
  const [savedIds, setSavedIds] = useState([])
  const [filteredItems, setFilteredItems] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [formOpen, setFormOpen] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [priceSort, setPriceSort] = useState('')
  const [noise, setNoise] = useState('')
  const [filtersOpen, setFiltersOpen] = useState(false)
  const [chatDorm, setChatDorm] = useState(null)
  const [detailsId, setDetailsId] = useState(null)
  const [reviewDorm, setReviewDorm] = useState(null)
  const [dormReviews, setDormReviews] = useState([])
  const [reviewsLoading, setReviewsLoading] = useState(false)
  const [reviewsError, setReviewsError] = useState('')
  const [view, setView] = useState('list')
  const isOwner = user?.role === 'OWNER'
  const isStudent = user?.role === 'STUDENT'
  const priceLimits = [...new Set(
    items
      .map((dorm) => dorm.basePrice)
      .filter((price) => price !== null && price !== undefined && price !== '')
      .map(Number)
      .filter(Number.isFinite),
  )].sort((a, b) => a - b)

  const load = async () => {
    try {
      setItems(await api.list('dorms'))
      setError('')
    } catch (e) {
      setError(`Could not load dorms: ${e.message}`)
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { load() }, [])
  useEffect(() => {
    if (user?.role !== 'STUDENT') {
      setSavedIds([])
      return
    }

    getSavedDorms()
      .then((savedDorms) => setSavedIds(savedDorms.map((dorm) => dorm.dormId)))
      .catch((e) => setError(`Could not load saved dorms: ${e.message}`))
  }, [user?.id, user?.role])
  useEffect(() => {
    const query = search.trim().toLocaleLowerCase()
    const filtered = items.filter((dorm) => {
      const matchesSearch = `${dorm.name ?? ''} ${dorm.address ?? ''}`
        .toLocaleLowerCase()
        .includes(query)
      const matchesPrice = maxPrice === '' || Number(dorm.basePrice) <= Number(maxPrice)
      const matchesNoise = noise === '' || dorm.overallNoiseLevel === noise
      return matchesSearch && matchesPrice && matchesNoise
    })

    if (priceSort) {
      const direction = priceSort === 'price-ascending' ? 1 : -1
      filtered.sort((a, b) => direction * (Number(a.basePrice ?? 0) - Number(b.basePrice ?? 0)))
    }

    setFilteredItems(filtered)
  }, [items, search, maxPrice, priceSort, noise])
  const reviewDormId = reviewDorm?.dormId
  useEffect(() => {
    if (reviewDormId === undefined) return undefined

    let cancelled = false
    setDormReviews([])
    setReviewsError('')
    setReviewsLoading(true)
    api.list(`reviews/dorm/${reviewDormId}`)
      .then((reviews) => { if (!cancelled) setDormReviews(reviews) })
      .catch((requestError) => {
        if (!cancelled) setReviewsError(`Could not load reviews: ${requestError.message}`)
      })
      .finally(() => { if (!cancelled) setReviewsLoading(false) })

    return () => { cancelled = true }
  }, [reviewDormId])
  useEffect(() => {
    if (!reviewDorm) return undefined
    const closeOnEscape = (event) => {
      if (event.key === 'Escape') setReviewDorm(null)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [reviewDorm])

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const reset = () => { setForm(EMPTY); setEditingId(null); setFormOpen(false) }

  const onSubmit = async (e) => {
    e.preventDefault()
    if (!isOwner) return
    const body = {
      name: form.name,
      address: form.address,
      distanceToCampusKm: num(form.distanceToCampusKm),
      basePrice: num(form.basePrice),
      latitude: num(form.latitude),
      longitude: num(form.longitude),
      overallNoiseLevel: form.overallNoiseLevel,
      contactEmail: form.contactEmail,
      imageUrl: form.imageUrl.trim() || null,
    }
    try {
      if (editingId !== null) await api.update('dorms', editingId, { ...body, dormId: editingId })
      else await api.create('dorms', body)
      reset()
      load()
    } catch (err) {
      setError(`Could not save dorm: ${err.message}`)
    }
  }

  const onEdit = (d) => {
    if (!ownsDorm(d)) return
    setEditingId(d.dormId)
    setFormOpen(true)
    setForm({
      name: d.name ?? '', address: d.address ?? '',
      distanceToCampusKm: d.distanceToCampusKm ?? '', basePrice: d.basePrice ?? '',
      latitude: d.latitude ?? '', longitude: d.longitude ?? '',
      overallNoiseLevel: d.overallNoiseLevel ?? 'QUIET', contactEmail: d.contactEmail ?? '',
      imageUrl: d.imageUrl ?? '',
    })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const onDelete = async (id) => {
    if (!isOwner) return
    const dorm = items.find((item) => item.dormId === id)
    if (!dorm || !ownsDorm(dorm)) return
    if (!window.confirm('Delete this dorm?')) return
    try {
      await api.remove('dorms', id)
      if (editingId === id) reset()
      load()
    } catch (err) {
      setError(`Could not delete dorm: ${err.message}`)
    }
  }

  const onToggleSaved = async (dormId) => {
    try {
      if (savedIds.includes(dormId)) {
        await removeSavedDorm(dormId)
        setSavedIds((current) => current.filter((id) => id !== dormId))
      } else {
        await saveDorm(dormId)
        setSavedIds((current) => [...current, dormId])
      }
    } catch (err) {
      setError(`Could not update saved dorms: ${err.message}`)
    }
  }

  const closeDetails = useCallback(() => setDetailsId(null), [])

  const ownsDorm = (dorm) =>
    dorm?.ownerId != null
    && user?.id != null
    && Number(dorm.ownerId) === Number(user.id)
  const editingDorm = items.find((dorm) => dorm.dormId === editingId)
  const canShowDormForm = isOwner && formOpen && (editingId === null || (editingDorm && ownsDorm(editingDorm)))
  const filtersActive = maxPrice !== '' || priceSort !== ''

  return (
    <section className="explore">
      <h1 className="display-title">
        Explore <strong>Study-Friendly</strong> Dorms Near Campus
      </h1>
      {error && <div className="error">{error}</div>}

      <div className="search-row">
        <label className="search-pill">
          <Icon name="search" size={18} />
          <span className="sr-only">Search dorms</span>
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search dorm or location…"
          />
        </label>
        <button
          type="button"
          className={filtersOpen || filtersActive ? 'round-button dark' : 'round-button'}
          onClick={() => setFiltersOpen((open) => !open)}
          aria-expanded={filtersOpen}
          aria-label="Price filters"
        >
          <Icon name="sliders" size={18} />
        </button>
        {isOwner && (
          <button
            type="button"
            className="btn dark"
            onClick={() => (formOpen ? reset() : setFormOpen(true))}
          >
            <Icon name={formOpen ? 'x' : 'plus'} size={16} />{formOpen ? 'Close' : 'Add Dorm'}
          </button>
        )}
      </div>

      {filtersOpen && (
        <div className="filter-panel">
          <label>
            Maximum price
            <select value={maxPrice} onChange={(event) => setMaxPrice(event.target.value)}>
              <option value="">Any price</option>
              {priceLimits.map((price) => <option key={price} value={price}>Up to {formatPrice(price)}</option>)}
            </select>
          </label>
          <label>
            Sort by price
            <select value={priceSort} onChange={(event) => setPriceSort(event.target.value)}>
              <option value="">Default order</option>
              <option value="price-ascending">Lowest first</option>
              <option value="price-descending">Highest first</option>
            </select>
          </label>
          {filtersActive && (
            <button type="button" className="btn ghost" onClick={() => { setMaxPrice(''); setPriceSort('') }}>
              Clear
            </button>
          )}
        </div>
      )}

      <div className="chip-row" role="group" aria-label="Noise level">
        <button className={noise === '' ? 'chip icon-chip active' : 'chip icon-chip'} onClick={() => setNoise('')}>
          <span className="chip-icon"><Icon name="grid" size={15} /></span>All
        </button>
        {NOISE_LEVELS.map((level) => (
          <button
            key={level}
            className={noise === level ? 'chip icon-chip active' : 'chip icon-chip'}
            onClick={() => setNoise(noise === level ? '' : level)}
          >
            <span className="chip-icon"><Icon name={NOISE_ICONS[level]} size={15} /></span>
            {NOISE_LABELS[level]}
          </button>
        ))}
      </div>

      {canShowDormForm && (
        <form className="form" onSubmit={onSubmit}>
          <h3>{editingId !== null ? `Edit ${editingDorm?.name ?? 'dorm'}` : 'Add a dorm'}</h3>
          <div className="form-grid">
            <label>Name
              <input name="name" value={form.name} onChange={onChange} required />
            </label>
            <label>Address
              <input name="address" value={form.address} onChange={onChange} required />
            </label>
            <label>Distance to campus (km)
              <input name="distanceToCampusKm" type="number" step="0.1" min="0"
                value={form.distanceToCampusKm} onChange={onChange} required />
            </label>
            <label>Base price
              <input name="basePrice" type="number" step="0.01" min="0"
                value={form.basePrice} onChange={onChange} required />
            </label>
            <label>Latitude (optional)
              <input name="latitude" type="number" step="0.0000001" min="-90" max="90"
                value={form.latitude} onChange={onChange} />
            </label>
            <label>Longitude (optional)
              <input name="longitude" type="number" step="0.0000001" min="-180" max="180"
                value={form.longitude} onChange={onChange} />
            </label>
            <label>Overall noise level
              <select name="overallNoiseLevel" value={form.overallNoiseLevel} onChange={onChange}>
                {NOISE_LEVELS.map((n) => <option key={n} value={n}>{NOISE_LABELS[n]}</option>)}
              </select>
            </label>
            <label>Contact email
              <input name="contactEmail" type="email" value={form.contactEmail} onChange={onChange} />
            </label>
            <label className="wide">Photo URL (optional)
              <input name="imageUrl" type="url" value={form.imageUrl} onChange={onChange}
                placeholder="https://… — leave blank to use a stock photo" />
            </label>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn dark">{editingId !== null ? 'Save changes' : 'Add Dorm'}</button>
            <button type="button" className="btn" onClick={reset}>Cancel</button>
          </div>
        </form>
      )}

      <div className="section-title">
        <h2>{noise ? `${NOISE_LABELS[noise]} Dorms` : 'Top Dorms'}</h2>
        <div className="segmented" role="group" aria-label="Dorm display mode">
          <button className={view === 'list' ? 'active' : ''} onClick={() => setView('list')}>
            <Icon name="list" size={15} />List
          </button>
          <button className={view === 'map' ? 'active' : ''} onClick={() => setView('map')}>
            <Icon name="map" size={15} />Map
          </button>
        </div>
      </div>

      {view === 'map' ? (
        <MapView dorms={filteredItems} onOpen={setDetailsId} />
      ) : filteredItems.length > 0 ? (
        <div className="photo-grid">
          {filteredItems.map((dorm) => {
            const owned = isOwner && ownsDorm(dorm)
            return (
              <DormCard
                key={dorm.dormId}
                dorm={dorm}
                saved={savedIds.includes(dorm.dormId)}
                onToggleSave={isStudent ? () => onToggleSaved(dorm.dormId) : undefined}
                onOpen={() => setDetailsId(dorm.dormId)}
                onViewReviews={() => setReviewDorm(dorm)}
                badge={owned ? 'Your listing' : undefined}
                ownerActions={owned && (
                  <>
                    <button className="glass-circle" onClick={() => onEdit(dorm)} aria-label={`Edit ${dorm.name}`}>
                      <Icon name="edit" size={16} />
                    </button>
                    <button className="glass-circle" onClick={() => onDelete(dorm.dormId)} aria-label={`Delete ${dorm.name}`}>
                      <Icon name="trash" size={16} />
                    </button>
                  </>
                )}
              />
            )
          })}
        </div>
      ) : loading ? (
        <div className="photo-grid">
          {[0, 1, 2].map((key) => <div key={key} className="photo-card skeleton" />)}
        </div>
      ) : (
        <div className="empty-state">
          <Icon name="search" size={22} />
          {items.length === 0 ? 'No dorms yet.' : 'No dorms match your search and filters.'}
        </div>
      )}

      {detailsId !== null && (
        <DormDetails
          dormId={detailsId}
          user={user}
          saved={savedIds.includes(detailsId)}
          onToggleSave={isStudent ? () => onToggleSaved(detailsId) : undefined}
          onClose={closeDetails}
        />
      )}
      {chatDorm && (
        <Chat
          dormId={chatDorm.dormId}
          dormName={chatDorm.name}
          user={user}
          onClose={() => setChatDorm(null)}
        />
      )}
      {reviewDorm && (
        <div
          className="reviews-modal-backdrop"
          onMouseDown={(event) => { if (event.target === event.currentTarget) setReviewDorm(null) }}
        >
          <section
            className="reviews-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="dorm-reviews-title"
          >
            <header className="reviews-modal-header">
              <div>
                <h2 id="dorm-reviews-title">{reviewDorm.name} Reviews</h2>
                <p>Student feedback about this dorm</p>
              </div>
              <button
                type="button"
                className="icon-button"
                onClick={() => setReviewDorm(null)}
                aria-label="Close reviews"
              >
                <Icon name="x" size={18} />
              </button>
            </header>
            <div className="reviews-modal-body">
              {reviewsError && <div className="error" role="alert">{reviewsError}</div>}
              {reviewsLoading && <p className="reviews-empty">Loading reviews…</p>}
              {!reviewsLoading && !reviewsError && dormReviews.length === 0 && (
                <p className="reviews-empty">No reviews yet. Be the first to leave one!</p>
              )}
              {!reviewsLoading && !reviewsError && dormReviews.length > 0 && (
                <ul className="dorm-review-list">
                  {dormReviews.map((review) => (
                    <li key={review.reviewId} className="dorm-review-card">
                      <div className="dorm-review-byline">
                        <strong>{review.studentFirstName || 'Student'}</strong>
                        {review.createdAt && (
                          <time dateTime={review.createdAt}>
                            {new Date(review.createdAt).toLocaleDateString()}
                          </time>
                        )}
                      </div>
                      <div className="dorm-review-ratings">
                        <span>Overall <strong>{review.rating ?? '–'}/5</strong></span>
                        <span>Noise <strong>{review.noiseRating ?? '–'}/5</strong></span>
                        <span>Internet <strong>{review.internetSpeedRating ?? '–'}/5</strong></span>
                      </div>
                      {review.comment && <p>{review.comment}</p>}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </section>
        </div>
      )}
    </section>
  )
}
