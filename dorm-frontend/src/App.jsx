import { useEffect, useRef, useState } from 'react'
import Login from './components/Login.jsx'
import Register from './components/Register.jsx'
import DormList from './components/DormList.jsx'
import PreferenceList from './components/PreferenceList.jsx'
import ReviewList from './components/ReviewList.jsx'
import MyMatches from './components/MyMatches.jsx'
import CompareDorms from './components/CompareDorms.jsx'
import OwnerInquiries from './components/OwnerInquiries.jsx'
import StudyTracker from './components/StudyTracker.jsx'
import Profile from './components/Profile.jsx'
import { clearAuthSession, getMyMatches } from './api.js'
import { ChevronDown, House, LogOut, UserRound } from 'lucide-react'
import birdIcon from './assets/bird.png'

const TABS = [
  { key: 'dorms', label: 'Dorms', Component: DormList },
  { key: 'profile', label: 'Profile', Component: Profile },
  { key: 'preferences', label: 'Learner Profile', Component: PreferenceList, studentOnly: true },
  { key: 'reviews', label: 'Reviews', Component: ReviewList, studentOnly: true },
  { key: 'matches', label: 'My Matches', Component: MyMatches, studentOnly: true },
  { key: 'compare', label: 'Compare', Component: CompareDorms, studentOnly: true },
  { key: 'study-tracker', label: 'Study Tracker', Component: StudyTracker, studentOnly: true },
  { key: 'inquiries', label: 'Messages', Component: OwnerInquiries, ownerOnly: true },
]

