import { useCallback, useEffect, useState } from 'react'
import { getMyMatches } from '../api.js'
import DormCard from './DormCard.jsx'
import DormDetails from './DormDetails.jsx'

export default function MyMatches({ user }) {
  const [matches, setMatches] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [detailsId, setDetailsId] = useState(null)
  const closeDetails = useCallback(() => setDetailsId(null), [])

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
      <h1 className="display-title">Your <strong>Best Matches</strong></h1>
      <p className="lead">Dorms ranked against your budget, distance, noise and study-space preferences.</p>
      {error && <div className="error" role="alert">{error}</div>}
      {loading && <p className="ai-loading">Loading matches…</p>}
      {!loading && !error && matches.length === 0 && <div className="empty-state">No dorms are available to match yet.</div>}
      <div className="photo-grid">
        {matches.map(({ dorm, matchScore }, index) => (
          <DormCard
            key={dorm.dormId}
            dorm={dorm}
            badge={`#${index + 1} · ${matchScore}% match`}
            onOpen={() => setDetailsId(dorm.dormId)}
          />
        ))}
      </div>
      {detailsId !== null && <DormDetails dormId={detailsId} user={user} onClose={closeDetails} />}
    </section>
  )
}
