import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Chip from '@mui/material/Chip'
import Divider from '@mui/material/Divider'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import EmailOutlined from '@mui/icons-material/EmailOutlined'

export default function PanelBolsinSeleccionado({
  bolsin,
  ubicacion,
  descripcionUbicacion,
  onConfirmar
}) {
  if (!bolsin) {
    return (
      <Paper variant="outlined" sx={{ p: 2.5 }}>
        <Typography variant="subtitle1" fontWeight={600} gutterBottom>
          Bolsín seleccionado
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Seleccione un bolsín en el mapa o en el listado para ver su resumen y notificar su
          ubicación al GCM destino.
        </Typography>
        <Button fullWidth variant="contained" startIcon={<EmailOutlined />} disabled sx={{ mt: 2 }}>
          Confirmar envío al GCM
        </Button>
      </Paper>
    )
  }

  const tieneUbicacion = Boolean(ubicacion)
  const descripcion = descripcionUbicacion(bolsin.numeroBolsin, false)

  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Stack direction="row" alignItems="center" spacing={1} sx={{ mb: 1.5 }}>
        <Typography variant="subtitle1" fontWeight={600} sx={{ flexGrow: 1 }}>
          Bolsín seleccionado
        </Typography>
        <Chip
          size="small"
          color={bolsin.estado === 'Enviado' ? 'success' : 'default'}
          label={bolsin.estado || 'Sin estado'}
        />
      </Stack>

      <Stack spacing={1} divider={<Divider flexItem />}>
        <Dato etiqueta="Número" valor={bolsin.numeroBolsin} />
        <Dato etiqueta="Precinto" valor={bolsin.numeroPrecinto || 'Sin precinto registrado'} />
        <Dato
          etiqueta="CM destino"
          valor={`${bolsin.cmDestino?.codigo || '—'} — ${bolsin.cmDestino?.nombre || 'Sin datos'}`}
        />
        <Dato etiqueta="Último cambio de estado" valor={bolsin.fechaHoraUltimoCambio || 'Sin fecha'} />
        {tieneUbicacion ? (
          <>
            <Dato
              etiqueta="Última actualización GPS"
              valor={ubicacion.fechaHoraActualizacion}
            />
            <Dato
              etiqueta="Coordenadas"
              valor={`${ubicacion.latitud.toFixed(6)}, ${ubicacion.longitud.toFixed(6)}`}
            />
          </>
        ) : (
          <Typography variant="body2" color="text.secondary">
            {descripcion?.texto}
          </Typography>
        )}
      </Stack>

      {!tieneUbicacion && (
        <Alert severity="warning" sx={{ mt: 2 }}>
          La notificación se habilita cuando el GPS informa las coordenadas del bolsín.
        </Alert>
      )}

      <Button
        fullWidth
        variant="contained"
        startIcon={<EmailOutlined />}
        onClick={onConfirmar}
        disabled={!tieneUbicacion}
        sx={{ mt: 2 }}
      >
        Confirmar envío al GCM
      </Button>
    </Paper>
  )
}

function Dato({ etiqueta, valor }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary" sx={{ display: 'block' }}>
        {etiqueta}
      </Typography>
      <Typography variant="body2">{valor}</Typography>
    </Box>
  )
}
