import { useCallback, useEffect, useState } from 'react'
import { errorMessage, getAiRecommendations } from '../api.js'
import AiBadge from './AiBadge.jsx'
import DormCard from './DormCard.jsx'
import DormDetails from './DormDetails.jsx'
import Icon from './Icon.jsx'

export default function AiRecommendations({ user }) {
  const [result, setResult] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [detailsId, setDetailsId] = useState(null)
  const closeDetails = useCallback(() => setDetailsId(null), [])

  async function load() {
    setLoading(true)
    setError('')
    try {
      setResult(await getAiRecommendations())
    } catch (requestError) {
      setError(errorMessage(requestError, 'Could not load recommendations.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { load() }, [])

  return (
    <section>
      <div className="section-heading">
        <div>
          <h1 className="display-title">Picked <strong>Just For You</strong></h1>
          <p className="lead">
            Recommendations that weigh your learning style, study hours and what other students say.
          </p>
        </div>
        <button className="btn dark" onClick={load} disabled={loading}>
          <Icon name="refresh" size={15} />
          {loading ? 'Thinking…' : 'Refresh'}
        </button>
      </div>
      {error && <div className="error" role="alert">{error}</div>}
      {loading && <p className="ai-loading">Finding the best dorms for you…</p>}
      {!loading && result && (
        <>
          <div className="ai-summary">
            <AiBadge ai={result.aiGenerated} />
            <p>{result.summary}</p>
          </div>
          {result.recommendations.length === 0 && <div className="empty-state">No dorms are available to recommend yet.</div>}
          <div className="pick-grid">
            {result.recommendations.map((pick, index) => (
              <div className="pick" key={pick.dorm.dormId}>
                <DormCard
                  dorm={pick.dorm}
                  badge={`#${index + 1} · ${pick.matchScore}% match`}
                  onOpen={() => setDetailsId(pick.dorm.dormId)}
                />
                <div className="pick-notes">
                  <p className="ai-reason">{pick.reason}</p>
                  {pick.highlights.length > 0 && (
                    <ul className="pill-list good">
                      {pick.highlights.map((item) => <li key={item}>{item}</li>)}
                    </ul>
                  )}
                  {pick.concerns.length > 0 && (
                    <ul className="pill-list warn">
                      {pick.concerns.map((item) => <li key={item}>{item}</li>)}
                    </ul>
                  )}
                </div>
              </div>
            ))}
          </div>
        </>
      )}
      {detailsId !== null && <DormDetails dormId={detailsId} user={user} onClose={closeDetails} />}
    </section>
  )
}
