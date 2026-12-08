import { useEffect, useState } from 'react'
import { api, getSavedDorms, num, removeSavedDorm, saveDorm } from '../api.js'
import { Heart, Home, List, MapPin, Search } from 'lucide-react'
import Chat from './Chat.jsx'

const NOISE_LEVELS = ['SILENT', 'QUIET', 'MODERATE', 'LOUD']
const EMPTY = {
  name: '', address: '', distanceToCampusKm: '', basePrice: '',
  latitude: '', longitude: '', overallNoiseLevel: 'QUIET', contactEmail: '',
}

const hasNumber = (value) =>
  value !== null && value !== undefined && value !== '' && Number.isFinite(Number(value))

const hasCoordinates = (dorm) =>
  hasNumber(dorm.latitude)
  && hasNumber(dorm.longitude)
  && Number(dorm.latitude) >= -90
  && Number(dorm.latitude) <= 90
  && Number(dorm.longitude) >= -180
  && Number(dorm.longitude) <= 180

const wifiStatus = (dorm) => {
  if (typeof dorm.wifi === 'boolean') return dorm.wifi
  if (typeof dorm.hasWifi === 'boolean') return dorm.hasWifi

  const amenities = ['amenities', 'features']
    .flatMap((key) => Array.isArray(dorm[key]) ? dorm[key] : [])
  if (amenities.length === 0) return null

  return amenities.some((amenity) => {
    const name = typeof amenity === 'string'
      ? amenity
      : amenity?.name ?? amenity?.label ?? ''
    return /wi[\s-]?fi/i.test(name)
  })
}

