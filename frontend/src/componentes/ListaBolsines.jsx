import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import Divider from '@mui/material/Divider'
import List from '@mui/material/List'
import ListItem from '@mui/material/ListItem'
import ListItemButton from '@mui/material/ListItemButton'
import ListItemText from '@mui/material/ListItemText'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

export default function ListaBolsines({
  bolsines,
  seleccionado,
  cargandoUbicaciones,
  descripcionUbicacion,
  onSeleccionar
}) {
  return (
    <Paper variant="outlined" sx={{ overflow: 'hidden' }}>
      <Box sx={{ px: 2, py: 1.5, display: 'flex', alignItems: 'center', gap: 1 }}>
        <Typography variant="subtitle1" fontWeight={600} sx={{ flexGrow: 1 }}>
          Bolsines en tránsito
        </Typography>
        <Chip size="small" label={bolsines.length} />
      </Box>
      <Divider />

      {bolsines.length === 0 ? (
        <Box sx={{ p: 3 }}>
          <Typography color="text.secondary" align="center">
            No hay bolsines para los filtros seleccionados.
          </Typography>
        </Box>
      ) : (
        <List disablePadding aria-label="Listado de bolsines en tránsito">
          {bolsines.map((bolsin, indice) => {
            const descripcion = descripcionUbicacion(bolsin.numeroBolsin, cargandoUbicaciones)
            return (
              <Box key={bolsin.numeroBolsin}>
                {indice > 0 && <Divider component="li" />}
                <ListItem disablePadding>
                  <ListItemButton
                    selected={seleccionado === bolsin.numeroBolsin}
                    onClick={() => onSeleccionar(bolsin.numeroBolsin)}
                    sx={{ alignItems: 'flex-start', py: 1.5 }}
                  >
                    <ListItemText
                      primary={
                        <Stack direction="row" spacing={1} alignItems="center" flexWrap="wrap">
                          <Typography component="span" fontWeight={700}>
                            Bolsín {bolsin.numeroBolsin}
                          </Typography>
                          <Chip
                            size="small"
                            color={bolsin.estado === 'Enviado' ? 'success' : 'default'}
                            label={bolsin.estado || 'Sin estado'}
                          />
                        </Stack>
                      }
                      secondary={
                        <Stack spacing={0.25} sx={{ mt: 0.5 }}>
                          <Typography variant="body2" color="text.secondary">
                            Precinto {bolsin.numeroPrecinto || 'sin registrar'} · Destino{' '}
                            {bolsin.cmDestino?.codigo}
                          </Typography>
                          <Typography
                            variant="caption"
                            color={descripcion?.disponible ? 'success.dark' : 'text.secondary'}
                          >
                            {descripcion?.texto}
                          </Typography>
                        </Stack>
                      }
                      secondaryTypographyProps={{ component: 'div' }}
                    />
                  </ListItemButton>
                </ListItem>
              </Box>
            )
          })}
        </List>
      )}
    </Paper>
  )
}
