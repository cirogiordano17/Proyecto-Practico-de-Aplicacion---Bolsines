import { useEffect, useMemo, useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Typography from '@mui/material/Typography'
import L from 'leaflet'
import { MapContainer, Marker, Popup, TileLayer, useMap } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'

const CENTRO_POR_DEFECTO = [-34.6037, -58.3816]
const ZOOM_POR_DEFECTO = 11

export default function MapaBolsines({
  bolsines,
  ubicaciones,
  mapa,
  cargando,
  seleccionado,
  onSeleccionar
}) {
  const [errorTiles, setErrorTiles] = useState(false)

  const marcadores = useMemo(() => {
    const repetidos = new Map()
    return bolsines
      .map((bolsin) => ({ bolsin, ubicacion: ubicaciones[bolsin.numeroBolsin] }))
      .filter((item) => item.ubicacion)
      .map(({ bolsin, ubicacion }) => {
        const clave = `${ubicacion.latitud.toFixed(6)},${ubicacion.longitud.toFixed(6)}`
        const indice = repetidos.get(clave) || 0
        repetidos.set(clave, indice + 1)

        let latitud = ubicacion.latitud
        let longitud = ubicacion.longitud
        if (indice > 0) {
          const angulo = ((indice - 1) * Math.PI) / 3
          const radio = 0.00012 * (1 + Math.floor((indice - 1) / 6))
          latitud += Math.sin(angulo) * radio
          longitud += Math.cos(angulo) * radio
        }

        return {
          bolsin,
          ubicacion,
          posicion: [latitud, longitud]
        }
      })
  }, [bolsines, ubicaciones])

  const centro = mapa?.centro
    ? [mapa.centro.latitud, mapa.centro.longitud]
    : (marcadores[0]?.posicion ?? CENTRO_POR_DEFECTO)
  const zoom = mapa?.zoom ?? (marcadores.length === 1 ? 14 : ZOOM_POR_DEFECTO)

  return (
    <Box
      role="region"
      aria-label="Mapa de bolsines en tránsito"
      sx={{
        position: 'relative',
        height: { xs: 320, sm: 420, md: 560 },
        borderRadius: 2,
        overflow: 'hidden',
        border: 1,
        borderColor: 'divider',
        bgcolor: 'grey.100'
      }}
    >
      <MapContainer
        center={centro}
        zoom={zoom}
        scrollWheelZoom
        style={{ width: '100%', height: '100%' }}
      >
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
          eventHandlers={{
            tileerror: () => setErrorTiles(true),
            tileload: () => setErrorTiles((habiaError) => (habiaError ? false : habiaError))
          }}
        />
        <ControladorMapa mapa={mapa} />
        {marcadores.map(({ bolsin, ubicacion, posicion }) => (
          <Marker
            key={bolsin.numeroBolsin}
            position={posicion}
            icon={crearIcono(bolsin.numeroBolsin, seleccionado === bolsin.numeroBolsin)}
            eventHandlers={{ click: () => onSeleccionar(bolsin.numeroBolsin) }}
          >
            <Popup minWidth={230}>
              <Box sx={{ minWidth: 210 }}>
                <Typography variant="subtitle2" fontWeight={700}>
                  Bolsín {bolsin.numeroBolsin}
                </Typography>
                <Typography variant="body2">
                  Precinto: {bolsin.numeroPrecinto || 'Sin precinto'}
                </Typography>
                <Typography variant="body2">
                  Destino: {bolsin.cmDestino?.codigo} — {bolsin.cmDestino?.nombre}
                </Typography>
                <Typography variant="body2">
                  Última actualización: {ubicacion.fechaHoraActualizacion}
                </Typography>
                <Typography variant="body2" sx={{ mb: 1 }}>
                  Coordenadas: {formatearCoordenadas(ubicacion.latitud, ubicacion.longitud)}
                </Typography>
                <Button
                  size="small"
                  variant="contained"
                  onClick={() => onSeleccionar(bolsin.numeroBolsin)}
                >
                  Seleccionar bolsín
                </Button>
              </Box>
            </Popup>
          </Marker>
        ))}
      </MapContainer>

      {cargando && (
        <Alert
          severity="info"
          sx={{
            position: 'absolute',
            zIndex: 1000,
            top: 12,
            left: 60,
            right: 12,
            boxShadow: 2
          }}
        >
          Consultando ubicaciones…
        </Alert>
      )}

      {errorTiles && (
        <Alert
          severity="warning"
          sx={{
            position: 'absolute',
            zIndex: 1000,
            bottom: 12,
            left: 12,
            right: 12,
            boxShadow: 2
          }}
        >
          No se pudieron cargar las imágenes del mapa. El listado, los filtros y la selección
          siguen disponibles.
        </Alert>
      )}
    </Box>
  )
}

function ControladorMapa({ mapa }) {
  const map = useMap()

  useEffect(() => {
    const temporizador = window.setTimeout(() => map.invalidateSize(), 0)
    return () => window.clearTimeout(temporizador)
  }, [map])

  useEffect(() => {
    function ajustarTamano() {
      map.invalidateSize()
    }
    window.addEventListener('resize', ajustarTamano)
    return () => window.removeEventListener('resize', ajustarTamano)
  }, [map])

  useEffect(() => {
    if (mapa?.centro) {
      map.setView([mapa.centro.latitud, mapa.centro.longitud], mapa.zoom, { animate: false })
    }
  }, [map, mapa])

  return null
}

function crearIcono(numeroBolsin, seleccionado) {
  const color = seleccionado ? '#1565c0' : '#00796b'
  const tamano = seleccionado ? 38 : 32
  return L.divIcon({
    className: '',
    html: `
      <div style="
        width:${tamano}px;height:${tamano}px;border-radius:50% 50% 50% 0;
        transform:rotate(-45deg);background:${color};border:2px solid white;
        box-shadow:0 2px 6px rgba(0,0,0,.4);display:grid;place-items:center;">
        <span style="transform:rotate(45deg);color:white;font:700 11px system-ui,sans-serif;">
          ${Number(numeroBolsin)}
        </span>
      </div>`,
    iconSize: [tamano, tamano],
    iconAnchor: [tamano / 2, tamano],
    popupAnchor: [0, -tamano]
  })
}

function formatearCoordenadas(latitud, longitud) {
  return `${latitud.toFixed(6)}, ${longitud.toFixed(6)}`
}
