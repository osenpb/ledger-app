import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// auth_kt (identidad) en 8080; el ledger en 8084. Más específico primero.
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    proxy: {
      '/api/auth': 'http://localhost:8080',
      '/api/admin': 'http://localhost:8080',
      '/api': 'http://localhost:8084',
    },
  },
})
