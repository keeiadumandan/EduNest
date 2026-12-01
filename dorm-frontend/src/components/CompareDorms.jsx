import { useEffect, useState } from 'react'
import { getSavedDorms, removeSavedDorm } from '../api.js'

export default function CompareDorms() {
  const [savedDorms, setSavedDorms] = useState([])
  const [selectedIds, setSelectedIds] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  async function loadSavedDorms() {
    try {
      const dorms = await getSavedDorms()
      setSavedDorms(dorms)
      setSelectedIds((current) => {
        const stillSaved = current.filter((id) => dorms.some((dorm) => dorm.dormId === id))
        return stillSaved.length ? stillSaved.slice(0, 3) : dorms.slice(0, 3).map((dorm) => dorm.dormId)
      })
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not load saved dorms.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { loadSavedDorms() }, [])

  function toggleSelected(dormId) {
    setSelectedIds((current) => {
      if (current.includes(dormId)) return current.filter((id) => id !== dormId)
      if (current.length === 3) return current
      return [...current, dormId]
    })
  }

  async function unsave(dormId) {
    try {
      await removeSavedDorm(dormId)
      setSavedDorms((current) => current.filter((dorm) => dorm.dormId !== dormId))
      setSelectedIds((current) => current.filter((id) => id !== dormId))
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not remove the saved dorm.')
    }
  }

  const selected = selectedIds
    .map((id) => savedDorms.find((dorm) => dorm.dormId === id))
    .filter(Boolean)

  return (
    <section>
      <h2>Compare saved dorms</h2>
      <p className="muted">Choose up to three saved dorms to compare prices, locations, and amenities.</p>
      {error && <div className="error" role="alert">{error}</div>}
      {loading && <p>Loading saved dorms…</p>}
      {!loading && savedDorms.length === 0 && (
        <p>No saved dorms yet. Save a dorm from the Dorms tab to compare it here.</p>
      )}
      {!loading && savedDorms.length > 0 && (
        <>
          <div className="saved-dorm-list">
            {savedDorms.map((dorm) => (
              <div className="saved-dorm-choice" key={dorm.dormId}>
                <label>
                  <input
                    type="checkbox"
                    checked={selectedIds.includes(dorm.dormId)}
                    disabled={!selectedIds.includes(dorm.dormId) && selectedIds.length >= 3}
                    onChange={() => toggleSelected(dorm.dormId)}
                  />
                  {dorm.name}
                </label>
                <button className="btn small danger" onClick={() => unsave(dorm.dormId)}>Remove</button>
              </div>
            ))}
          </div>
          {selected.length > 0 && (
            <div className="compare-wrap">
              <table className="compare-table">
                <thead>
                  <tr>
                    <th>Details</th>
                    {selected.map((dorm) => <th key={dorm.dormId}>{dorm.name}</th>)}
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <th scope="row">Location</th>
                    {selected.map((dorm) => <td key={dorm.dormId}>{dorm.address || 'Not listed'}</td>)}
                  </tr>
                  <tr>
                    <th scope="row">Monthly price</th>
                    {selected.map((dorm) => <td key={dorm.dormId}>{dorm.basePrice ?? 'Not listed'}</td>)}
                  </tr>
                  <tr>
                    <th scope="row">Distance to campus</th>
                    {selected.map((dorm) => <td key={dorm.dormId}>{dorm.distanceToCampusKm ?? 'Not listed'} km</td>)}
                  </tr>
                  <tr>
                    <th scope="row">Noise level</th>
                    {selected.map((dorm) => <td key={dorm.dormId}>{dorm.overallNoiseLevel || 'Not listed'}</td>)}
                  </tr>
                  <tr>
                    <th scope="row">Amenities</th>
                    {selected.map((dorm) => (
                      <td key={dorm.dormId}>
                        {dorm.amenities?.length
                          ? <ul>{dorm.amenities.map((amenity) => <li key={amenity}>{amenity}</li>)}</ul>
                          : 'No amenities listed'}
                      </td>
                    ))}
                  </tr>
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </section>
  )
}
