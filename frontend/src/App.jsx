import { useEffect, useState } from 'react'
import { alInvalidarseSesion, normalizarError } from './api/cliente'
import { cerrarSesion } from './api/sesion'
import PantallaInicioSesion from './paginas/PantallaInicioSesion'
import PantallaSeguimientoBolsines from './paginas/PantallaSeguimientoBolsines'

export default function App() {
  const [sesion, setSesion] = useState(null)
  const [aviso, setAviso] = useState('')
  const [cerrando, setCerrando] = useState(false)

  useEffect(() => alInvalidarseSesion(() => {
    setSesion(null)
    setCerrando(false)
    setAviso('La sesión no es válida. Inicie sesión nuevamente.')
  }), [])

  function tomarSesion(nuevaSesion) {
    setAviso('')
    setSesion(nuevaSesion)
  }

  async function manejarCierreSesion() {
    if (cerrando) {
      return
    }
    setCerrando(true)
    try {
      await cerrarSesion()
    } catch (fallo) {
      const normalizado = normalizarError(fallo)
      if (normalizado.codigo !== 'SESION_INVALIDA') {
        setAviso('La sesión se cerró en este navegador, pero no se pudo informar al servidor.')
      }
    } finally {
      setSesion(null)
      setCerrando(false)
    }
  }

  if (!sesion) {
    return <PantallaInicioSesion aviso={aviso} onSesionIniciada={tomarSesion} />
  }

  return (
    <PantallaSeguimientoBolsines
      sesion={sesion}
      cerrando={cerrando}
      onCerrarSesion={manejarCierreSesion}
    />
  )
}
