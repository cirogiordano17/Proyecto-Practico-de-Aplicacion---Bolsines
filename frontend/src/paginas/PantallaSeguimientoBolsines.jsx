import { useEffect, useRef, useState } from 'react'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import LinearProgress from '@mui/material/LinearProgress'
import Paper from '@mui/material/Paper'
import Skeleton from '@mui/material/Skeleton'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import MapOutlined from '@mui/icons-material/MapOutlined'
import CancelOutlined from '@mui/icons-material/CancelOutlined'
import RefreshOutlined from '@mui/icons-material/RefreshOutlined'
import { normalizarError } from '../api/cliente'
import {
  cancelarConsulta,
  filtrarBolsines,
  iniciarConsulta,
  notificar,
  reintentarObtenerUbicaciones
} from '../api/seguimiento'
import AvisoEstado from '../componentes/AvisoEstado'
import DialogoConfirmacionCorreo from '../componentes/DialogoConfirmacionCorreo'
import EncabezadoCM from '../componentes/EncabezadoCM'
import FiltrosBolsines from '../componentes/FiltrosBolsines'
import IndicadorFiltros from '../componentes/IndicadorFiltros'
import ListaBolsines from '../componentes/ListaBolsines'
import MapaBolsines from '../componentes/MapaBolsines'

const MOTIVOS_SIN_UBICACION = {
  SIN_RESPUESTA: 'Sin respuesta del GPS',
  FUERA_DE_RANGO: 'Coordenadas fuera de rango',
  DATOS_INCOMPLETOS: 'Datos incompletos',
  TIEMPO_AGOTADO: 'Tiempo de espera agotado'
}

const MENSAJE_A1 = 'No hay bolsines en tránsito para su comisión médica.'
const SIN_CONSULTA_EN_CURSO = 'EJECUCION_NO_INICIADA'
const MENSAJE_A3_TOTAL = 'No se pudo obtener ninguna ubicación. Reintente.'

