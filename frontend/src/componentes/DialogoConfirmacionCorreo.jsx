import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import CircularProgress from '@mui/material/CircularProgress'
import Dialog from '@mui/material/Dialog'
import DialogActions from '@mui/material/DialogActions'
import DialogContent from '@mui/material/DialogContent'
import DialogContentText from '@mui/material/DialogContentText'
import DialogTitle from '@mui/material/DialogTitle'
import Typography from '@mui/material/Typography'
import EmailOutlined from '@mui/icons-material/EmailOutlined'

export default function DialogoConfirmacionCorreo({
  abierto,
  bolsin,
  ubicacion,
  enviando,
  error,
  onConfirmar,
  onCerrar
}) {
  return (
    <Dialog
      open={abierto}
      onClose={() => {
        if (!enviando) {
          onCerrar()
        }
      }}
      fullWidth
      maxWidth="sm"
    >
      <DialogTitle>Confirmar notificación al GCM</DialogTitle>
      <DialogContent>
        {bolsin && (
          <>
            <DialogContentText>
              ¿Desea enviar un correo al GCM de{' '}
              <strong>{bolsin.cmDestino?.codigo}</strong> informando la ubicación del bolsín{' '}
              <strong>{bolsin.numeroBolsin}</strong>?
            </DialogContentText>
            <Box sx={{ mt: 2 }}>
              <Typography variant="body2" color="text.secondary">
                Destino: {bolsin.cmDestino?.nombre}
              </Typography>
              <Typography variant="body2" color="text.secondary">
                Precinto: {bolsin.numeroPrecinto || 'Sin precinto'}
              </Typography>
              {ubicacion && (
                <>
                  <Typography variant="body2" color="text.secondary">
                    Última actualización: {ubicacion.fechaHoraActualizacion}
                  </Typography>
                  <Typography variant="body2" color="text.secondary">
                    Coordenadas: {ubicacion.latitud.toFixed(6)}, {ubicacion.longitud.toFixed(6)}
                  </Typography>
                </>
              )}
            </Box>
          </>
        )}
        {error && (
          <Alert severity="error" sx={{ mt: 2 }}>
            {error}
          </Alert>
        )}
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onCerrar} disabled={enviando}>
          Cancelar
        </Button>
        <Button
          variant="contained"
          startIcon={enviando ? undefined : <EmailOutlined />}
          onClick={onConfirmar}
          disabled={enviando || !bolsin || !ubicacion}
        >
          {enviando ? (
            <>
              <CircularProgress size={18} color="inherit" sx={{ mr: 1 }} />
              Enviando…
            </>
          ) : (
            'Enviar correo'
          )}
        </Button>
      </DialogActions>
    </Dialog>
  )
}
