import { useEffect, useState } from 'react'
import Chat from './Chat.jsx'
import { getOwnerInquiries } from '../api.js'

export default function OwnerInquiries({ user }) {
  const [conversations, setConversations] = useState([])
  const [selected, setSelected] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  async function loadInquiries() {
    try {
      setConversations(await getOwnerInquiries())
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not load inquiries.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { loadInquiries() }, [])

  return (
    <section>
      <h2>Inquiries</h2>
      {error && <div className="error" role="alert">{error}</div>}
      {loading && <p>Loading inquiries…</p>}
      {!loading && conversations.length === 0 && <p>No student inquiries yet.</p>}
      <div className="inquiry-list">
        {conversations.map((conversation) => (
          <button
            className="inquiry-card"
            key={`${conversation.dormId}-${conversation.studentId}`}
            onClick={() => setSelected(conversation)}
          >
            <span className="inquiry-card-heading">
              <strong>{conversation.studentName}</strong>
              <span>{new Date(conversation.lastMessageAt).toLocaleString()}</span>
            </span>
            <span className="muted">{conversation.dormName}</span>
            <span className="inquiry-preview">{conversation.lastMessage}</span>
          </button>
        ))}
      </div>
      {selected && (
        <Chat
          dormId={selected.dormId}
          dormName={`${selected.dormName} — ${selected.studentName}`}
          studentId={selected.studentId}
          user={user}
          onClose={() => {
            setSelected(null)
            loadInquiries()
          }}
        />
      )}
    </section>
  )
}
