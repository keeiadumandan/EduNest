import { useEffect, useState } from 'react'
import { MapContainer, Marker, TileLayer } from 'react-leaflet'
import Icon from './Icon.jsx'
import Chat from './Chat.jsx'
import { errorMessage, getDormProfile } from '../api.js'
import { dormPhoto, formatPrice, NOISE_ICONS, noiseLabel, roomPhotos } from '../photos.js'

const TABS = ['Facilities', 'Rooms', 'Reviews', 'Location']

/** Full-screen sheet with a dorm's photo, rooms, reviews and location. */
export default function DormDetails({ dormId, user, saved = false, onToggleSave, onClose }) {
  const [profile, setProfile] = useState(null)
  const [error, setError] = useState('')
  const [tab, setTab] = useState('Facilities')
  const [chatOpen, setChatOpen] = useState(false)

  useEffect(() => {
    getDormProfile(dormId)
      .then(setProfile)
      .catch((requestError) => setError(errorMessage(requestError, 'Could not load this dorm.')))
  }, [dormId])

  useEffect(() => {
    const onKey = (event) => { if (event.key === 'Escape' && !chatOpen) onClose() }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [onClose, chatOpen])

  const dorm = profile?.dorm
  const isStudent = user?.role === 'STUDENT'
  const lat = Number(profile?.latitude)
  const lng = Number(profile?.longitude)
  const hasMap = profile && Number.isFinite(lat) && Number.isFinite(lng) && profile.latitude !== null

  return (
    <div className="sheet-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="details-sheet" role="dialog" aria-modal="true" aria-label={dorm?.name || 'Dorm details'}>
        {!profile && !error && <p className="ai-loading sheet-loading">Loading dorm…</p>}
        {error && (
          <div className="sheet-error">
            <div className="error" role="alert">{error}</div>
            <button className="btn" onClick={onClose}>Close</button>
          </div>
        )}
        {dorm && (
          <>
            <header className="details-hero">
              <img src={dormPhoto(dorm)} alt="" />
              <div className="photo-card-shade" aria-hidden="true" />
              <div className="details-hero-top">
                <button className="glass-circle light" onClick={onClose} aria-label="Back">
                  <Icon name="arrowLeft" size={18} />
                </button>
                {isStudent && onToggleSave && (
                  <button
                    className={saved ? 'glass-circle light saved' : 'glass-circle light'}
                    onClick={onToggleSave}
                    aria-pressed={saved}
                    aria-label={saved ? 'Remove from saved' : 'Save dorm'}
                  >
                    <Icon name="heart" size={18} filled={saved} />
                  </button>
                )}
              </div>
              <div className="details-hero-body">
                <p className="photo-card-location"><Icon name="pin" size={14} /><span>{dorm.address}</span></p>
                <h2>{dorm.name}</h2>
                <div className="photo-card-pills">
                  <span className="glass-pill"><strong>{formatPrice(dorm.basePrice, { compact: true })}</strong><small>/mo</small></span>
                  <span className="glass-pill subtle">
                    <Icon name="star" size={12} filled />
                    {profile.reviewCount > 0
                      ? `${profile.averageStudyFriendlyRating ?? '–'} · ${profile.reviewCount} review${profile.reviewCount === 1 ? '' : 's'}`
                      : 'No reviews yet'}
                  </span>
                </div>
              </div>
            </header>

            <div className="details-content">
              <article className="soft-card details-overview">
                <h3>Study-friendly living</h3>
                <div className="details-overview-grid">
                  <ul className="feature-rail">
                    <li title="Rooms"><Icon name="bed" size={18} /></li>
                    <li title={noiseLabel(dorm.overallNoiseLevel)}><Icon name={NOISE_ICONS[dorm.overallNoiseLevel] || 'volume'} size={18} /></li>
                    <li title="Distance to campus"><Icon name="navigation" size={18} /></li>
                  </ul>
                  <div className="gallery-card">
                    <p>{profile.rooms.length > 0 ? `${profile.rooms.length} room${profile.rooms.length === 1 ? '' : 's'} listed` : 'Rooms & spaces'}</p>
                    <div className="gallery">
                      {roomPhotos(dorm.dormId).map((src) => <img key={src} src={src} alt="" loading="lazy" />)}
                    </div>
                  </div>
                </div>
                <dl className="quick-facts">
                  <div><dt>Noise</dt><dd>{noiseLabel(dorm.overallNoiseLevel)}</dd></div>
                  <div><dt>To campus</dt><dd>{dorm.distanceToCampusKm ?? '–'} km</dd></div>
                  <div><dt>Study rating</dt><dd>{profile.averageStudyFriendlyRating ?? '–'}/5</dd></div>
                </dl>
              </article>

              <div className="chip-row" role="tablist" aria-label="Dorm information">
                {TABS.map((name) => (
                  <button
                    key={name}
                    role="tab"
                    aria-selected={tab === name}
                    className={tab === name ? 'chip active' : 'chip'}
                    onClick={() => setTab(name)}
                  >
                    {name}
                  </button>
                ))}
              </div>

              <div className="soft-card tab-panel" role="tabpanel">
                {tab === 'Facilities' && (
                  dorm.amenities.length > 0
                    ? <ul className="amenity-list">{dorm.amenities.map((item) => <li key={item}><Icon name="check" size={15} />{item}</li>)}</ul>
                    : <p className="muted">The owner hasn't listed amenities yet.</p>
                )}
                {tab === 'Rooms' && (
                  profile.rooms.length > 0 ? (
                    <ul className="room-list">
                      {profile.rooms.map((room) => (
                        <li key={room.roomId}>
                          <span className="room-icon"><Icon name="bed" size={16} /></span>
                          <span>
                            <strong>Room {room.roomNumber}</strong>
                            <small>{room.capacity ? `Up to ${room.capacity} ${room.capacity === 1 ? 'person' : 'people'}` : 'Capacity not listed'}</small>
                          </span>
                          <span className="room-meta">
                            <strong>{formatPrice(room.monthlyPrice)}</strong>
                            {room.occupancyStatus && <small className="status-pill">{room.occupancyStatus}</small>}
                          </span>
                        </li>
                      ))}
                    </ul>
                  ) : <p className="muted">No rooms listed yet.</p>
                )}
                {tab === 'Reviews' && (
                  profile.recentReviews.length > 0 ? (
                    <ul className="review-list">
                      {profile.recentReviews.map((review) => (
                        <li key={review.reviewId}>
                          <div className="review-head">
                            <span className="account-avatar small">{review.studentName?.[0] || 'S'}</span>
                            <strong>{review.studentName}</strong>
                          </div>
                          <div className="dorm-review-ratings">
                            {review.rating != null && <span>Overall <strong>{review.rating}/5</strong></span>}
                            {review.noiseRating != null && <span>Noise <strong>{review.noiseRating}/5</strong></span>}
                            {review.internetSpeedRating != null && <span>Internet <strong>{review.internetSpeedRating}/5</strong></span>}
                            {review.studyFriendlyRating != null && <span>Study-friendly <strong>{review.studyFriendlyRating}/5</strong></span>}
                          </div>
                          {review.comment && <p>{review.comment}</p>}
                        </li>
                      ))}
                    </ul>
                  ) : <p className="muted">No reviews yet.</p>
                )}
                {tab === 'Location' && (
                  <>
                    <p className="location-line"><Icon name="pin" size={16} />{dorm.address}</p>
                    {hasMap ? (
                      <MapContainer center={[lat, lng]} zoom={15} scrollWheelZoom={false} className="details-map">
                        <TileLayer
                          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                        />
                        <Marker position={[lat, lng]} />
                      </MapContainer>
                    ) : <p className="muted">The owner hasn't added map coordinates yet.</p>}
                  </>
                )}
              </div>
            </div>

            <footer className="details-footer">
              <div className="details-price">
                <small>Starting from</small>
                <strong>{formatPrice(dorm.basePrice)}<span>/month</span></strong>
              </div>
              {isStudent && profile.ownerId ? (
                <button className="btn accent large" onClick={() => setChatOpen(true)}>
                  <Icon name="message" size={17} />Message Owner
                </button>
              ) : (
                <button className="btn dark large" onClick={onClose}>Done</button>
              )}
            </footer>
          </>
        )}
      </section>
      {chatOpen && dorm && (
        <Chat dormId={dorm.dormId} dormName={dorm.name} user={user} onClose={() => setChatOpen(false)} />
      )}
    </div>
  )
}
