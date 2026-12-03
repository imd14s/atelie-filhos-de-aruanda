# --- Stage 1: Build ---
FROM node:20-alpine AS builder
WORKDIR /app

ARG VITE_API_URL
ENV VITE_API_URL=$VITE_API_URL

ARG VITE_GOOGLE_CLIENT_ID
ENV VITE_GOOGLE_CLIENT_ID=$VITE_GOOGLE_CLIENT_ID

COPY package.json package-lock.json* ./
RUN npm install --legacy-peer-deps
COPY . .
RUN npx vite build --emptyOutDir

# --- Stage 2: Serve ---
FROM nginx:alpine
WORKDIR /usr/share/nginx/html
RUN rm -rf ./*
COPY --from=builder /app/dist .
RUN printf '%s\n' \
    'server {' \
    '    listen 80;' \
    '    server_name localhost;' \
    '    root /usr/share/nginx/html;' \
    '' \
    '    location = /index.html {' \
    '        add_header Cache-Control "no-cache, no-store, must-revalidate" always;' \
    '        try_files $uri =404;' \
    '    }' \
    '' \
    '    location ~* \.(?:js|css|woff2?|ttf|otf|png|jpe?g|gif|webp|svg|ico)$ {' \
    '        expires 1y;' \
    '        add_header Cache-Control "public, max-age=31536000, immutable" always;' \
    '        try_files $uri =404;' \
    '    }' \
    '' \
    '    location / {' \
    '        add_header Cache-Control "no-cache, no-store, must-revalidate" always;' \
    '        try_files $uri $uri/ /index.html;' \
    '    }' \
    '}' \
    > /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
