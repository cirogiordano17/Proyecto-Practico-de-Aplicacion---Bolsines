import { useEffect, useState } from 'react'
import Alert from '@mui/material/Alert'
import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import Inventory2Outlined from '@mui/icons-material/Inventory2Outlined'
import LogoutOutlined from '@mui/icons-material/LogoutOutlined'
import { alInvalidarseSesion, normalizarError } from './api/cliente'
import { cerrarSesion } from './api/sesion'
import PantallaInicioSesion from './paginas/PantallaInicioSesion'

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
    <PantallaSesionIniciada
      sesion={sesion}
      cerrando={cerrando}
      onCerrarSesion={manejarCierreSesion}
    />
  )
}

function PantallaSesionIniciada({ sesion, cerrando, onCerrarSesion }) {
  const comision = sesion.comisionMedica

  return (
    <Box sx={{ minHeight: '100vh', bgcolor: 'background.default' }}>
      <AppBar position="static" elevation={1}>
        <Toolbar sx={{ gap: 1.5 }}>
          <Inventory2Outlined sx={{ display: { xs: 'none', sm: 'block' } }} />
          <Box sx={{ flexGrow: 1, minWidth: 0 }}>
            <Typography variant="subtitle1" fontWeight={600} noWrap color="inherit">
              Sistema de Bolsines
            </Typography>
            <Typography variant="caption" noWrap color="inherit" sx={{ display: 'block', opacity: 0.85 }}>
              Seguimiento de bolsines
            </Typography>
          </Box>
          <Box sx={{ display: { xs: 'none', sm: 'block' }, textAlign: 'right', minWidth: 0 }}>
            <Typography variant="body2" noWrap color="inherit">
              {sesion.usuario}
            </Typography>
            <Typography variant="caption" noWrap color="inherit" sx={{ display: 'block', opacity: 0.85 }}>
              {comision ? `${comision.codigo} — ${comision.nombre}` : 'Sin comisión asignada'}
            </Typography>
          </Box>
          <Button
            color="inherit"
            variant="outlined"
            size="small"
            startIcon={<LogoutOutlined />}
            onClick={onCerrarSesion}
            disabled={cerrando}
            sx={{ whiteSpace: 'nowrap' }}
          >
            {cerrando ? 'Cerrando…' : (
              <>
                <Box component="span" sx={{ display: { xs: 'none', sm: 'inline' } }}>
                  Cerrar sesión
                </Box>
                <Box component="span" sx={{ display: { xs: 'inline', sm: 'none' } }}>
                  Salir
                </Box>
              </>
            )}
          </Button>
        </Toolbar>
      </AppBar>

      <Container component="main" maxWidth="md" sx={{ py: { xs: 3, sm: 6 } }}>
        <Paper elevation={2} sx={{ p: { xs: 3, sm: 4 }, borderRadius: 2 }}>
          <Typography variant="h5" component="h1" gutterBottom>
            Seguimiento de bolsines
          </Typography>
          <Typography color="text.secondary">
            Sesión iniciada como {sesion.usuario}.
          </Typography>
          <Typography color="text.secondary">
            {comision
              ? `Comisión Médica: ${comision.codigo} — ${comision.nombre}`
              : 'No está asignado a una comisión médica.'}
          </Typography>
          <Alert severity="info" sx={{ mt: 3 }}>
            La consulta de bolsines se habilitará al completar la pantalla de seguimiento.
          </Alert>
        </Paper>
      </Container>
    </Box>
  )
}
