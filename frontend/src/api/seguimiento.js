import cliente from './cliente'

/**
 * El EB elige la opción del CU 36: el backend crea la consulta de la sesión y
 * devuelve en una sola respuesta los bolsines, las ubicaciones y el mapa (D-26).
 */
export async function iniciarConsulta() {
  const { data } = await cliente.post('/seguimiento/consulta')
  return data
}

/** Filtra los bolsines ya cargados por la consulta, sin volver a consultar el GPS. */
export async function filtrarBolsines({ precinto, cmDestino } = {}) {
  const { data } = await cliente.get('/seguimiento/bolsines', {
    params: {
      precinto: precinto || undefined,
      cmDestino: cmDestino || undefined
    }
  })
  return data
}

/** Reintenta la ubicación de los bolsines que quedaron sin ella (A3). */
export async function reintentarObtenerUbicaciones(numerosBolsines) {
  const { data } = await cliente.post('/seguimiento/ubicaciones/reintento', { numerosBolsines })
  return data
}

/** Confirma el correo al GCM destino; la consulta termina en el backend. */
export async function notificar(numeroBolsin) {
  const { data } = await cliente.post('/seguimiento/notificaciones', { numeroBolsin })
  return data
}

/** El EB cancela la consulta (A4): el backend ejecuta finCU() y termina la consulta de la sesión. */
export async function cancelarConsulta() {
  await cliente.delete('/seguimiento/consulta')
}