export default function PantallaSeguimientoBolsines({ sesion, cerrando, onCerrarSesion }) {
  const [consulta, setConsulta] = useState(null)
  const [filtros, setFiltros] = useState({ precinto: '', cmDestino: '' })
  const [cargandoBolsines, setCargandoBolsines] = useState(true)
  const [errorConsulta, setErrorConsulta] = useState('')
  const [errorFiltro, setErrorFiltro] = useState('')
  const [ubicaciones, setUbicaciones] = useState({})
  const [sinUbicacion, setSinUbicacion] = useState({})
  const [mapa, setMapa] = useState(null)
  const [cargandoUbicaciones, setCargandoUbicaciones] = useState(false)
  const [ubicacionesConsultadas, setUbicacionesConsultadas] = useState(false)
  const [errorUbicaciones, setErrorUbicaciones] = useState('')
  const [seleccionado, setSeleccionado] = useState(null)
  const [dialogoAbierto, setDialogoAbierto] = useState(false)
  const [notificando, setNotificando] = useState(false)
  const [errorDialogo, setErrorDialogo] = useState('')
  const [avisoOperacion, setAvisoOperacion] = useState(null)
  const [cancelada, setCancelada] = useState(false)
  const [cancelando, setCancelando] = useState(false)

  const inicioSolicitado = useRef(false)
  const solicitudConsulta = useRef(0)
  const solicitudUbicaciones = useRef(0)
  const filtrosSolicitados = useRef({ precinto: '', cmDestino: '' })
  const notificacionEnCurso = useRef(false)

  useEffect(() => {
    if (inicioSolicitado.current) {
      return
    }
    inicioSolicitado.current = true
    void cargarBolsines({ precinto: '', cmDestino: '' }, { reiniciarUbicaciones: true })
  }, [])

  async function cargarBolsines(filtrosSolicitadosActuales, { reiniciarUbicaciones = false } = {}) {
    const solicitud = ++solicitudConsulta.current
    filtrosSolicitados.current = filtrosSolicitadosActuales
    setCargandoBolsines(true)
    setErrorConsulta('')
    setErrorFiltro('')
    setAvisoOperacion(null)

    if (reiniciarUbicaciones) {
      solicitudUbicaciones.current += 1
      setUbicaciones({})
      setSinUbicacion({})
      setMapa(null)
      setUbicacionesConsultadas(false)
      setCargandoUbicaciones(true)
      setErrorUbicaciones('')
    }

    try {
      let resultado
      if (reiniciarUbicaciones) {
        // La opción del CU trae bolsines, ubicaciones y mapa en una sola respuesta (D-26).
        resultado = await iniciarConsulta()
        if (solicitud !== solicitudConsulta.current) {
          return
        }
        aplicarUbicaciones(resultado, resultado.bolsines.map((bolsin) => bolsin.numeroBolsin), false)
        setCargandoUbicaciones(false)
        if (filtrosSolicitadosActuales.precinto || filtrosSolicitadosActuales.cmDestino) {
          resultado = await filtrarBolsines(filtrosSolicitadosActuales)
        }
      } else {
        resultado = await filtrarBolsines(filtrosSolicitadosActuales)
      }
      if (solicitud !== solicitudConsulta.current) {
        return
      }
      setConsulta(resultado)
      setFiltros({
        precinto: resultado.filtros?.precinto || '',
        cmDestino: resultado.filtros?.cmDestino || ''
      })
      setSeleccionado((numero) => (
        resultado.bolsines.some((bolsin) => bolsin.numeroBolsin === numero) ? numero : null
      ))
      setCargandoBolsines(false)
    } catch (fallo) {
      if (solicitud !== solicitudConsulta.current) {
        return
      }
      const normalizado = normalizarError(fallo)
      if (reiniciarUbicaciones) {
        setCargandoUbicaciones(false)
      }
      if (normalizado.codigo === SIN_CONSULTA_EN_CURSO && !reiniciarUbicaciones) {
        // La consulta de la sesión ya no existe en el backend: se vuelve a elegir la opción.
        void cargarBolsines(filtrosSolicitadosActuales, { reiniciarUbicaciones: true })
        return
      }
      if (normalizado.codigo === 'PRECINTO_INVALIDO') {
        setErrorFiltro(normalizado.mensaje)
      } else {
        setErrorConsulta(normalizado.mensaje)
      }
      setCargandoBolsines(false)
    }
  }

  async function consultarUbicaciones(numeros, { acumular = true } = {}) {
    if (!numeros || numeros.length === 0) {
      return
    }
    const solicitud = ++solicitudUbicaciones.current
    setCargandoUbicaciones(true)
    setErrorUbicaciones('')

    try {
      const resultado = await reintentarObtenerUbicaciones(numeros)
      if (solicitud !== solicitudUbicaciones.current) {
        return
      }
      aplicarUbicaciones(resultado, numeros, acumular)
    } catch (fallo) {
      if (solicitud !== solicitudUbicaciones.current) {
        return
      }
      const normalizado = normalizarError(fallo)
      if (normalizado.codigo === SIN_CONSULTA_EN_CURSO) {
        void cargarBolsines(filtrosSolicitados.current, { reiniciarUbicaciones: true })
        return
      }
      setErrorUbicaciones(normalizado.mensaje)
    } finally {
      if (solicitud === solicitudUbicaciones.current) {
        setCargandoUbicaciones(false)
      }
    }
  }

  function aplicarUbicaciones(resultado, numeros, acumular) {
    if (!resultado.ubicaciones) {
      setUbicacionesConsultadas(true)
      return
    }
    setUbicaciones((anteriores) => {
      const siguientes = acumular ? { ...anteriores } : {}
      resultado.ubicaciones.forEach((ubicacion) => {
        siguientes[ubicacion.numeroBolsin] = ubicacion
      })
      return siguientes
    })
    setSinUbicacion((anteriores) => {
      const siguientes = acumular ? { ...anteriores } : {}
      numeros.forEach((numero) => delete siguientes[numero])
      resultado.sinUbicacion.forEach((fallo) => {
        siguientes[fallo.numeroBolsin] = fallo.motivo
      })
      return siguientes
    })
    setMapa((anterior) => (acumular && anterior ? anterior : resultado.mapa))
    setUbicacionesConsultadas(true)
  }

  function aplicarFiltros(nuevosFiltros) {
    void cargarBolsines(nuevosFiltros)
  }

  function limpiarFiltros() {
    void cargarBolsines({ precinto: '', cmDestino: '' })
  }

  function reintentarConsulta() {
    void cargarBolsines(filtrosSolicitados.current)
  }

  function actualizarConsulta() {
    void cargarBolsines(filtros, { reiniciarUbicaciones: true })
  }

  async function cancelar() {
    setCancelando(true)
    try {
      await cancelarConsulta()
    } catch (fallo) {
      // Si la sesión dejó de ser válida, el cliente ya vuelve al inicio de sesión.
      if (normalizarError(fallo).codigo === 'SESION_INVALIDA') {
        return
      }
    } finally {
      setCancelando(false)
    }
    solicitudConsulta.current += 1
    solicitudUbicaciones.current += 1
    setConsulta(null)
    setFiltros({ precinto: '', cmDestino: '' })
    setUbicaciones({})
    setSinUbicacion({})
    setMapa(null)
    setSeleccionado(null)
    setCargandoBolsines(false)
    setCargandoUbicaciones(false)
    setErrorConsulta('')
    setErrorUbicaciones('')
    setAvisoOperacion(null)
    setCancelada(true)
  }

  function volverAConsultar() {
    setCancelada(false)
    void cargarBolsines({ precinto: '', cmDestino: '' }, { reiniciarUbicaciones: true })
  }

  function seleccionarBolsin(numeroBolsin) {
    setSeleccionado(numeroBolsin)
    setErrorDialogo('')
    setAvisoOperacion(null)
  }

  function cerrarDialogo() {
    if (notificacionEnCurso.current) {
      return
    }
    setDialogoAbierto(false)
    setErrorDialogo('')
  }

  const bolsines = consulta?.bolsines ?? []
  const total = consulta?.total ?? 0
  const mostrados = consulta?.mostrados ?? bolsines.length
  const filtrosAplicados = consulta?.filtros ?? { precinto: null, cmDestino: null }
  const hayFiltros = Boolean(filtrosAplicados.precinto || filtrosAplicados.cmDestino)
  const comisionesDestino = consulta?.comisionesDestino ?? []
  const comision = consulta?.cm ?? sesion?.comisionMedica ?? null

  const bolsinesUbicados = bolsines.filter((bolsin) => ubicaciones[bolsin.numeroBolsin])
  const bolsinesSinUbicacion = bolsines.filter((bolsin) => sinUbicacion[bolsin.numeroBolsin])
  const numerosFallidos = bolsinesSinUbicacion.map((bolsin) => bolsin.numeroBolsin)

  const seleccionadoActual = bolsines.find((bolsin) => bolsin.numeroBolsin === seleccionado) ?? null
  const ubicacionSeleccionada = seleccionadoActual
    ? ubicaciones[seleccionadoActual.numeroBolsin] ?? null
    : null

  const mensajeA3 = bolsinesSinUbicacion.length === 0
    ? ''
    : bolsinesUbicados.length === 0
      ? MENSAJE_A3_TOTAL
      : `No se pudo obtener la ubicación de ${bolsinesSinUbicacion.length} ${
          bolsinesSinUbicacion.length === 1 ? 'bolsín' : 'bolsines'
        }.`

  const mapaPendiente = cargandoUbicaciones || !ubicacionesConsultadas
  const mostrarMapa = bolsines.length > 0
    && (bolsinesUbicados.length > 0 || (mapaPendiente && !errorUbicaciones))

  function descripcionUbicacion(numeroBolsin, esperando) {
    const ubicacion = ubicaciones[numeroBolsin]
    if (ubicacion) {
      return {
        disponible: true,
        texto: `GPS ${ubicacion.fechaHoraActualizacion} · ${ubicacion.latitud.toFixed(6)}, ${ubicacion.longitud.toFixed(6)}`
      }
    }
    const motivo = sinUbicacion[numeroBolsin]
    if (motivo) {
      return {
        disponible: false,
        texto: `Sin ubicación: ${MOTIVOS_SIN_UBICACION[motivo] || 'No informada por el GPS'}`
      }
    }
    return {
      disponible: false,
      texto: esperando ? 'Consultando ubicación…' : 'Sin ubicación disponible'
    }
  }

  function reintentarUbicaciones() {
    const numeros = numerosFallidos.length > 0
      ? numerosFallidos
      : bolsines
        .map((bolsin) => bolsin.numeroBolsin)
        .filter((numero) => !ubicaciones[numero])
    void consultarUbicaciones(numeros, { acumular: true })
  }

  function notificarBolsin(numeroBolsin) {
    if (!ubicaciones[numeroBolsin]) {
      return
    }
    setSeleccionado(numeroBolsin)
    setErrorDialogo('')
    setAvisoOperacion(null)
    setDialogoAbierto(true)
  }

  async function confirmarNotificacion() {
    if (!seleccionadoActual || !ubicacionSeleccionada || notificacionEnCurso.current) {
      return
    }
    notificacionEnCurso.current = true
    setNotificando(true)
    setErrorDialogo('')

    try {
      const resultado = await notificar(seleccionadoActual.numeroBolsin)
      setDialogoAbierto(false)
      setSeleccionado(null)
      // El backend cerró la consulta (finCU); se inicia otra para seguir operando.
      await cargarBolsines(filtros, { reiniciarUbicaciones: true })
      setAvisoOperacion({
        severity: 'success',
        mensaje: resultado.mensaje,
        detalle: `Destinatario: ${resultado.destinatario} · ${resultado.fechaHora}`
      })
    } catch (fallo) {
      const normalizado = normalizarError(fallo)
      const numero = seleccionadoActual.numeroBolsin
      if (normalizado.codigo === SIN_CONSULTA_EN_CURSO) {
        setDialogoAbierto(false)
        setSeleccionado(null)
        await cargarBolsines(filtros, { reiniciarUbicaciones: true })
        setAvisoOperacion({
          severity: 'warning',
          mensaje: 'La consulta se reinició. Seleccione el bolsín y confirme el envío nuevamente.'
        })
      } else if (normalizado.codigo === 'BOLSIN_FUERA_DE_TRANSITO') {
        setDialogoAbierto(false)
        setSeleccionado(null)
        await cargarBolsines(filtros, { reiniciarUbicaciones: true })
        setAvisoOperacion({ severity: 'warning', mensaje: normalizado.mensaje })
      } else if (normalizado.codigo === 'SIN_UBICACION') {
        setUbicaciones((anteriores) => {
          const siguientes = { ...anteriores }
          delete siguientes[numero]
          return siguientes
        })
        setSinUbicacion((anteriores) => ({ ...anteriores, [numero]: 'SIN_RESPUESTA' }))
        setErrorDialogo(`${normalizado.mensaje} Cierre el diálogo y reintente la obtención de ubicaciones.`)
      } else {
        setErrorDialogo(normalizado.mensaje)
      }
    } finally {
      notificacionEnCurso.current = false
      setNotificando(false)
    }
  }

  const mensajeA1 = consulta?.mensaje || MENSAJE_A1
  const mensajeA2 = consulta?.mensaje
    || 'No hay bolsines que coincidan con los filtros aplicados.'
  const sinResultados = Boolean(consulta) && total > 0 && bolsines.length === 0
  const mensajeMapaVacio = errorUbicaciones
    ? 'No se pudieron obtener ubicaciones. Use Reintentar para volver a consultar el GPS.'
    : bolsinesSinUbicacion.length > 0
      ? 'No hay bolsines con ubicación disponible.'
      : 'No hay marcadores para los bolsines y filtros actuales.'

  if (cancelada) {
    return (
      <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
        <EncabezadoCM
          cerrando={cerrando}
          onCerrarSesion={onCerrarSesion}
        />
        <Container maxWidth="xl" sx={{ py: { xs: 2, md: 3 } }}>
          <Typography variant="h5" component="h1" fontWeight={600} sx={{ mb: 2 }}>
            Seguimiento de bolsines
          </Typography>
          <AvisoEstado
            severity="info"
            mensaje="Se canceló la consulta. No se envió ningún correo ni se modificó ningún bolsín."
            accion={{ etiqueta: 'Volver a consultar', onClick: volverAConsultar }}
          />
        </Container>
      </Box>
    )
  }

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <EncabezadoCM
        cerrando={cerrando}
        onCerrarSesion={onCerrarSesion}
      />

      <Container maxWidth="xl" sx={{ py: { xs: 2, md: 3 } }}>
        <Stack
          direction={{ xs: 'column', sm: 'row' }}
          spacing={1.5}
          alignItems={{ xs: 'stretch', sm: 'flex-start' }}
          sx={{ mb: 2 }}
        >
          <Box sx={{ flexGrow: 1, minWidth: 0 }}>
            <Typography variant="h5" component="h1" fontWeight={600}>
              Seguimiento de bolsines
            </Typography>
            <Typography variant="body1" sx={{ mt: 0.5 }}>
              <Box component="span" fontWeight={600}>Comisión médica del usuario logueado:</Box>{' '}
              {comision ? `${comision.codigo} — ${comision.nombre}` : 'Sin comisión médica asignada'}
            </Typography>
            <Typography variant="body2" color="text.secondary">
              Consulte los bolsines en tránsito de {comision?.nombre || 'su comisión médica'} y
              notifique su ubicación al GCM destino.
            </Typography>
          </Box>
          {consulta && (
            <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1}>
              <Button
                variant="outlined"
                startIcon={<RefreshOutlined />}
                onClick={actualizarConsulta}
                disabled={cargandoBolsines || cancelando}
                sx={{ whiteSpace: 'nowrap' }}
              >
                Actualizar
              </Button>
              <Button
                variant="outlined"
                color="inherit"
                startIcon={<CancelOutlined />}
                onClick={cancelar}
                disabled={cancelando || notificando}
                sx={{ whiteSpace: 'nowrap' }}
              >
                Cancelar consulta
              </Button>
            </Stack>
          )}
        </Stack>

        {cargandoBolsines && consulta && <LinearProgress sx={{ mb: 2 }} />}

        {errorConsulta && (
          <AvisoEstado
            severity="error"
            mensaje={errorConsulta}
            accion={{
              etiqueta: 'Reintentar consulta',
              onClick: reintentarConsulta,
              disabled: cargandoBolsines
            }}
            sx={{ mb: 2 }}
          />
        )}

        {!consulta && cargandoBolsines && (
          <>
            <AvisoEstado severity="info" mensaje="Consultando bolsines…" cargando sx={{ mb: 2 }} />
            <EsqueletoSeguimiento />
          </>
        )}

        {consulta && total === 0 && (
          <AvisoEstado
            severity="info"
            mensaje={mensajeA1}
            accion={{
              etiqueta: 'Volver a consultar',
              onClick: actualizarConsulta,
              disabled: cargandoBolsines
            }}
          />
        )}

        {consulta && total > 0 && (
          <>
            <FiltrosBolsines
              valores={filtros}
              comisionesDestino={comisionesDestino}
              cargando={cargandoBolsines}
              error={errorFiltro}
              onAplicar={aplicarFiltros}
              onLimpiar={limpiarFiltros}
              onLimpiarError={() => setErrorFiltro('')}
              onValidacionInvalida={setErrorFiltro}
            />

            <IndicadorFiltros
              filtros={filtrosAplicados}
              total={total}
              mostrados={mostrados}
            />

            {avisoOperacion && (
              <AvisoEstado
                severity={avisoOperacion.severity}
                mensaje={avisoOperacion.mensaje}
                onClose={() => setAvisoOperacion(null)}
                sx={{ mt: 2 }}
              >
                {avisoOperacion.detalle && (
                  <Typography variant="body2" sx={{ mt: 0.5 }}>
                    {avisoOperacion.detalle}
                  </Typography>
                )}
              </AvisoEstado>
            )}

            {sinResultados && (
              <AvisoEstado
                severity="warning"
                mensaje={mensajeA2}
                accion={hayFiltros ? {
                  etiqueta: 'Limpiar filtros',
                  onClick: limpiarFiltros,
                  disabled: cargandoBolsines
                } : undefined}
                sx={{ mt: 2 }}
              />
            )}

            {errorUbicaciones && (
              <AvisoEstado
                severity="error"
                mensaje={errorUbicaciones}
                accion={{
                  etiqueta: cargandoUbicaciones ? 'Reintentando…' : 'Reintentar ubicaciones',
                  onClick: reintentarUbicaciones,
                  disabled: cargandoUbicaciones
                }}
                sx={{ mt: 2 }}
              />
            )}

            {!errorUbicaciones && mensajeA3 && (
              <AvisoEstado
                severity="warning"
                mensaje={mensajeA3}
                accion={{
                  etiqueta: cargandoUbicaciones ? 'Reintentando…' : 'Reintentar',
                  onClick: reintentarUbicaciones,
                  disabled: cargandoUbicaciones
                }}
                sx={{ mt: 2 }}
              >
                <Box component="ul" sx={{ m: 0, mt: 0.5, pl: 2.5 }}>
                  {bolsinesSinUbicacion.map((bolsin) => (
                    <li key={bolsin.numeroBolsin}>
                      <Typography variant="body2">
                        Bolsín {bolsin.numeroBolsin}:{' '}
                        {MOTIVOS_SIN_UBICACION[sinUbicacion[bolsin.numeroBolsin]]
                          || 'Sin ubicación informada'}
                      </Typography>
                    </li>
                  ))}
                </Box>
              </AvisoEstado>
            )}

            <Box
              sx={{
                display: 'grid',
                gridTemplateColumns: { xs: '1fr', md: 'minmax(0, 1.4fr) minmax(320px, 1fr)' },
                gap: 2,
                alignItems: 'start',
                mt: 2
              }}
            >
              {mostrarMapa ? (
                <MapaBolsines
                  bolsines={bolsines}
                  ubicaciones={ubicaciones}
                  mapa={mapa}
                  cargando={cargandoUbicaciones}
                  seleccionado={seleccionado}
                  onSeleccionar={seleccionarBolsin}
                  onNotificar={notificarBolsin}
                />
              ) : (
                <MapaNoDisponible mensaje={mensajeMapaVacio} />
              )}

              <ListaBolsines
                bolsines={bolsines}
                seleccionado={seleccionado}
                cargandoUbicaciones={cargandoUbicaciones}
                descripcionUbicacion={descripcionUbicacion}
                onSeleccionar={seleccionarBolsin}
              />
            </Box>
          </>
        )}
      </Container>

      <DialogoConfirmacionCorreo
        abierto={dialogoAbierto}
        bolsin={seleccionadoActual}
        ubicacion={ubicacionSeleccionada}
        enviando={notificando}
        error={errorDialogo}
        onConfirmar={confirmarNotificacion}
        onCerrar={cerrarDialogo}
      />
    </Box>
  )
}

function EsqueletoSeguimiento() {
  return (
    <Box
      sx={{
        display: 'grid',
        gridTemplateColumns: { xs: '1fr', md: 'minmax(0, 1.4fr) minmax(320px, 1fr)' },
        gap: 2
      }}
    >
      <Skeleton variant="rounded" height={420} />
      <Skeleton variant="rounded" height={420} />
    </Box>
  )
}

function MapaNoDisponible({ mensaje }) {
  return (
    <Paper
      variant="outlined"
      sx={{
        minHeight: { xs: 280, md: 420 },
        display: 'grid',
        placeItems: 'center',
        p: 3,
        bgcolor: 'grey.50'
      }}
    >
      <Stack alignItems="center" spacing={1} sx={{ maxWidth: 360 }}>
        <MapOutlined color="disabled" sx={{ fontSize: 48 }} />
        <Typography color="text.secondary" align="center">
          {mensaje}
        </Typography>
      </Stack>
    </Paper>
  )
}