const dormMapUrl = (dorm) => {
  const latitude = Number(dorm.latitude)
  const longitude = Number(dorm.longitude)
  const padding = 0.008
  const query = new URLSearchParams({
    bbox: `${longitude - padding},${latitude - padding},${longitude + padding},${latitude + padding}`,
    layer: 'mapnik',
    marker: `${latitude},${longitude}`,
  })
  return `https://www.openstreetmap.org/export/embed.html?${query.toString()}`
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
  const [activeFilters, setActiveFilters] = useState([])
  const [chatDorm, setChatDorm] = useState(null)
  const [view, setView] = useState('list')
  const [selectedDormId, setSelectedDormId] = useState(null)
  const isOwner = user?.role === 'OWNER'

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
      const price = Number(dorm.basePrice)
      const matchesPrice = maxPrice === '' || (hasNumber(dorm.basePrice) && price < Number(maxPrice))
      const matchesNear = !activeFilters.includes('near-campus')
        || (hasNumber(dorm.distanceToCampusKm) && Number(dorm.distanceToCampusKm) <= 1.5)
      const matchesWifi = !activeFilters.includes('wifi') || wifiStatus(dorm) === true
      return matchesSearch && matchesPrice && matchesNear && matchesWifi
    })

    if (priceSort) {
      const direction = priceSort === 'price-ascending' ? 1 : -1
      filtered.sort((a, b) => direction * (Number(a.basePrice ?? 0) - Number(b.basePrice ?? 0)))
    }

    setFilteredItems(filtered)
  }, [items, search, maxPrice, priceSort, activeFilters])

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

  const toggleFilter = (key) => {
    if (key === 'under-3000') {
      setMaxPrice((current) => current === '3000' ? '' : '3000')
      return
    }
    setActiveFilters((current) =>
      current.includes(key) ? current.filter((filter) => filter !== key) : [...current, key])
  }

  const ownsDorm = (dorm) =>
    dorm?.ownerId != null
    && user?.id != null
    && Number(dorm.ownerId) === Number(user.id)
  const editingDorm = items.find((dorm) => dorm.dormId === editingId)
  const canShowDormForm = isOwner && (editingId === null || (editingDorm && ownsDorm(editingDorm)))
  const hasMap = items.some(hasCoordinates)
  const hasPriceData = items.some((dorm) => hasNumber(dorm.basePrice))
  const hasDistanceData = items.some((dorm) => hasNumber(dorm.distanceToCampusKm))
  const hasWifiData = items.some((dorm) => wifiStatus(dorm) !== null)
  const selectedDorm = filteredItems.find((dorm) => String(dorm.dormId) === String(selectedDormId))
    || filteredItems.find(hasCoordinates)
    || filteredItems[0]
  const filterChips = [
    { key: 'under-3000', label: 'Under 3,000', visible: hasPriceData, active: maxPrice === '3000' },
    {
      key: 'near-campus',
      label: 'Near campus',
      visible: hasDistanceData,
      active: activeFilters.includes('near-campus'),
    },
    { key: 'wifi', label: 'With WiFi', visible: hasWifiData, active: activeFilters.includes('wifi') },
  ].filter((chip) => chip.visible)

  return (
    <section className="dorms-page">
      <header className="dorms-heading">
        <h2>Find your home near campus</h2>
        <p>Explore places to live that fit your budget and study routine.</p>
      </header>
      {error && <div className="error">{error}</div>}

      <div className="dorm-search-row">
        <form className="dorm-search-bar" onSubmit={(event) => event.preventDefault()}>
          <label className="dorm-search-field">
            <Search size={19} aria-hidden="true" />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search by dorm name or area"
              aria-label="Search by dorm name or area"
            />
          </label>
          <label className="dorm-sort-field">
            <span className="sr-only">Sort dorms</span>
            <select value={priceSort} onChange={(event) => setPriceSort(event.target.value)}>
              <option value="">Recommended</option>
              <option value="price-ascending">Price: low to high</option>
              <option value="price-descending">Price: high to low</option>
            </select>
          </label>
        </form>
        {hasMap && (
          <button
            type="button"
            className={`dorm-map-toggle${view === 'map' ? ' active' : ''}`}
            aria-pressed={view === 'map'}
            onClick={() => setView((current) => current === 'map' ? 'list' : 'map')}
          >
            {view === 'map' ? <List size={17} aria-hidden="true" /> : <MapPin size={17} aria-hidden="true" />}
            {view === 'map' ? 'List' : 'Map'}
          </button>
        )}
      </div>

      {filterChips.length > 0 && (
        <div className="dorm-filter-chips" aria-label="Filter dorms">
          {filterChips.map((chip) => (
            <button
              type="button"
              key={chip.key}
              className={`dorm-filter-chip${chip.active ? ' active' : ''}`}
              aria-pressed={chip.active}
              onClick={() => toggleFilter(chip.key)}
            >
              {chip.label}
            </button>
          ))}
        </div>
      )}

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

      {loading && <p className="dorm-loading" role="status">Loading dorms...</p>}
      <div className={`dorm-layout${hasMap ? ' has-map' : ''}${view === 'map' ? ' mobile-map' : ''}`}>
        <div className="dorm-list-pane">
          {filteredItems.length > 0 ? (
            <div className="dorm-card-grid">
              {filteredItems.map((dorm) => {
                const isSaved = savedIds.includes(dorm.dormId)
                const isSelected = selectedDorm && String(selectedDorm.dormId) === String(dorm.dormId)
                const photo = dorm.photoUrl || dorm.imageUrl || dorm.photo
                return (
                  <article
                    className={`dorm-card${isSelected ? ' is-selected' : ''}`}
                    key={dorm.dormId}
                    tabIndex={0}
                    aria-label={`${dorm.name}. Select to show on the map.`}
                    aria-current={isSelected ? 'true' : undefined}
                    onClick={() => setSelectedDormId(dorm.dormId)}
                    onKeyDown={(event) => {
                      if (event.target === event.currentTarget && (event.key === 'Enter' || event.key === ' ')) {
                        event.preventDefault()
                        setSelectedDormId(dorm.dormId)
                      }
                    }}
                  >
                    <div className="dorm-card-image-wrap">
                      {photo ? (
                        <img
                          className="dorm-card-image"
                          src={photo}
                          alt={`${dorm.name} dorm`}
                          loading="lazy"
                        />
                      ) : (
                        <div className="dorm-no-photo" role="img" aria-label="No dorm photo available">
                          <Home size={38} strokeWidth={1.4} aria-hidden="true" />
                        </div>
                      )}
                      <span className="dorm-new-badge">New</span>
                      {user?.role === 'STUDENT' && (
                        <button
                          type="button"
                          className={`dorm-save-button${isSaved ? ' saved' : ''}`}
                          aria-label={isSaved ? `Remove ${dorm.name} from saved dorms` : `Save ${dorm.name}`}
                          aria-pressed={isSaved}
                          onClick={(event) => {
                            event.stopPropagation()
                            onToggleSaved(dorm.dormId)
                          }}
                        >
                          <Heart size={20} fill={isSaved ? 'currentColor' : 'none'} aria-hidden="true" />
                        </button>
                      )}
                    </div>
                    <div className="dorm-card-content">
                      <h3>{dorm.name}</h3>
                      <p className="dorm-location">{dorm.address}</p>
                      <p className="dorm-card-price">
                        {dorm.basePrice == null
                          ? 'Price not listed'
                          : `₱${Number(dorm.basePrice).toLocaleString('en-PH')} / month`}
                      </p>
                      <p className="dorm-card-distance">
                        <MapPin size={15} aria-hidden="true" />
                        {dorm.distanceToCampusKm == null
                          ? 'Distance unavailable'
                          : `${dorm.distanceToCampusKm} km to campus`}
                      </p>
                      <div className="dorm-card-actions">
                        {user?.role === 'STUDENT' && dorm.ownerId && (
                          <button
                            type="button"
                            className="dorm-action-button dorm-message-button"
                            onClick={(event) => {
                              event.stopPropagation()
                              setChatDorm(dorm)
                            }}
                          >
                            Message owner
                          </button>
                        )}
                        {isOwner && ownsDorm(dorm) && (
                          <div className="dorm-card-owner-actions">
                            <button
                              type="button"
                              className="btn small"
                              onClick={(event) => {
                                event.stopPropagation()
                                onEdit(dorm)
                              }}
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              className="btn small danger"
                              onClick={(event) => {
                                event.stopPropagation()
                                onDelete(dorm.dormId)
                              }}
                            >
                              Delete
                            </button>
                          </div>
                        )}
                      </div>
                    </div>
                  </article>
                )
              })}
            </div>
          ) : (
            !loading && <div className="dorm-empty-state">No dorms match your search</div>
          )}
        </div>

        {hasMap && (
          <aside className="dorm-map-pane" aria-label="Dorm map">
            <div className="dorm-map-card">
              <div className="dorm-map-heading">
                <h3>Map view</h3>
                <p>{selectedDorm?.name || 'Choose a dorm to see its location'}</p>
              </div>
              {selectedDorm && hasCoordinates(selectedDorm) ? (
                <iframe
                  title={`Map showing ${selectedDorm.name}`}
                  src={dormMapUrl(selectedDorm)}
                  loading="lazy"
                  referrerPolicy="no-referrer-when-downgrade"
                />
              ) : (
                <div className="dorm-map-empty">Coordinates are unavailable for this dorm.</div>
              )}
            </div>
          </aside>
        )}
      </div>
      <footer className="dorms-footer">EduNest | Housing near campus</footer>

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
