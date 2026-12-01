import { useEffect, useState } from 'react'
import { getConversation, sendMessage } from '../api.js'

export default function Chat({ dormId, dormName, user, studentId, onClose }) {
  const [messages, setMessages] = useState([])
  const [content, setContent] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const isOwner = user?.role === 'OWNER'

  async function loadMessages() {
    setLoading(true)
    try {
      setMessages(await getConversation(dormId, isOwner ? studentId : undefined))
      setError('')
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not load messages.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadMessages()
  }, [dormId, studentId, isOwner])

  async function submit(event) {
    event.preventDefault()
    if (!content.trim() || sending) return
    setSending(true)
    setError('')
    try {
      await sendMessage({
        dormId,
        ...(isOwner ? { receiverId: studentId } : {}),
        content: content.trim(),
      })
      setContent('')
      await loadMessages()
    } catch (requestError) {
      setError(requestError.response?.data?.detail || 'Could not send this message.')
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="modal-backdrop" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onClose()
    }}>
      <section className="chat-modal" role="dialog" aria-modal="true" aria-labelledby="chat-title">
        <header className="chat-header">
          <div>
            <h2 id="chat-title">{isOwner ? 'Inquiry' : 'Message Owner'}</h2>
            <p className="dorm-location">{dormName}</p>
          </div>
          <button type="button" className="btn small" onClick={onClose} aria-label="Close chat">Close</button>
        </header>
        {error && <div className="error" role="alert">{error}</div>}
        <div className="chat-messages" aria-live="polite">
          {loading && <p>Loading messages…</p>}
          {!loading && messages.length === 0 && <p className="muted">Start the conversation with a message.</p>}
          {messages.map((message) => (
            <article
              className={message.senderId === user.id ? 'chat-message mine' : 'chat-message'}
              key={message.messageId}
            >
              <div className="chat-message-meta">
                <strong>{message.senderName}</strong>
                <time dateTime={message.timestamp}>{new Date(message.timestamp).toLocaleString()}</time>
              </div>
              <p>{message.content}</p>
            </article>
          ))}
        </div>
        <form className="chat-compose" onSubmit={submit}>
          <label>
            Message
            <textarea
              value={content}
              onChange={(event) => setContent(event.target.value)}
              maxLength={4000}
              rows={3}
              required
            />
          </label>
          <button className="btn primary" type="submit" disabled={sending || !content.trim()}>
            {sending ? 'Sending…' : 'Send'}
          </button>
        </form>
      </section>
    </div>
  )
}
