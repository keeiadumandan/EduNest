import { useEffect, useState } from 'react'
import { api, errorMessage, getReviewAnalysis } from '../api.js'
import AiBadge from './AiBadge.jsx'

const SENTIMENT_LABELS = { POSITIVE: 'Mostly positive', MIXED: 'Mixed', NEGATIVE: 'Mostly negative', NONE: 'No reviews' }

export default function ReviewInsights() {
  const [dorms, setDorms] = useState([])
  const [dormId, setDormId] = useState('')
  const [analysis, setAnalysis] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    api.list('dorms')
      .then((list) => {
        setDorms(list)
        if (list.length > 0) setDormId(String(list[0].dormId))
      })
      .catch((requestError) => setError(errorMessage(requestError, 'Could not load dorms.')))
  }, [])

  useEffect(() => {
    if (!dormId) return
    setLoading(true)
    setError('')
    getReviewAnalysis(dormId)
      .then(setAnalysis)
      .catch((requestError) => setError(errorMessage(requestError, 'Could not analyse reviews.')))
      .finally(() => setLoading(false))
  }, [dormId])

  return (
    <section>
      <h2>Review Insights</h2>
      <p className="muted">An AI summary of what students say about each dorm.</p>
      {error && <div className="error" role="alert">{error}</div>}
      <label className="inline-field">
        Dorm
        <select value={dormId} onChange={(event) => setDormId(event.target.value)}>
          {dorms.map((dorm) => <option key={dorm.dormId} value={dorm.dormId}>{dorm.name}</option>)}
        </select>
      </label>
      {loading && <p className="ai-loading">Reading the reviews…</p>}
      {!loading && analysis && (
        <article className="insight-card">
          <header className="insight-header">
            <div>
              <h3>{analysis.dormName}</h3>
              <p className="muted">{analysis.reviewCount} review{analysis.reviewCount === 1 ? '' : 's'}</p>
            </div>
            <div className="insight-tags">
              <span className={`sentiment ${analysis.sentiment.toLowerCase()}`}>
                {SENTIMENT_LABELS[analysis.sentiment] ?? analysis.sentiment}
              </span>
              <AiBadge ai={analysis.aiGenerated} />
            </div>
          </header>
          {analysis.reviewCount > 0 && (
            <dl className="insight-stats">
              <div><dt>Avg. noise rating</dt><dd>{analysis.averageNoiseRating ?? '—'}/5</dd></div>
              <div><dt>Avg. study-friendly rating</dt><dd>{analysis.averageStudyFriendlyRating ?? '—'}/5</dd></div>
            </dl>
          )}
          <p className="ai-reason">{analysis.summary}</p>
          <div className="insight-columns">
            {analysis.pros.length > 0 && (
              <div>
                <h4>Students like</h4>
                <ul className="pill-list good">{analysis.pros.map((item) => <li key={item}>{item}</li>)}</ul>
              </div>
            )}
            {analysis.cons.length > 0 && (
              <div>
                <h4>Watch out for</h4>
                <ul className="pill-list warn">{analysis.cons.map((item) => <li key={item}>{item}</li>)}</ul>
              </div>
            )}
          </div>
          {analysis.themes.length > 0 && (
            <>
              <h4>Recurring topics</h4>
              <ul className="pill-list">{analysis.themes.map((item) => <li key={item}>{item}</li>)}</ul>
            </>
          )}
        </article>
      )}
    </section>
  )
}
