import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
    devtools: {
        // Remove this `apply` property to enable devtools for build as well
        apply: 'serve',
    },
    plugins: [react()],
    server: {
        host: '0.0.0.0',
        port: 5174,
        strictPort: true,
        proxy: {
            '/api/v1': {
                target: 'http://localhost:8888',
                configure: (proxy) => {
                    proxy.on('proxyReq', (req) => req.removeHeader('origin'))
                },
            },
        },
    },
})
