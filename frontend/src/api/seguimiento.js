import cliente from './cliente'

export async function obtenerBolsines({ precinto, cmDestino } = {}) {
  const { data } = await cliente.get('/seguimiento/bolsines', {
    params: {
      precinto: precinto || undefined,
      cmDestino: cmDestino || undefined
    }
  })
  return data
}

export async function obtenerComisionesDestino() {
  const { data } = await cliente.get('/seguimiento/comisiones-destino')
  return data
}

export async function obtenerUbicaciones(numerosBolsines) {
  const { data } = await cliente.post('/seguimiento/ubicaciones', { numerosBolsines })
  return data
}

export async function notificar(numeroBolsin) {
  const { data } = await cliente.post('/seguimiento/notificaciones', { numeroBolsin })
  return data
}
