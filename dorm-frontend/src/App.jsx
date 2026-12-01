import { useState } from 'react'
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
import { clearAuthSession } from './api.js'

const TABS = [
  { key: 'dorms', label: 'Dorms', Component: DormList },
  { key: 'students', label: 'Students', Component: StudentList },
  { key: 'rooms', label: 'Rooms', Component: RoomList },
  { key: 'preferences', label: 'Preferences', Component: PreferenceList },
  { key: 'reviews', label: 'Reviews', Component: ReviewList },
  { key: 'matches', label: 'My Matches', Component: MyMatches, studentOnly: true },
  { key: 'compare', label: 'Compare', Component: CompareDorms, studentOnly: true },
  { key: 'study-tracker', label: 'Study Tracker', Component: StudyTracker, studentOnly: true },
  { key: 'inquiries', label: 'Inquiries', Component: OwnerInquiries, ownerOnly: true },
]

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
  const visibleTabs = TABS.filter((tab) =>
    (!tab.studentOnly || user?.role === 'STUDENT')
    && (!tab.ownerOnly || user?.role === 'OWNER'))
  const activeTab = visibleTabs.find((tab) => tab.key === active) ?? visibleTabs[0]
  const ActiveComponent = activeTab.Component

  if (!user) {
    const AuthComponent = authView === 'register' ? Register : Login
    return (
      <div className="app">
        <header className="app-header">
          <h1>EduNest</h1>
        </header>
        <main className="app-main">
          <AuthComponent
            onAuthenticated={setUser}
            onShowLogin={() => setAuthView('login')}
            onShowRegister={() => setAuthView('register')}
          />
        </main>
      </div>
    )
  }

  return (
    <div className="app">
      <header className="app-header">
        <div className="app-heading">
          <h1>EduNest</h1>
          <div className="account-actions">
            <span>{user.firstName || user.email} ({user.role})</span>
            <button
              className="btn small"
              onClick={() => {
                clearAuthSession()
                setUser(null)
                setAuthView('login')
              }}
            >
              Log out
            </button>
          </div>
        </div>
        <nav className="tabs" role="tablist">
          {visibleTabs.map((t) => (
            <button
              key={t.key}
              role="tab"
              aria-selected={active === t.key}
              className={active === t.key ? 'tab active' : 'tab'}
              onClick={() => setActive(t.key)}
            >
              {t.label}
            </button>
          ))}
        </nav>
      </header>
      <main className="app-main">
        <ActiveComponent key={active} user={user} />
      </main>
    </div>
  )
}
