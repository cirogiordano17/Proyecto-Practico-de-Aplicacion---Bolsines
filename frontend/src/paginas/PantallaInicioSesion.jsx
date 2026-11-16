import { useState } from 'react'
import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import IconButton from '@mui/material/IconButton'
import InputAdornment from '@mui/material/InputAdornment'
import Paper from '@mui/material/Paper'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import Inventory2Outlined from '@mui/icons-material/Inventory2Outlined'
import Visibility from '@mui/icons-material/Visibility'
import VisibilityOff from '@mui/icons-material/VisibilityOff'
import { normalizarError } from '../api/cliente'
import { iniciarSesion } from '../api/sesion'

const MENSAJE_CREDENCIALES = 'El usuario o la contraseña no son correctos.'

export default function PantallaInicioSesion({ aviso, onSesionIniciada }) {
  const [usuario, setUsuario] = useState('')
  const [password, setPassword] = useState('')
  const [mostrarPassword, setMostrarPassword] = useState(false)
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  async function manejarEnvio(evento) {
    evento.preventDefault()
    if (enviando) {
      return
    }
    if (!usuario.trim() || !password) {
      setError('Ingrese el usuario y la contraseña.')
      return
    }

    setError('')
    setEnviando(true)
    try {
      const sesion = await iniciarSesion(usuario.trim(), password)
      onSesionIniciada(sesion)
    } catch (fallo) {
      const normalizado = normalizarError(fallo)
      setError(normalizado.estadoHttp === 401 ? MENSAJE_CREDENCIALES : normalizado.mensaje)
    } finally {
      setEnviando(false)
    }
  }

  const mensajeVisible = error || aviso

  return (
    <Box
      sx={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        px: 2,
        py: 4,
        background: 'linear-gradient(160deg, #e8f0fb 0%, #f5f7fa 55%, #e6f2f0 100%)'
      }}
    >
      <Paper
        elevation={4}
        sx={{
          width: '100%',
          maxWidth: 440,
          p: { xs: 3, sm: 4 },
          borderRadius: 3
        }}
      >
        <Box sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center', mb: 3 }}>
          <Box
            sx={{
              width: 56,
              height: 56,
              borderRadius: '50%',
              display: 'grid',
              placeItems: 'center',
              bgcolor: 'primary.main',
              color: 'primary.contrastText',
              mb: 2
            }}
          >
            <Inventory2Outlined fontSize="large" />
          </Box>
          <Typography variant="h5" component="h1" align="center" fontWeight={600}>
            Sistema de Bolsines
          </Typography>
          <Typography variant="body2" color="text.secondary" align="center" sx={{ mt: 0.5 }}>
            Consultar seguimiento de bolsines
          </Typography>
        </Box>

        {mensajeVisible && (
          <Alert severity="error" role="alert" sx={{ mb: 2 }}>
            {mensajeVisible}
          </Alert>
        )}

        <Box component="form" noValidate onSubmit={manejarEnvio}>
          <TextField
            label="Usuario"
            value={usuario}
            onChange={(evento) => setUsuario(evento.target.value)}
            autoComplete="username"
            autoFocus
            fullWidth
            required
            disabled={enviando}
            margin="normal"
          />
          <TextField
            label="Contraseña"
            type={mostrarPassword ? 'text' : 'password'}
            value={password}
            onChange={(evento) => setPassword(evento.target.value)}
            autoComplete="current-password"
            fullWidth
            required
            disabled={enviando}
            margin="normal"
            InputProps={{
              endAdornment: (
                <InputAdornment position="end">
                  <IconButton
                    aria-label={mostrarPassword ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                    onClick={() => setMostrarPassword((visible) => !visible)}
                    edge="end"
                    disabled={enviando}
                  >
                    {mostrarPassword ? <VisibilityOff /> : <Visibility />}
                  </IconButton>
                </InputAdornment>
              )
            }}
          />
          <Button
            type="submit"
            variant="contained"
            fullWidth
            size="large"
            disabled={enviando}
            sx={{ mt: 3, py: 1.25 }}
          >
            {enviando ? (
              <>
                <CircularProgress size={20} color="inherit" sx={{ mr: 1.5 }} />
                Ingresando…
              </>
            ) : (
              'Ingresar'
            )}
          </Button>
        </Box>
      </Paper>
    </Box>
  )
}
