import { useEffect, useRef, useState } from 'react'
import { getNotifications, getUnreadCount, markAllNotificationsRead, markNotificationRead } from '../api.js'
import { subscribe } from '../live.js'
import Icon from './Icon.jsx'

export default function NotificationBell({ onOpenNotification }) {
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState([])
  const [unread, setUnread] = useState(0)
  const [toast, setToast] = useState(null)
  const wrapperRef = useRef(null)
  const toastTimer = useRef(null)

  useEffect(() => {
    getUnreadCount().then(setUnread).catch(() => {})
    const offNotification = subscribe('notification', (notification) => {
      setItems((current) => [notification, ...current.filter((item) => item.notificationId !== notification.notificationId)])
      setToast(notification)
      clearTimeout(toastTimer.current)
      toastTimer.current = setTimeout(() => setToast(null), 5000)
    })
    const offCount = subscribe('unread-count', ({ count }) => setUnread(count))
    return () => {
      offNotification()
      offCount()
      clearTimeout(toastTimer.current)
    }
  }, [])

  useEffect(() => {
    if (!open) return
    getNotifications().then(setItems).catch(() => {})
    const close = (event) => {
      if (!wrapperRef.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [open])

  async function openItem(item) {
    if (!item.read) {
      await markNotificationRead(item.notificationId).catch(() => {})
      setItems((current) => current.map((n) => (n.notificationId === item.notificationId ? { ...n, read: true } : n)))
      setUnread((count) => Math.max(0, count - 1))
    }
    setOpen(false)
    setToast(null)
    onOpenNotification?.(item)
  }

  async function readAll() {
    await markAllNotificationsRead().catch(() => {})
    setItems((current) => current.map((n) => ({ ...n, read: true })))
    setUnread(0)
  }

  return (
    <div className="notification-bell" ref={wrapperRef}>
      <button
        className="icon-button bell-button"
        onClick={() => setOpen(!open)}
        aria-label={`Notifications${unread ? `, ${unread} unread` : ''}`}
        aria-expanded={open}
      >
        <Icon name="bell" size={19} />{unread > 0 && <span className="bell-count">{unread > 99 ? '99+' : unread}</span>}
      </button>
      {open && (
        <div className="notification-panel" role="menu">
          <header>
            <strong>Notifications</strong>
            {unread > 0 && <button className="link-button" onClick={readAll}>Mark all read</button>}
          </header>
          {items.length === 0 && (
            <div className="notification-empty">
              <Icon name="check" size={20} />
              <p>You're all caught up.</p>
            </div>
          )}
          <ul>
            {items.map((item) => (
              <li key={item.notificationId}>
                <button className={item.read ? 'notification-item' : 'notification-item unread'} onClick={() => openItem(item)}>
                  <span className={`notification-type ${item.type.toLowerCase()}`}><Icon name={item.type === 'MATCH' ? 'home' : 'mail'} size={16} /></span>
                  <span>
                    <strong>{item.title}</strong>
                    {item.body && <span className="notification-body">{item.body}</span>}
                    <time dateTime={item.createdAt}>{new Date(item.createdAt).toLocaleString()}</time>
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
      {toast && !open && (
        <button className="notification-toast" onClick={() => openItem(toast)} role="status">
          <span className={`notification-type ${toast.type.toLowerCase()}`}><Icon name={toast.type === 'MATCH' ? 'home' : 'mail'} size={16} /></span>
          <span>
            <strong>{toast.title}</strong>
            {toast.body && <span>{toast.body}</span>}
          </span>
        </button>
      )}
    </div>
  )
}
