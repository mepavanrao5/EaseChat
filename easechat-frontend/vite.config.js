
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  preview: {
    allowedHosts: ['empathetic-unity-production-1fa8ac52.up.railway.app'],
  },
})
