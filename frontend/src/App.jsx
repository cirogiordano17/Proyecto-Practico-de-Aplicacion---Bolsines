import Box from '@mui/material/Box'
import Container from '@mui/material/Container'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'

export default function App() {
  return (
    <Container maxWidth="md" sx={{ py: { xs: 4, sm: 8 } }}>
      <Paper elevation={2} sx={{ p: { xs: 3, sm: 5 } }}>
        <Typography variant="h4" component="h1" gutterBottom>
          Sistema de Bolsines
        </Typography>
        <Typography variant="subtitle1" color="text.secondary" gutterBottom>
          CU 36 — Consultar seguimiento de bolsines
        </Typography>
        <Box sx={{ mt: 3 }}>
          <Typography>
            Estructura inicial del proyecto. El módulo de seguimiento se implementa
            a partir de la spec aprobada.
          </Typography>
        </Box>
      </Paper>
    </Container>
  )
}
