import cliente, { establecerIdSesion, limpiarIdSesion } from './cliente'

export async function iniciarSesion(usuario, password) {
  const { data } = await cliente.post('/sesiones', { usuario, password })
  establecerIdSesion(data.sesionId)
  return data
}

export async function obtenerSesionActual() {
  const { data } = await cliente.get('/sesiones/actual')
  return data
}

export async function cerrarSesion() {
  try {
    await cliente.delete('/sesiones/actual')
  } finally {
    limpiarIdSesion()
  }
}
