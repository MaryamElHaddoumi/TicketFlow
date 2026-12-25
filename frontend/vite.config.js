import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api/bookings': {
        target: process.env.BOOKING_DEV_PROXY || 'http://localhost:8080',
        changeOrigin: true
      },
      // Other services continue through the shared API Gateway.
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        secure: false
      }
    }
  }
})
