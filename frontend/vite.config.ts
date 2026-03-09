import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import viteCompression from 'vite-plugin-compression'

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
