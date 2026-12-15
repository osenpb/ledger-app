import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// auth_kt (identidad) en 8080; el ledger en 8084. Más específico primero.
// La conciliación sigue en el ledger; RECONCILIATION_URL la apunta a su propio servicio.
const ledger = 'http://localhost:8084'
const reconciliation = process.env.RECONCILIATION_URL ?? ledger

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: {
      '/api/auth': 'http://localhost:8080',
      '/api/admin': 'http://localhost:8080',
      '/api/reconciliations': reconciliation,
      '/api/bank-': reconciliation,
      '/api': ledger,
    },
  },
})
