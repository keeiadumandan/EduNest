import { useEffect, useState } from 'react'
import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { api } from '../api.js'

const DEFAULT_CENTER = [14.5995, 120.9842]
const DEFAULT_ZOOM = 12

L.Icon.Default.mergeOptions({
  iconRetinaUrl: new URL('leaflet/dist/images/marker-icon-2x.png', import.meta.url).href,
  iconUrl: new URL('leaflet/dist/images/marker-icon.png', import.meta.url).href,
  shadowUrl: new URL('leaflet/dist/images/marker-shadow.png', import.meta.url).href,
})

function hasCoordinates(dorm) {
  const latitude = Number(dorm.latitude)
  const longitude = Number(dorm.longitude)
  return Number.isFinite(latitude) && latitude >= -90 && latitude <= 90
    && Number.isFinite(longitude) && longitude >= -180 && longitude <= 180
}

export default function MapView() {
  const [dorms, setDorms] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api.list('dorms')
      .then(setDorms)
      .catch((requestError) => setError(`Could not load dorms for the map: ${requestError.message}`))
      .finally(() => setLoading(false))
  }, [])

  const mappedDorms = dorms.filter(hasCoordinates)
  const center = mappedDorms.length
    ? [Number(mappedDorms[0].latitude), Number(mappedDorms[0].longitude)]
    : DEFAULT_CENTER

  if (loading) return <p>Loading map…</p>
  if (error) return <div className="error" role="alert">{error}</div>

  return (
    <section className="map-view" aria-label="Dorm map">
      {mappedDorms.length === 0 && (
        <p className="muted">
          No dorms have map coordinates yet. The map is centered on Manila by default; listing owners can add coordinates in the dorm form.
        </p>
      )}
      {mappedDorms.length > 0 && mappedDorms.length < dorms.length && (
        <p className="muted">{dorms.length - mappedDorms.length} dorm(s) are missing valid map coordinates.</p>
      )}
      <MapContainer center={center} zoom={mappedDorms.length ? 14 : DEFAULT_ZOOM} scrollWheelZoom className="leaflet-map">
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        {mappedDorms.map((dorm) => (
          <Marker
            key={dorm.dormId}
            position={[Number(dorm.latitude), Number(dorm.longitude)]}
          >
            <Popup>
              <strong>{dorm.name}</strong>
              <br />
              {dorm.address}
              <br />
              Monthly price: {dorm.basePrice ?? 'Not listed'}
              <br />
              Distance to campus: {dorm.distanceToCampusKm ?? 'Not listed'} km
            </Popup>
          </Marker>
        ))}
      </MapContainer>
    </section>
  )
}
