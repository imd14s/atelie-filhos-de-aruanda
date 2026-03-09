import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import viteCompression from 'vite-plugin-compression'

import { VitePWA } from 'vite-plugin-pwa'

// https://vite.dev/config/
export default defineConfig({
    plugins: [
        react(),
        tailwindcss(),
        viteCompression({
            algorithm: 'gzip',
            ext: '.gz',
        }),
        viteCompression({
            algorithm: 'brotliCompress',
            ext: '.br',
        }),
        VitePWA({
            registerType: 'autoUpdate',
            manifest: {
                name: 'Ateliê Filhos de Aruanda',
                short_name: 'AteliêAruanda',
                description: 'Artesanato Espiritual e Axé em cada detalhe',
                theme_color: '#0f2A44',
                icons: [
                    {
                        src: 'pwa-192x192.png',
                        sizes: '192x192',
                        type: 'image/png'
                    },
                    {
                        src: 'pwa-512x512.png',
                        sizes: '512x512',
                        type: 'image/png',
                        purpose: 'any maskable'
                    }
                ]
            }
        })
    ],
    build: {
        reportCompressedSize: false,
        rollupOptions: {
            output: {
                manualChunks: {
                    'vendor-react': ['react', 'react-dom', 'react-router-dom'],
                    'vendor-utils': ['axios', 'clsx', 'tailwind-merge'],
                    'vendor-icons': ['lucide-react'],
                },
            },
        },
    },
    resolve: {
        alias: {
            'buffer/': 'buffer',
            'buffer': 'buffer',
            '@': '/src',
        },
    },
    define: {
        global: 'window',
        'process.env': {},
    },
})
