import axios from 'axios'

const MENSAJE_ERROR_RED = 'No se pudo conectar con el servidor. Verifique que el backend esté activo.'
const MENSAJE_ERROR_TIEMPO = 'El servidor tardó demasiado en responder. Reintente.'
const MENSAJE_ERROR_GENERICO = 'No se pudo completar la operación. Reintente.'

let idSesion = null
let alSesionInvalidada = null

const cliente = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' }
})

cliente.interceptors.request.use((configuracion) => {
  if (idSesion) {
    configuracion.headers['X-Sesion-Id'] = idSesion
  }
  return configuracion
})

cliente.interceptors.response.use(
  (respuesta) => respuesta,
  (error) => {
    if (error.response?.data?.codigo === 'SESION_INVALIDA') {
      limpiarIdSesion()
      alSesionInvalidada?.()
    }
    return Promise.reject(error)
  }
)

export function establecerIdSesion(nuevoId) {
  idSesion = nuevoId || null
}

export function limpiarIdSesion() {
  idSesion = null
}

export function obtenerIdSesion() {
  return idSesion
}

export function alInvalidarseSesion(manejador) {
  alSesionInvalidada = manejador
  return () => {
    if (alSesionInvalidada === manejador) {
      alSesionInvalidada = null
    }
  }
}

export function normalizarError(error) {
  if (error?.response) {
    const datos = error.response.data
    if (datos && typeof datos === 'object' && datos.codigo) {
      return {
        codigo: datos.codigo,
        mensaje: datos.mensaje || MENSAJE_ERROR_GENERICO,
        detalles: Array.isArray(datos.detalles) ? datos.detalles : [],
        estadoHttp: error.response.status
      }
    }
    return {
      codigo: 'ERROR_INTERNO',
      mensaje: MENSAJE_ERROR_GENERICO,
      detalles: [],
      estadoHttp: error.response.status
    }
  }

  return {
    codigo: error?.code === 'ECONNABORTED' ? 'TIEMPO_AGOTADO' : 'ERROR_RED',
    mensaje: error?.code === 'ECONNABORTED' ? MENSAJE_ERROR_TIEMPO : MENSAJE_ERROR_RED,
    detalles: [],
    estadoHttp: null
  }
}

export default cliente
