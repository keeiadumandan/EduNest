import { useEffect, useState } from 'react'
import { getMyMatches } from '../api.js'

export default function MyMatches({ matchCheckError = '' }) {
  const [matches, setMatches] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    getMyMatches()
      .then(setMatches)
      .catch((requestError) => {
        setError(requestError.response?.data?.detail || 'Could not load your matches.')
      })
      .finally(() => setLoading(false))
  }, [])

  return (
    <section>
      <h2>My Matches</h2>
      <p className="muted">Dorms are ranked against your saved budget, distance, noise, and study-space preferences.</p>
      {!matchCheckError && error && <div className="error" role="alert">{error}</div>}
      {loading && <p>Loading matches…</p>}
      {!loading && !error && matches.length === 0 && <p>No dorms are available to match yet.</p>}
      <div className="dorm-card-grid">
        {matches.map(({ dorm, matchScore }, index) => (
          <article className="dorm-card" key={dorm.dormId}>
            <div className="dorm-card-heading">
              <div>
                <p className="match-rank">#{index + 1} match</p>
                <h3>{dorm.name}</h3>
                <p className="dorm-location">{dorm.address}</p>
              </div>
              <strong className="match-score">{matchScore}%</strong>
            </div>
            <dl className="dorm-card-details">
              <div><dt>Monthly price</dt><dd>{dorm.basePrice ?? 'Not listed'}</dd></div>
              <div><dt>Distance</dt><dd>{dorm.distanceToCampusKm ?? 'Not listed'} km</dd></div>
              <div><dt>Noise level</dt><dd>{dorm.overallNoiseLevel || 'Not listed'}</dd></div>
            </dl>
          </article>
        ))}
      </div>
    </section>
  )
}
