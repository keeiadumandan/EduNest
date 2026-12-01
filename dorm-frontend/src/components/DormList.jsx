import { useEffect, useState } from 'react'
import { api, getSavedDorms, num, removeSavedDorm, saveDorm } from '../api.js'
import Chat from './Chat.jsx'
import MapView from './MapView.jsx'

const NOISE_LEVELS = ['SILENT', 'QUIET', 'MODERATE', 'LOUD'] // adjust to match your backend enum
const EMPTY = {
  name: '', address: '', distanceToCampusKm: '', basePrice: '',
  latitude: '', longitude: '', overallNoiseLevel: 'QUIET', contactEmail: '',
}

export default function DormList({ user }) {
  const [items, setItems] = useState([])
  const [savedIds, setSavedIds] = useState([])
  const [filteredItems, setFilteredItems] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [priceSort, setPriceSort] = useState('')
  const [chatDorm, setChatDorm] = useState(null)
  const [view, setView] = useState('list')
  const isOwner = user?.role === 'OWNER'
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
      return matchesSearch && matchesPrice
    })

    if (priceSort) {
      const direction = priceSort === 'price-ascending' ? 1 : -1
      filtered.sort((a, b) => direction * (Number(a.basePrice ?? 0) - Number(b.basePrice ?? 0)))
    }

    setFilteredItems(filtered)
  }, [items, search, maxPrice, priceSort])

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const reset = () => { setForm(EMPTY); setEditingId(null) }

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
    setForm({
      name: d.name ?? '', address: d.address ?? '',
      distanceToCampusKm: d.distanceToCampusKm ?? '', basePrice: d.basePrice ?? '',
      latitude: d.latitude ?? '', longitude: d.longitude ?? '',
      overallNoiseLevel: d.overallNoiseLevel ?? 'QUIET', contactEmail: d.contactEmail ?? '',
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

  const ownsDorm = (dorm) =>
    Number(dorm.ownerId) === Number(user?.id)
    || (!dorm.ownerId && dorm.contactEmail?.toLowerCase() === user?.email?.toLowerCase())
  const editingDorm = items.find((dorm) => dorm.dormId === editingId)
  const canShowDormForm = isOwner && (editingId === null || (editingDorm && ownsDorm(editingDorm)))

  return (
    <section>
      <h2>Dorms</h2>
      {error && <div className="error">{error}</div>}
      <div className="view-toggle" role="group" aria-label="Dorm display mode">
        <button className={view === 'list' ? 'btn primary' : 'btn'} onClick={() => setView('list')}>List View</button>
        <button className={view === 'map' ? 'btn primary' : 'btn'} onClick={() => setView('map')}>Map View</button>
      </div>

      <div className="dorm-controls">
        <label>
          Search dorms
          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search by name or location"
          />
        </label>
        <label>
          Maximum price
          <select value={maxPrice} onChange={(event) => setMaxPrice(event.target.value)}>
            <option value="">Any price</option>
            {priceLimits.map((price) => <option key={price} value={price}>Up to {price}</option>)}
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
      </div>

      {canShowDormForm && (
        <form className="form" onSubmit={onSubmit}>
          <h3>{editingId !== null ? `Edit dorm #${editingId}` : 'Add a dorm'}</h3>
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
                {NOISE_LEVELS.map((n) => <option key={n}>{n}</option>)}
              </select>
            </label>
            <label>Contact email
              <input name="contactEmail" type="email" value={form.contactEmail} onChange={onChange} />
            </label>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary">{editingId !== null ? 'Update' : 'Add Dorm'}</button>
            {editingId !== null && <button type="button" className="btn" onClick={reset}>Cancel</button>}
          </div>
        </form>
      )}

      {view === 'map' ? (
        <MapView />
      ) : filteredItems.length > 0 ? (
        <div className="dorm-card-grid">
          {filteredItems.map((dorm) => {
            const isSaved = savedIds.includes(dorm.dormId)
            return (
              <article className="dorm-card" key={dorm.dormId}>
                <div className="dorm-card-heading">
                  <div>
                    <h3>{dorm.name}</h3>
                    <p className="dorm-location">{dorm.address}</p>
                  </div>
                  {user?.role === 'STUDENT' && (
                    <div className="dorm-card-buttons">
                      <button
                        type="button"
                        className={isSaved ? 'btn small saved-button' : 'btn small'}
                        aria-label={isSaved ? `Remove ${dorm.name} from saved dorms` : `Save ${dorm.name}`}
                        aria-pressed={isSaved}
                        onClick={() => onToggleSaved(dorm.dormId)}
                      >
                        {isSaved ? '♥ Saved' : '♡ Save'}
                      </button>
                      {dorm.ownerId && (
                        <button type="button" className="btn small" onClick={() => setChatDorm(dorm)}>
                          Message Owner
                        </button>
                      )}
                    </div>
                  )}
                </div>
                <dl className="dorm-card-details">
                  <div><dt>Monthly price</dt><dd>{dorm.basePrice ?? 'Not listed'}</dd></div>
                  <div><dt>Distance</dt><dd>{dorm.distanceToCampusKm ?? 'Not listed'} km</dd></div>
                  <div><dt>Noise level</dt><dd>{dorm.overallNoiseLevel || 'Not listed'}</dd></div>
                  <div><dt>Contact</dt><dd>{dorm.contactEmail || 'Not listed'}</dd></div>
                </dl>
                {isOwner && ownsDorm(dorm) && (
                  <div className="form-actions">
                    <button className="btn small" onClick={() => onEdit(dorm)}>Edit</button>
                    <button className="btn small danger" onClick={() => onDelete(dorm.dormId)}>Delete</button>
                  </div>
                )}
              </article>
            )
          })}
        </div>
      ) : (
        !loading && (
          <div className="empty-state">
            {items.length === 0 ? 'No dorms yet.' : 'No dorms match your search and filters.'}
          </div>
        )
      )}
      {chatDorm && (
        <Chat
          dormId={chatDorm.dormId}
          dormName={chatDorm.name}
          user={user}
          onClose={() => setChatDorm(null)}
        />
      )}
    </section>
  )
}
