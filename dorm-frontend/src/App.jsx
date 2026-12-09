import { useEffect, useState } from 'react'
import Login from './components/Login.jsx'
import Register from './components/Register.jsx'
import DormList from './components/DormList.jsx'
import StudentList from './components/StudentList.jsx'
import RoomList from './components/RoomList.jsx'
import PreferenceList from './components/PreferenceList.jsx'
import ReviewList from './components/ReviewList.jsx'
import MyMatches from './components/MyMatches.jsx'
import CompareDorms from './components/CompareDorms.jsx'
import OwnerInquiries from './components/OwnerInquiries.jsx'
import StudyTracker from './components/StudyTracker.jsx'
import AiRecommendations from './components/AiRecommendations.jsx'
import ReviewInsights from './components/ReviewInsights.jsx'
import DormChatbot from './components/DormChatbot.jsx'
import NotificationBell from './components/NotificationBell.jsx'
import Chat from './components/Chat.jsx'
import Icon from './components/Icon.jsx'
import { clearAuthSession } from './api.js'
import { connectLive, disconnectLive } from './live.js'

const TABS = [
  { key: 'dorms', label: 'Browse Dorms', group: 'Discover', icon: 'building', Component: DormList },
  { key: 'ai-picks', label: 'AI Picks', group: 'Discover', icon: 'sparkles', Component: AiRecommendations, studentOnly: true },
  { key: 'matches', label: 'My Matches', group: 'Discover', icon: 'target', Component: MyMatches, studentOnly: true },
  { key: 'compare', label: 'Compare', group: 'Discover', icon: 'columns', Component: CompareDorms, studentOnly: true },
  { key: 'reviews', label: 'Reviews', group: 'Community', icon: 'star', Component: ReviewList },
  { key: 'review-insights', label: 'Review Insights', group: 'Community', icon: 'chart', Component: ReviewInsights },
  { key: 'inquiries', label: 'Inquiries', group: 'Community', icon: 'inbox', Component: OwnerInquiries, ownerOnly: true },
  { key: 'preferences', label: 'Preferences', group: 'Workspace', icon: 'sliders', Component: PreferenceList },
  { key: 'study-tracker', label: 'Study Tracker', group: 'Workspace', icon: 'book', Component: StudyTracker, studentOnly: true },
  { key: 'rooms', label: 'Rooms', group: 'Workspace', icon: 'door', Component: RoomList },
  { key: 'students', label: 'Students', group: 'Workspace', icon: 'users', Component: StudentList },
]

// The three tabs that get a slot in the mobile bottom bar; everything else lives under "More".
const MOBILE_TABS = {
  STUDENT: ['dorms', 'ai-picks', 'matches'],
  OWNER: ['dorms', 'inquiries', 'reviews'],
}

const SHORT_LABELS = { dorms: 'Home', 'ai-picks': 'For You', matches: 'Matches', inquiries: 'Inbox', reviews: 'Reviews' }

function Brand({ inverse = false }) {
  return (
    <div className={inverse ? 'brand inverse' : 'brand'}>
      <span className="brand-mark" aria-hidden="true">
        <Icon name="home" size={18} strokeWidth={2.2} />
      </span>
      <span>EduNest</span>
    </div>
  )
}

