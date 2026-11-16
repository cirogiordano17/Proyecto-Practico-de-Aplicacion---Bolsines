import AppBar from '@mui/material/AppBar'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Toolbar from '@mui/material/Toolbar'
import Typography from '@mui/material/Typography'
import Inventory2Outlined from '@mui/icons-material/Inventory2Outlined'
import LogoutOutlined from '@mui/icons-material/LogoutOutlined'

export default function EncabezadoCM({ sesion, comision, cerrando, onCerrarSesion }) {
  const textoComision = comision
    ? `${comision.codigo} — ${comision.nombre}`
    : 'Sin comisión médica asignada'

  return (
    <AppBar position="sticky" elevation={1}>
      <Toolbar sx={{ gap: 1.5 }}>
        <Inventory2Outlined sx={{ display: { xs: 'none', sm: 'block' } }} />
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography variant="subtitle1" fontWeight={600} noWrap color="inherit">
            Seguimiento de bolsines
          </Typography>
          <Typography variant="caption" noWrap color="inherit" sx={{ display: 'block', opacity: 0.9 }}>
            {sesion?.usuario} · {textoComision}
          </Typography>
        </Box>
        <Button
          color="inherit"
          variant="outlined"
          size="small"
          startIcon={<LogoutOutlined />}
          onClick={onCerrarSesion}
          disabled={cerrando}
          aria-label="Cerrar sesión"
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
  )
}
