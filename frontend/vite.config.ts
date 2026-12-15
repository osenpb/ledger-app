import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// auth_kt (identidad) en 8080; el ledger en 8084. Más específico primero.
// La conciliación es su propio servicio (8085); RECONCILIATION_URL permite apuntar a otro.
const ledger = 'http://localhost:8084'
const reconciliation = process.env.RECONCILIATION_URL ?? 'http://localhost:8085'
// Los reportes también: reporting-service (8086); REPORTING_URL permite apuntar a otro.
const reporting = process.env.REPORTING_URL ?? 'http://localhost:8086'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: {
      '/api/auth': 'http://localhost:8080',
      '/api/admin': 'http://localhost:8080',
      '/api/reconciliations': reconciliation,
      '/api/bank-': reconciliation,
      '/api/reports': reporting,
      '/api': ledger,
    },
  },
})
