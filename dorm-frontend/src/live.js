// Real-time connection to the backend (Server-Sent Events over fetch, so the JWT header can be sent).
// Events: "message", "typing", "notification", "unread-count", "connected".

const listeners = new Map()
let controller = null
let retryTimer = null
let retryDelay = 1000

export function subscribe(eventName, handler) {
  if (!listeners.has(eventName)) listeners.set(eventName, new Set())
  listeners.get(eventName).add(handler)
  return () => listeners.get(eventName)?.delete(handler)
}

function emit(eventName, data) {
  listeners.get(eventName)?.forEach((handler) => {
    try {
      handler(data)
    } catch (error) {
      console.error(`Live "${eventName}" handler failed`, error)
    }
  })
}

export function connectLive() {
  if (controller) return
  const token = localStorage.getItem('edunest.token')
  if (!token) return
  controller = new AbortController()
  const current = controller

  fetch('/api/live/stream', {
    headers: { Authorization: `Bearer ${token}`, Accept: 'text/event-stream' },
    signal: current.signal,
  })
    .then(async (response) => {
      if (!response.ok || !response.body) throw new Error(`Live stream failed (${response.status})`)
      retryDelay = 1000
      const reader = response.body.pipeThrough(new TextDecoderStream()).getReader()
      let buffer = ''
      for (;;) {
        const { value, done } = await reader.read()
        if (done) break
        buffer += value
        const blocks = buffer.split(/\r?\n\r?\n/)
        buffer = blocks.pop()
        blocks.forEach(parseEvent)
      }
      throw new Error('Live stream closed')
    })
    .catch(() => {
      if (current.signal.aborted) return
      controller = null
      // Reconnect with back-off (1 s, 2 s, 4 s … up to 30 s).
      retryTimer = setTimeout(connectLive, retryDelay)
      retryDelay = Math.min(retryDelay * 2, 30000)
    })
}

function parseEvent(block) {
  let eventName = 'message'
  const dataLines = []
  for (const line of block.split(/\r?\n/)) {
    if (line.startsWith(':')) continue // heartbeat comment
    if (line.startsWith('event:')) eventName = line.slice(6).trim()
    else if (line.startsWith('data:')) dataLines.push(line.slice(5).replace(/^ /, ''))
  }
  if (dataLines.length === 0) return
  const raw = dataLines.join('\n')
  try {
    emit(eventName, JSON.parse(raw))
  } catch {
    emit(eventName, raw)
  }
}

export function disconnectLive() {
  clearTimeout(retryTimer)
  controller?.abort()
  controller = null
  retryDelay = 1000
}
