import { useEffect, useMemo, useRef, useState } from 'react'
import { MapContainer, Marker, Popup, TileLayer, useMap } from 'react-leaflet'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { api } from '../api.js'
import Icon from './Icon.jsx'
import { dormPhoto, formatPrice, noiseLabel } from '../photos.js'

const DEFAULT_CENTER = [14.5995, 120.9842]
const DEFAULT_ZOOM = 12

L.Icon.Default.mergeOptions({
  iconRetinaUrl: new URL('leaflet/dist/images/marker-icon-2x.png', import.meta.url).href,
  iconUrl: new URL('leaflet/dist/images/marker-icon.png', import.meta.url).href,
  shadowUrl: new URL('leaflet/dist/images/marker-shadow.png', import.meta.url).href,
})

function hasCoordinates(dorm) {
  if (dorm.latitude === null || dorm.latitude === undefined || dorm.latitude === ''
    || dorm.longitude === null || dorm.longitude === undefined || dorm.longitude === '') return false
  const latitude = Number(dorm.latitude)
  const longitude = Number(dorm.longitude)
  return Number.isFinite(latitude) && latitude >= -90 && latitude <= 90
    && Number.isFinite(longitude) && longitude >= -180 && longitude <= 180
}

const position = (dorm) => [Number(dorm.latitude), Number(dorm.longitude)]

/** Price-tag marker, like the pins on property apps. */
const priceIcon = (dorm, active) => L.divIcon({
  className: '',
  html: `<span class="price-marker${active ? ' active' : ''}">${formatPrice(dorm.basePrice, { compact: true })}</span>`,
  iconSize: null,
  iconAnchor: [0, 0],
})

/** Keeps the map framed on the visible dorms and flies to the selected one. */
function MapController({ dorms, selected }) {
  const map = useMap()
  const key = dorms.map((dorm) => dorm.dormId).join(',')
  useEffect(() => {
    if (dorms.length === 1) map.setView(position(dorms[0]), 15)
    else if (dorms.length > 1) map.fitBounds(L.latLngBounds(dorms.map(position)), { padding: [60, 60], maxZoom: 15 })
  }, [key]) // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => {
    if (selected && hasCoordinates(selected)) map.flyTo(position(selected), Math.max(map.getZoom(), 15), { duration: 0.6 })
  }, [selected, map])
  return null
}

/**
 * Map of dorms with an info list beside it.
 * Pass `dorms` to show an already-filtered list; without it the component loads every dorm.
 */
export default function MapView({ dorms: providedDorms, onOpen }) {
  const [loadedDorms, setLoadedDorms] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(!providedDorms)
  const [selectedId, setSelectedId] = useState(null)
  const markerRefs = useRef({})

  useEffect(() => {
    if (providedDorms) return
    api.list('dorms')
      .then(setLoadedDorms)
      .catch((requestError) => setError(`Could not load dorms for the map: ${requestError.message}`))
      .finally(() => setLoading(false))
  }, [providedDorms])

  const dorms = providedDorms ?? loadedDorms
  const mappedDorms = useMemo(() => dorms.filter(hasCoordinates), [dorms])
  const selected = dorms.find((dorm) => dorm.dormId === selectedId) ?? null

  useEffect(() => {
    if (selectedId !== null) markerRefs.current[selectedId]?.openPopup()
  }, [selectedId])

  if (loading) return <p className="ai-loading">Loading map…</p>
  if (error) return <div className="error" role="alert">{error}</div>

  const center = mappedDorms.length ? position(mappedDorms[0]) : DEFAULT_CENTER
  const missing = dorms.length - mappedDorms.length

  return (
    <section className="map-layout" aria-label="Dorm map">
      <div className="map-pane">
        <MapContainer center={center} zoom={mappedDorms.length ? 14 : DEFAULT_ZOOM} scrollWheelZoom className="leaflet-map">
          <TileLayer
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          />
          <MapController dorms={mappedDorms} selected={selected} />
          {mappedDorms.map((dorm) => (
            <Marker
              key={dorm.dormId}
              position={position(dorm)}
              icon={priceIcon(dorm, dorm.dormId === selectedId)}
              zIndexOffset={dorm.dormId === selectedId ? 1000 : 0}
              ref={(marker) => { markerRefs.current[dorm.dormId] = marker }}
              eventHandlers={{ click: () => setSelectedId(dorm.dormId) }}
            >
              <Popup className="map-popup" closeButton={false} offset={[30, -4]}>
                <img src={dormPhoto(dorm)} alt="" />
                <div className="map-popup-body">
                  <strong>{dorm.name}</strong>
                  <span className="map-popup-address"><Icon name="pin" size={12} />{dorm.address}</span>
                  <span className="map-popup-meta">
                    <b>{formatPrice(dorm.basePrice)}</b>/mo · {dorm.distanceToCampusKm ?? '–'} km · {noiseLabel(dorm.overallNoiseLevel)}
                  </span>
                  {onOpen && (
                    <button type="button" className="btn dark small" onClick={() => onOpen(dorm.dormId)}>
                      See details<Icon name="chevronRight" size={14} />
                    </button>
                  )}
                </div>
              </Popup>
            </Marker>
          ))}
        </MapContainer>
        {mappedDorms.length === 0 && (
          <p className="map-note">No dorms have map coordinates yet. Owners can add latitude and longitude in the dorm form.</p>
        )}
      </div>

      <aside className="map-list" aria-label="Dorms on the map">
        <header>
          <strong>{dorms.length} dorm{dorms.length === 1 ? '' : 's'}</strong>
          {missing > 0 && <small>{missing} without a location</small>}
        </header>
        {dorms.length === 0 && <p className="muted">No dorms match your search.</p>}
        <ul>
          {dorms.map((dorm) => {
            const located = hasCoordinates(dorm)
            return (
              <li key={dorm.dormId}>
                <button
                  type="button"
                  className={dorm.dormId === selectedId ? 'map-item active' : 'map-item'}
                  onClick={() => (located ? setSelectedId(dorm.dormId) : onOpen?.(dorm.dormId))}
                >
                  <img src={dormPhoto(dorm)} alt="" loading="lazy" />
                  <span className="map-item-copy">
                    <strong>{dorm.name}</strong>
                    <small><Icon name="pin" size={12} />{dorm.address}</small>
                    <span className="map-item-tags">
                      <b>{formatPrice(dorm.basePrice, { compact: true })}/mo</b>
                      <span>{dorm.distanceToCampusKm ?? '–'} km</span>
                      <span>{noiseLabel(dorm.overallNoiseLevel)}</span>
                      {!located && <span className="no-location">No location</span>}
                    </span>
                  </span>
                </button>
              </li>
            )
          })}
        </ul>
      </aside>
    </section>
  )
}
