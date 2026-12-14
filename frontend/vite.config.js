import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      // Tout /api passe par l'API Gateway (port 8080)
      // Les routes spécifiques ci-dessous permettent l'accès direct
      // en développement quand le gateway n'est pas lancé.
      '/api/payments': {
        target: 'http://localhost:8085',
        changeOrigin: true
      },
      '/api/events': {
        target: 'http://localhost:8083',
        changeOrigin: true
      },
      '/api/bookings': {
        target: 'http://localhost:8084',
        changeOrigin: true
      },
      '/api/customers': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      // Fallback global vers le gateway
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
