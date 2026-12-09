import { useEffect, useRef, useState } from 'react'
import { errorMessage, getConversation, getPresence, sendMessage, sendTyping } from '../api.js'
import { subscribe } from '../live.js'
import Icon from './Icon.jsx'

const TYPING_SEND_INTERVAL_MS = 2500
const TYPING_VISIBLE_MS = 4000

export default function Chat({ dormId, dormName, user, studentId, onClose }) {
  const [messages, setMessages] = useState([])
  const [content, setContent] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const [typingName, setTypingName] = useState('')
  const [online, setOnline] = useState(false)
  const isOwner = user?.role === 'OWNER'
  const lastTypingSent = useRef(0)
  const typingTimer = useRef(null)
  const bottomRef = useRef(null)

  // The student's id identifies the conversation on both sides.
  const conversationStudentId = isOwner ? studentId : user.id
  const belongsHere = (message) =>
    message.dormId === dormId
    && (message.senderId === conversationStudentId || message.receiverId === conversationStudentId)

  async function loadMessages() {
    setLoading(true)
    try {
      setMessages(await getConversation(dormId, isOwner ? studentId : undefined))
      setError('')
    } catch (requestError) {
      setError(errorMessage(requestError, 'Could not load messages.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadMessages()
    getPresence(dormId, isOwner ? studentId : undefined).then(setOnline).catch(() => setOnline(false))
  }, [dormId, studentId, isOwner])

  // Live updates: new messages and typing indicators arrive without refreshing.
  useEffect(() => {
    const offMessage = subscribe('message', (message) => {
      if (!belongsHere(message)) return
      setMessages((current) =>
        current.some((existing) => existing.messageId === message.messageId) ? current : [...current, message])
      if (message.senderId !== user.id) {
        setTypingName('')
        setOnline(true)
      }
    })
    const offTyping = subscribe('typing', (typing) => {
      if (typing.dormId !== dormId || typing.studentId !== conversationStudentId || typing.userId === user.id) return
      setTypingName(typing.name || 'Someone')
      setOnline(true)
      clearTimeout(typingTimer.current)
      typingTimer.current = setTimeout(() => setTypingName(''), TYPING_VISIBLE_MS)
    })
    return () => {
      offMessage()
      offTyping()
      clearTimeout(typingTimer.current)
    }
  }, [dormId, conversationStudentId, user.id])

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: 'end' })
  }, [messages, typingName])

  function onType(event) {
    setContent(event.target.value)
    const now = Date.now()
    if (event.target.value.trim() && now - lastTypingSent.current > TYPING_SEND_INTERVAL_MS) {
      lastTypingSent.current = now
      sendTyping({ dormId, studentId: isOwner ? studentId : undefined, name: user.firstName || user.email })
        .catch(() => {})
    }
  }

  async function submit(event) {
    event.preventDefault()
    if (!content.trim() || sending) return
    setSending(true)
    setError('')
    try {
      const saved = await sendMessage({
        dormId,
        ...(isOwner ? { receiverId: studentId } : {}),
        content: content.trim(),
      })
      setMessages((current) =>
        current.some((existing) => existing.messageId === saved.messageId) ? current : [...current, saved])
      setContent('')
      lastTypingSent.current = 0
    } catch (requestError) {
      setError(errorMessage(requestError, 'Could not send this message.'))
    } finally {
      setSending(false)
    }
  }

  function onKeyDown(event) {
    if (event.key === 'Enter' && !event.shiftKey) submit(event)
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
            <p className={online ? 'presence online' : 'presence'}>
              <span className="presence-dot" aria-hidden="true" />
              {online ? 'Online now' : 'Offline — they will see your message later'}
            </p>
          </div>
          <button type="button" className="icon-button" onClick={onClose} aria-label="Close chat"><Icon name="x" /></button>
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
          {typingName && (
            <p className="typing-indicator" aria-live="polite">
              <span className="typing-dots" aria-hidden="true"><i /><i /><i /></span>
              {typingName} is typing…
            </p>
          )}
          <div ref={bottomRef} />
        </div>
        <form className="chat-compose" onSubmit={submit}>
          <label>
            Message
            <textarea
              value={content}
              onChange={onType}
              onKeyDown={onKeyDown}
              maxLength={4000}
              rows={3}
              placeholder="Type a message — Enter to send, Shift+Enter for a new line"
              required
            />
          </label>
          <button className="btn primary" type="submit" disabled={sending || !content.trim()}>
            <Icon name="send" size={15} />
            {sending ? 'Sending…' : 'Send'}
          </button>
        </form>
      </section>
    </div>
  )
}
