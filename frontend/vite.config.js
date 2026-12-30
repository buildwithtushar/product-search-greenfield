import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: 'localhost',
    strictPort: true,
    proxy: {
      '/api/v1/products/search': {
        target: 'http://127.0.0.1:8080',
        configure(proxy) {
          proxy.on('proxyReq', (request) => {
            if (process.env.DEV_VIEWER_TOKEN) {
              request.setHeader('Authorization', `Bearer ${process.env.DEV_VIEWER_TOKEN}`)
            }
          })
        },
      },
    },
  },
})