export default function App() {
  const [active, setActive] = useState('dorms')
  const [hasNewMatches, setHasNewMatches] = useState(false)
  const [matchCheckError, setMatchCheckError] = useState('')
  const [openDropdown, setOpenDropdown] = useState(null)
  const matchesViewed = useRef(false)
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

  useEffect(() => {
    let cancelled = false
    matchesViewed.current = false
    setHasNewMatches(false)
    setMatchCheckError('')

    if (user?.role !== 'STUDENT') return undefined

    getMyMatches()
      .then((matches) => {
        if (cancelled || matchesViewed.current) return
        setHasNewMatches(matches.some((match) => Number(match.matchScore) > 80))
      })
      .catch((error) => {
        if (cancelled) return
        setMatchCheckError(error.response?.data?.detail || 'Could not check for high-match dorms.')
      })

    return () => { cancelled = true }
  }, [user?.id, user?.role])

  const visibleTabs = TABS.filter((tab) =>
    (!tab.studentOnly || user?.role === 'STUDENT')
    && (!tab.ownerOnly || user?.role === 'OWNER'))
  const activeTab = visibleTabs.find((tab) => tab.key === active) ?? visibleTabs[0]
  const ActiveComponent = activeTab.Component
  const mainTabKeys = user?.role === 'OWNER'
    ? ['dorms', 'inquiries']
    : ['dorms', 'reviews', 'matches', 'compare']
  const mainTabs = visibleTabs.filter((tab) => mainTabKeys.includes(tab.key))
  const moreTabs = user?.role === 'STUDENT'
    ? visibleTabs.filter((tab) => ['preferences', 'study-tracker'].includes(tab.key))
    : []
  const activeMoreTab = moreTabs.find((tab) => tab.key === active)
  const profileTab = visibleTabs.find((tab) => tab.key === 'profile')

  const AuthComponent = authView === 'register' ? Register : Login
  const handleAccountDeleted = () => {
    clearAuthSession()
    setUser(null)
    setActive('dorms')
    setAuthView('login')
    setOpenDropdown(null)
  }

  return (
    <div className="app">
      <div
        className={user ? 'app-content' : 'app-content app-content-blurred'}
        inert={!user}
        aria-hidden={!user}
      >
        <header className="app-header">
          <div className="app-heading">
            <div className="brand-lockup">
              <House className="brand-mark" aria-hidden="true" />
              <h1>EduNest</h1>
            </div>
            {user ? (
              <div className="header-user-menu">
                <button
                  type="button"
                  className={`header-user-button${active === 'profile' ? ' active' : ''}`}
                  aria-haspopup="menu"
                  aria-expanded={openDropdown === 'account'}
                  onClick={() => setOpenDropdown((current) => current === 'account' ? null : 'account')}
                >
                  <span className="user-initial" aria-hidden="true">
                    {(user.firstName || user.email || '?').trim().charAt(0).toUpperCase()}
                  </span>
                  <span className="header-user-name">{user.firstName || user.email}</span>
                  <ChevronDown size={16} aria-hidden="true" />
                </button>
                {openDropdown === 'account' && (
                  <div className="header-dropdown account-dropdown" role="menu">
                    {profileTab && (
                      <button
                        type="button"
                        role="menuitem"
                        className="header-dropdown-item"
                        onClick={() => {
                          setActive('profile')
                          setOpenDropdown(null)
                        }}
                      >
                        <UserRound size={16} aria-hidden="true" />
                        Profile
                      </button>
                    )}
                    <button
                      type="button"
                      role="menuitem"
                      className="header-dropdown-item"
                      onClick={handleAccountDeleted}
                    >
                      <LogOut size={16} aria-hidden="true" />
                      Log out
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <span className="header-tagline">Find your place to study and stay</span>
            )}
          </div>
          <nav className="tabs" role="tablist">
            {mainTabs.map((t) => (
              <button
                key={t.key}
                role="tab"
                aria-selected={active === t.key}
                aria-label={t.key === 'matches' && hasNewMatches ? 'My Matches, new high match' : undefined}
                className={active === t.key ? 'tab active' : 'tab'}
                onClick={() => {
                  setOpenDropdown(null)
                  if (t.key === 'matches') {
                    matchesViewed.current = true
                    setHasNewMatches(false)
                  }
                  setActive(t.key)
                }}
              >
                {t.key === 'matches' ? (
                  <span className="match-tab-content">
                    <span>{t.label}</span>
                    <span className="match-bird-wrap">
                      <img className="match-bird-icon" src={birdIcon} alt="bird" />
                      {hasNewMatches && <span className="match-notification-badge" aria-hidden="true" />}
                    </span>
                  </span>
                ) : (
                  t.label
                )}
              </button>
            ))}
            {moreTabs.length > 0 && (
              <div className="header-menu-wrap">
                <button
                  type="button"
                  className={`tab more-tab${activeMoreTab ? ' active' : ''}`}
                  aria-haspopup="menu"
                  aria-expanded={openDropdown === 'more'}
                  onClick={() => setOpenDropdown((current) => current === 'more' ? null : 'more')}
                >
                  {activeMoreTab?.label || 'More'}
                  <ChevronDown size={15} aria-hidden="true" />
                </button>
                {openDropdown === 'more' && (
                  <div className="header-dropdown more-dropdown" role="menu">
                    {moreTabs.map((tab) => (
                      <button
                        type="button"
                        key={tab.key}
                        role="menuitem"
                        className={`header-dropdown-item${active === tab.key ? ' selected' : ''}`}
                        onClick={() => {
                          setActive(tab.key)
                          setOpenDropdown(null)
                        }}
                      >
                        {tab.label}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </nav>
        </header>
        <main className={`app-main${active === 'dorms' ? ' app-main-dorms' : ''}`}>
          {active === 'matches' && matchCheckError && (
            <p className="match-check-notice" role="status">{matchCheckError}</p>
          )}
          <ActiveComponent
            key={active}
            user={user}
            onUserUpdated={setUser}
            onDeleted={handleAccountDeleted}
            matchCheckError={active === 'matches' ? matchCheckError : ''}
          />
        </main>
      </div>
      {!user && (
        <div className="auth-overlay">
          <div
            className="auth-modal"
            role="dialog"
            aria-modal="true"
            aria-label={authView === 'register' ? 'Create your EduNest account' : 'Log in to EduNest'}
          >
            <AuthComponent onAuthenticated={setUser} />
            <p className="auth-modal-switch">
              {authView === 'register' ? 'Already have an account?' : "Don't have an account?"}
              <button
                type="button"
                className="auth-modal-link"
                onClick={() => setAuthView(authView === 'register' ? 'login' : 'register')}
              >
                {authView === 'register' ? 'Log in' : 'Sign up'}
              </button>
            </p>
          </div>
        </div>
      )}
    </div>
  )
}
