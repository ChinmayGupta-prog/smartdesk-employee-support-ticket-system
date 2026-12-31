import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { CssBaseline, ThemeProvider, createTheme } from '@mui/material'
import App from './pages/Routes'
import { shouldRetry } from './api/retry'

const theme = createTheme({
  palette: {
    primary: { main: '#185FA5' },
    secondary: { main: '#00A6A6' },
    background: { default: '#F5F7FA' },
  },
  typography: {
    fontFamily: 'Inter, Segoe UI, sans-serif',
    h4: { fontWeight: 750 },
    h5: { fontWeight: 700 },
  },
  shape: { borderRadius: 10 },
})
ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <QueryClientProvider
        client={new QueryClient({ defaultOptions: { queries: { retry: shouldRetry } } })}
      >
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </QueryClientProvider>
    </ThemeProvider>
  </React.StrictMode>,
)
