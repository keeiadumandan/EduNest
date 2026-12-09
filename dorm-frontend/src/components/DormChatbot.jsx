import { useEffect, useRef, useState } from 'react'
import { askChatbot, errorMessage } from '../api.js'
import AiBadge from './AiBadge.jsx'
import Icon from './Icon.jsx'

const GREETING = {
  role: 'assistant',
  content: "Hi! I'm Nestor, your dorm assistant. Ask me things like \"Which dorms are quiet and under 5,000?\" or \"Where is the best place to study?\"",
}

// Replies mark dorms as "[dorm:12]"; show just the name and keep the tag out of the text.
const stripTags = (text) => text.replace(/\s*\[dorm:\d+]/g, '')

export default function DormChatbot() {
  const [open, setOpen] = useState(false)
  const [messages, setMessages] = useState([GREETING])
  const [input, setInput] = useState('')
  const [thinking, setThinking] = useState(false)
  const [error, setError] = useState('')
  const [lastAi, setLastAi] = useState(null)
  const bottomRef = useRef(null)

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: 'end' })
  }, [messages, thinking, open])

  async function submit(event) {
    event.preventDefault()
    const question = input.trim()
    if (!question || thinking) return
    const next = [...messages, { role: 'user', content: question }]
    setMessages(next)
    setInput('')
    setThinking(true)
    setError('')
    try {
      // The greeting is UI-only; the conversation sent to the API starts with the user's first message.
      const response = await askChatbot(next.filter((message) => message !== GREETING))
      setMessages([...next, { role: 'assistant', content: response.reply }])
      setLastAi(response.aiGenerated)
    } catch (requestError) {
      setError(errorMessage(requestError, 'Nestor could not answer right now.'))
    } finally {
      setThinking(false)
    }
  }

  return (
    <div className="chatbot">
      {open && (
        <section className="chatbot-panel" role="dialog" aria-label="Dorm assistant">
          <header className="chatbot-header">
            <span className="chatbot-avatar" aria-hidden="true"><Icon name="sparkles" size={16} /></span>
            <span className="chatbot-title">
              <strong>Nestor</strong>
              <small>Dorm assistant</small>
            </span>
            {lastAi !== null && <AiBadge ai={lastAi} />}
            <button className="icon-button" onClick={() => setOpen(false)} aria-label="Close assistant"><Icon name="x" /></button>
          </header>
          <div className="chatbot-messages" aria-live="polite">
            {messages.map((message, index) => (
              <p key={index} className={message.role === 'user' ? 'bubble mine' : 'bubble'}>
                {stripTags(message.content)}
              </p>
            ))}
            {thinking && <p className="bubble typing-indicator"><span className="typing-dots"><i /><i /><i /></span></p>}
            {error && <p className="error" role="alert">{error}</p>}
            <div ref={bottomRef} />
          </div>
          <form className="chatbot-compose" onSubmit={submit}>
            <input
              value={input}
              onChange={(event) => setInput(event.target.value)}
              placeholder="Ask about dorms…"
              maxLength={2000}
              aria-label="Your question"
            />
            <button className="icon-button send-button" type="submit" disabled={thinking || !input.trim()} aria-label="Send">
              <Icon name="send" size={16} />
            </button>
          </form>
        </section>
      )}
      <button
        className={open ? 'chatbot-toggle open' : 'chatbot-toggle'}
        onClick={() => setOpen(!open)}
        aria-expanded={open}
        aria-label={open ? 'Close dorm assistant' : 'Open dorm assistant'}
      >
        <Icon name={open ? 'x' : 'message'} size={20} />
        {!open && <span>Ask Nestor</span>}
      </button>
    </div>
  )
}
