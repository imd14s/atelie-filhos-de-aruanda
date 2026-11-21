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
      // autoUpdate: o service worker novo faz skipWaiting + clientsClaim e assume
      // o controle na próxima navegação, recarregando o cliente para a versão nova
      // automaticamente. Garante que o usuário sempre receba o build mais recente
      // assim que estiver disponível, sem depender de fechar todas as abas.
      registerType: 'autoUpdate',
      workbox: {
        // Remove precaches de builds anteriores, evitando acúmulo de versões velhas.
        cleanupOutdatedCaches: true,
        skipWaiting: true,
        clientsClaim: true,
        // Navegações SEMPRE consultam a rede primeiro. O HTML em cache só é usado
        // offline. Isso impede que um SW antigo sirva um index.html obsoleto, que
        // aponta para chunks já removidos do servidor e gera tela branca no lazy().
        runtimeCaching: [
          {
            urlPattern: ({ request }) => request.mode === 'navigate',
            handler: 'NetworkFirst',
            options: {
              cacheName: 'store-html',
              networkTimeoutSeconds: 3,
              cacheableResponse: { statuses: [0, 200] },
              expiration: { maxEntries: 32, maxAgeSeconds: 60 * 60 * 24 },
            },
          },
        ],
      },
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
