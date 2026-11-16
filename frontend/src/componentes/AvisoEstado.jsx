import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'

export default function AvisoEstado({
  severity = 'info',
  mensaje,
  cargando = false,
  accion,
  onClose,
  children,
  sx
}) {
  return (
    <Alert
      severity={severity}
      onClose={onClose}
      sx={sx}
      action={accion ? (
        <Button
          color="inherit"
          size="small"
          onClick={accion.onClick}
          disabled={accion.disabled}
          sx={{ whiteSpace: 'nowrap' }}
        >
          {accion.etiqueta}
        </Button>
      ) : undefined}
    >
      <Box sx={{ display: 'flex', alignItems: 'flex-start', gap: 1 }}>
        {cargando && <CircularProgress size={16} color="inherit" sx={{ mt: 0.25 }} />}
        <Box sx={{ minWidth: 0 }}>
          {mensaje}
          {children}
        </Box>
      </Box>
    </Alert>
  )
}
