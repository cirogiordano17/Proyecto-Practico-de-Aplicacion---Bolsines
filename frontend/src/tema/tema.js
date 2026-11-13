import { createTheme } from '@mui/material/styles'

const tema = createTheme({
  palette: {
    mode: 'light',
    primary: { main: '#1565c0' },
    secondary: { main: '#00796b' },
    background: { default: '#f5f7fa' }
  },
  typography: {
    fontFamily: 'system-ui, -apple-system, "Segoe UI", Roboto, sans-serif'
  }
})

export default tema
