import { useEffect, useState } from 'react'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import FormControl from '@mui/material/FormControl'
import InputLabel from '@mui/material/InputLabel'
import MenuItem from '@mui/material/MenuItem'
import Paper from '@mui/material/Paper'
import Select from '@mui/material/Select'
import Stack from '@mui/material/Stack'
import TextField from '@mui/material/TextField'
import Typography from '@mui/material/Typography'
import ClearOutlined from '@mui/icons-material/ClearOutlined'
import SearchOutlined from '@mui/icons-material/SearchOutlined'

export default function FiltrosBolsines({
  valores,
  comisionesDestino,
  cargando,
  error,
  onAplicar,
  onLimpiar,
  onLimpiarError,
  onValidacionInvalida
}) {
  const [precinto, setPrecinto] = useState(valores.precinto || '')
  const [cmDestino, setCmDestino] = useState(valores.cmDestino || '')

  useEffect(() => {
    setPrecinto(valores.precinto || '')
    setCmDestino(valores.cmDestino || '')
  }, [valores.precinto, valores.cmDestino])

  function manejarEnvio(evento) {
    evento.preventDefault()
    const limpio = precinto.trim()
    if (limpio && !/^\d+$/.test(limpio)) {
      onValidacionInvalida('El número de precinto debe contener solo dígitos.')
      return
    }
    onAplicar({ precinto: limpio, cmDestino })
  }

  function manejarLimpiar() {
    setPrecinto('')
    setCmDestino('')
    onLimpiar()
  }

  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography variant="subtitle2" color="text.secondary" gutterBottom>
        Filtrar bolsines en tránsito
      </Typography>
      <Box
        component="form"
        noValidate
        onSubmit={manejarEnvio}
        sx={{
          display: 'grid',
          gridTemplateColumns: { xs: '1fr', sm: 'minmax(0, 1fr) minmax(0, 1fr)' },
          gap: 2
        }}
      >
        <TextField
          label="Número de precinto"
          value={precinto}
          onChange={(evento) => {
            setPrecinto(evento.target.value)
            onLimpiarError()
          }}
          error={Boolean(error)}
          helperText={error || 'Coincidencia exacta; se ignoran espacios y ceros a la izquierda.'}
          placeholder="Ej.: 500103"
          InputLabelProps={{ shrink: true }}
          inputProps={{ inputMode: 'numeric', pattern: '[0-9]*' }}
          disabled={cargando}
          fullWidth
        />
        <FormControl fullWidth disabled={cargando}>
          <InputLabel id="filtro-cm-destino" shrink>CM destino</InputLabel>
          <Select
            labelId="filtro-cm-destino"
            label="CM destino"
            value={cmDestino}
            displayEmpty
            renderValue={(valor) => valor || 'TODAS'}
            onChange={(evento) => {
              setCmDestino(evento.target.value)
              onLimpiarError()
            }}
          >
            <MenuItem value="">TODAS</MenuItem>
            {comisionesDestino.map((comision) => (
              <MenuItem key={comision.codigo} value={comision.codigo}>
                {comision.codigo} — {comision.nombre}
              </MenuItem>
            ))}
          </Select>
        </FormControl>
        <Stack
          direction="row"
          spacing={1}
          sx={{ gridColumn: { xs: 'auto', sm: '1 / -1' }, flexWrap: 'wrap', gap: 1 }}
        >
          <Button
            type="submit"
            variant="contained"
            startIcon={<SearchOutlined />}
            disabled={cargando}
          >
            Aplicar filtros
          </Button>
          <Button
            type="button"
            variant="text"
            startIcon={<ClearOutlined />}
            onClick={manejarLimpiar}
            disabled={cargando}
          >
            Limpiar filtros
          </Button>
        </Stack>
      </Box>
    </Paper>
  )
}
