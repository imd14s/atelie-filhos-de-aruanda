# Entrega de Assets da Store — Cache e Recuperação de Chunks

## Responsável

Store (React + Vite) / infraestrutura de hospedagem.

## Objetivo

Garantir que, após um deploy, o navegador nunca tente carregar um chunk JavaScript antigo a
partir de um HTML em cache. Isso evita a tela branca intermitente ao navegar entre produtos.

## Contexto do incidente (2026-11-20)

Um `index.html` antigo servido pelo cache do Service Worker referenciava chunks com hash que
já não existiam no servidor (`EmptyState-CERDJMiV.js`, `ShopPage-D5gifGnl.js`). O fallback de SPA
respondeu `text/html` para essas URLs, o `import()` dinâmico rejeitou o módulo e, sem uma barreira
de erro, a árvore React inteira caiu. O sintoma parecia "loop de API", mas as requisições estavam
normais: o problema era HTML e chunk dessincronizados.

## Regras obrigatórias

### 1. HTML sempre fresco

- Navegações (`request.mode === 'navigate'`) devem usar `NetworkFirst` no Workbox.
- O cache de HTML (`store-html`) é **somente fallback offline**: no máximo 32 entradas por 24h.
- Não usar `navigateFallback: 'index.html'` como resposta primária de navegação.
- `index.html` e rotas SPA devem responder com
  `Cache-Control: no-cache, no-store, must-revalidate`.

### 2. Assets imutáveis

- Arquivos em `/assets/*` têm hash no nome e devem responder com
  `Cache-Control: public, max-age=31536000, immutable`.
- Nunca reutilizar o nome de um chunk entre builds.

### 3. Service Worker e resiliência

- `registerType: 'autoUpdate'`, `skipWaiting` e `clientsClaim` habilitados.
- `cleanupOutdatedCaches: true` para remover precaches de builds anteriores.
- `ErrorBoundary` global captura falhas de renderização. Quando o erro é de chunk lazy,
  desregistra os Service Workers e recarrega a página no máximo uma vez a cada 60 segundos.
- O fallback visual mantém a sessão do visitante e oferece um botão "Tentar novamente".

### 4. URLs de mídia

- `getImageUrl()` promove `http://` para `https://` quando a página está em HTTPS.
- `localhost` e `127.0.0.1` permanecem em HTTP para não quebrar o desenvolvimento local.

### 5. Ordem de deploy

1. Publicar os novos assets com hash.
2. Publicar o novo `index.html` apontando para eles.
3. Manter a versão anterior disponível por pelo menos um deploy (rollback).
4. Invalidar a CDN somente depois que os assets estiverem no ar.

## Arquivos de referência

- `store/vite.config.ts`
- `store/src/components/ErrorBoundary.tsx`
- `store/src/main.tsx`
- `store/src/utils/imageUtils.ts`
- `store/vercel.json`
- `store/Dockerfile`

## Validação

- `npm run typecheck`, `npm run lint` e `npm run build`.
- `npm test -- --runInBand`: 73 suítes / 531 testes verdes.
- Conferir que `dist/sw.js` contém a rota `store-html`.
