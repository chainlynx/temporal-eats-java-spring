import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// ------------------------------------------------------------------
// Dev proxy forwards /api/* to the order-api service so the React
// code can just call fetch('/api/orders') and work identically in
// dev (vite), nginx (prod container), or Docker compose networks.
// ------------------------------------------------------------------
export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.VITE_API_BASE || 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: true,
  },
});