export default function App() {
  const [active, setActive] = useState('dorms')
  const [user, setUser] = useState(() => {
    try {
      return localStorage.getItem('edunest.token')
        ? JSON.parse(localStorage.getItem('edunest.user') || 'null')
        : null
    } catch {
      return null
    }
  })
  const [authView, setAuthView] = useState('login')
  const [openChat, setOpenChat] = useState(null)
  const [navOpen, setNavOpen] = useState(false)
  const [started, setStarted] = useState(false)

  // One live connection per logged-in session: chat messages, typing and notifications arrive instantly.
  useEffect(() => {
    if (!user) return undefined
    connectLive()
    return () => disconnectLive()
  }, [user])

  const visibleTabs = TABS.filter((tab) =>
    (!tab.studentOnly || user?.role === 'STUDENT')
    && (!tab.ownerOnly || user?.role === 'OWNER'))
  const activeTab = visibleTabs.find((tab) => tab.key === active) ?? visibleTabs[0]
  const ActiveComponent = activeTab.Component
  const groups = [...new Set(visibleTabs.map((tab) => tab.group))]

  function go(key) {
    setActive(key)
    setNavOpen(false)
  }

  function openNotification(notification) {
    if (notification.type === 'MATCH') {
      go(user?.role === 'STUDENT' ? 'ai-picks' : 'dorms')
    } else if (notification.type === 'MESSAGE' && notification.dormId) {
      setOpenChat({
        dormId: notification.dormId,
        studentId: notification.relatedStudentId,
        dormName: notification.title,
      })
    }
  }

  function logOut() {
    disconnectLive()
    clearAuthSession()
    setOpenChat(null)
    setUser(null)
    setAuthView('login')
    setActive('dorms')
  }

  if (!user) {
    const AuthComponent = authView === 'register' ? Register : Login
    return (
      <div className={started ? 'auth-layout started' : 'auth-layout'}>
        <aside className="auth-hero">
          <img src="/photos/hero.jpg" alt="" />
          <div className="auth-hero-shade" aria-hidden="true" />
          <Brand inverse />
          <div className="auth-hero-copy">
            <h1>Find a Dorm That Helps You Study</h1>
            <p>Compare quiet, affordable places near campus, get AI picks matched to how you learn, and chat with owners in real time.</p>
            <div className="dots" aria-hidden="true"><i className="on" /><i /><i /></div>
            <button className="btn light large get-started" onClick={() => setStarted(true)}>
              Get Started
            </button>
          </div>
        </aside>
        <main className="auth-main">
          <button className="round-button auth-back" onClick={() => setStarted(false)} aria-label="Back">
            <Icon name="arrowLeft" size={18} />
          </button>
          <div className="auth-content">
            <AuthComponent
              onAuthenticated={setUser}
              onShowLogin={() => setAuthView('login')}
              onShowRegister={() => setAuthView('register')}
            />
          </div>
        </main>
      </div>
    )
  }

  const initial = (user.firstName?.[0] || user.email?.[0] || 'U').toUpperCase()
  const roleLabel = user.role === 'OWNER' ? 'Dorm owner' : 'Student'
  const mobileTabs = (MOBILE_TABS[user.role] ?? MOBILE_TABS.STUDENT)
    .map((key) => visibleTabs.find((tab) => tab.key === key))
    .filter(Boolean)
  const activeInBar = mobileTabs.some((tab) => tab.key === activeTab.key)

  return (
    <div className="shell">
      <aside className={navOpen ? 'sidebar open' : 'sidebar'} aria-label="Main navigation">
        <div className="sidebar-top">
          <Brand />
          <button className="icon-button sidebar-close" onClick={() => setNavOpen(false)} aria-label="Close menu">
            <Icon name="x" />
          </button>
        </div>
        <nav className="nav">
          {groups.map((group) => (
            <div className="nav-group" key={group}>
              <p className="nav-group-label">{group}</p>
              {visibleTabs.filter((tab) => tab.group === group).map((tab) => (
                <button
                  key={tab.key}
                  className={activeTab.key === tab.key ? 'nav-item active' : 'nav-item'}
                  aria-current={activeTab.key === tab.key ? 'page' : undefined}
                  onClick={() => go(tab.key)}
                >
                  <Icon name={tab.icon} />
                  <span>{tab.label}</span>
                </button>
              ))}
            </div>
          ))}
        </nav>
        <div className="sidebar-account">
          <span className="account-avatar" aria-hidden="true">{initial}</span>
          <span className="account-copy">
            <strong>{[user.firstName, user.lastName].filter(Boolean).join(' ') || user.email}</strong>
            <small>{roleLabel}</small>
          </span>
          <button className="icon-button" onClick={logOut} aria-label="Log out" title="Log out">
            <Icon name="logout" />
          </button>
        </div>
      </aside>
      {navOpen && <div className="sidebar-scrim" onClick={() => setNavOpen(false)} aria-hidden="true" />}

      <div className="workspace">
        <header className="topbar">
          <span className="account-avatar" aria-hidden="true">{initial}</span>
          <div className="greeting">
            <strong>Hello, {user.firstName || 'there'}</strong>
            <span><Icon name="pin" size={13} />{roleLabel} · {activeTab.label}</span>
          </div>
          <div className="topbar-actions">
            <NotificationBell onOpenNotification={openNotification} />
          </div>
        </header>
        <main className="app-main">
          <ActiveComponent key={activeTab.key} user={user} />
        </main>
      </div>

      <nav className="bottom-nav" aria-label="Quick navigation">
        {mobileTabs.map((tab) => (
          <button
            key={tab.key}
            className={activeTab.key === tab.key ? 'active' : ''}
            aria-current={activeTab.key === tab.key ? 'page' : undefined}
            onClick={() => go(tab.key)}
          >
            <Icon name={tab.key === 'dorms' ? 'home' : tab.icon} size={20} />
            <span>{SHORT_LABELS[tab.key] ?? tab.label}</span>
          </button>
        ))}
        <button className={activeInBar ? '' : 'active'} onClick={() => setNavOpen(true)} aria-label="All sections">
          <Icon name={activeInBar ? 'grid' : activeTab.icon} size={20} />
          <span>{activeInBar ? 'More' : activeTab.label}</span>
        </button>
      </nav>

      <DormChatbot />
      {openChat && (
        <Chat
          dormId={openChat.dormId}
          dormName={openChat.dormName}
          studentId={openChat.studentId}
          user={user}
          onClose={() => setOpenChat(null)}
        />
      )}
    </div>
  )
}
