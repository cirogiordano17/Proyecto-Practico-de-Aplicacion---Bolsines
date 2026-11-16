import Box from '@mui/material/Box'
import Chip from '@mui/material/Chip'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'

export default function IndicadorFiltros({ filtros, total, mostrados }) {
  const hayFiltros = Boolean(filtros?.precinto || filtros?.cmDestino)
  if (!hayFiltros) {
    return null
  }

  return (
    <Paper variant="outlined" sx={{ px: 2, py: 1.25 }}>
      <Stack direction="row" alignItems="center" flexWrap="wrap" gap={1}>
        <Typography variant="body2" fontWeight={600}>
          Filtros activos:
        </Typography>
        {filtros.precinto && (
          <Chip size="small" color="primary" variant="outlined" label={`Precinto ${filtros.precinto}`} />
        )}
        {filtros.cmDestino && (
          <Chip size="small" color="primary" variant="outlined" label={`CM destino ${filtros.cmDestino}`} />
        )}
        <Box sx={{ flexGrow: 1 }} />
        <Typography variant="body2" color="text.secondary">
          Mostrando {mostrados} de {total} bolsines
        </Typography>
      </Stack>
    </Paper>
  )
}
