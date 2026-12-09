import Icon from './Icon.jsx'
import { dormPhoto, formatPrice, noiseLabel } from '../photos.js'

/**
 * Photo listing card: full-bleed photo, frosted-glass price pills and a "See details" bar.
 * Works with both the Dorm entity (/api/dorms) and DormDetailsResponse (matches, AI picks).
 */
export default function DormCard({
  dorm,
  badge,
  saved = false,
  onToggleSave,
  onOpen,
  onViewReviews,
  ownerActions,
}) {
  const distance = dorm.distanceToCampusKm
  return (
    <article className="photo-card">
      <img className="photo-card-img" src={dormPhoto(dorm)} alt="" loading="lazy" />
      <div className="photo-card-shade" aria-hidden="true" />

      <div className="photo-card-top">
        {badge ? <span className="glass-pill strong">{badge}</span> : <span />}
        <div className="photo-card-top-actions">
          {ownerActions}
          {onToggleSave && (
            <button
              type="button"
              className={saved ? 'glass-circle saved' : 'glass-circle'}
              onClick={(event) => {
                event.stopPropagation()
                onToggleSave()
              }}
              aria-pressed={saved}
              aria-label={saved ? `Remove ${dorm.name} from saved` : `Save ${dorm.name}`}
            >
              <Icon name="heart" size={18} filled={saved} />
            </button>
          )}
        </div>
      </div>

      <div className="photo-card-body">
        <p className="photo-card-location">
          <Icon name="pin" size={14} />
          <span>{dorm.address || 'Address not listed'}</span>
        </p>
        <h3>{dorm.name}</h3>
        <div className="photo-card-pills">
          <span className="glass-pill">
            <strong>{formatPrice(dorm.basePrice, { compact: true })}</strong>
            <small>/mo</small>
          </span>
          {distance !== null && distance !== undefined && (
            <span className="glass-pill subtle"><Icon name="navigation" size={12} />{Number(distance)} km</span>
          )}
          {dorm.overallNoiseLevel && (
            <span className="glass-pill subtle">{noiseLabel(dorm.overallNoiseLevel)}</span>
          )}
        </div>
        {onOpen && (
          <button type="button" className="glass-bar" onClick={onOpen}>
            <span>See Dorm Details</span>
            <span className="glass-bar-arrow" aria-hidden="true"><Icon name="chevronRight" size={16} /></span>
          </button>
        )}
        {onViewReviews && (
          <button type="button" className="glass-bar review-bar" onClick={onViewReviews}>
            <span>View Reviews</span>
            <span className="glass-bar-arrow" aria-hidden="true"><Icon name="chevronRight" size={16} /></span>
          </button>
        )}
      </div>
    </article>
  )
}
