# Sitemap Híbrido (Build + Serverless) para SEO

**Data de Criação:** 2026-07-15 20:13
**Agente:** OpenCode (Claude)

## Objetivo da Task

Substituir o sitemap estático atual (`public/sitemap.xml` com apenas 14 URLs institucionais) por um sistema híbrido que gera dinamicamente URLs de produtos, categorias, blog posts e planos de assinatura, funcionando tanto em Docker/Nginx (build-time) quanto em Vercel (serverless function).

## Arquivos a serem modificados/criados

| Arquivo | Ação | Finalidade |
|---|---|---|
| `store/scripts/generate-sitemap.ts` | **Criar** | Lógica central de geração (shared) |
| `store/api/sitemap.xml.ts` | **Criar** | Vercel serverless function |
| `store/package.json` | **Modificar** | Adicionar `prebuild` + dependências |
| `store/vercel.json` | **Modificar** | Roteamento do `/sitemap.xml` |
| `store/.gitignore` | **Modificar** | Garantir que `public/sitemap.xml` não seja versionado |

## Especificação Técnica Passo a Passo

### 1. Instalar dependências
```bash
npm install --save-dev sitemap tsx
```
- `sitemap` — geração do XML (SitemapStream + streamToPromise)
- `tsx` — execução de TypeScript no Node durante build

### 2. Criar `scripts/generate-sitemap.ts` — Módulo Compartilhado

**Função exportada:**
```typescript
export async function generateSitemapXml(): Promise<string>
```

**Fluxo interno:**
1. `BASE_URL = 'https://mundodearuanda.com.br'`
2. Extrair `VITE_API_URL` de `process.env` (fallback `http://localhost:8000`)
3. Criar `SitemapStream` com `hostname: BASE_URL`
4. Escrever ~20 páginas estáticas com changefreq/priority fixos
5. Fetch `GET {VITE_API_URL}/api/products` → `/produto/{slug}` (priority 0.8, changefreq weekly, lastmod: `product.updatedAt`)
6. Fetch `GET {VITE_API_URL}/api/categories` → `/categoria/{slug}` (priority 0.7, changefreq weekly)
7. Fetch `GET {VITE_API_URL}/api/blog/posts?page=0&size=100` (paginar via `totalPages`) → `/blog/{slug}` (priority 0.6, changefreq weekly, lastmod: `post.updatedAt`)
8. Fetch `GET {VITE_API_URL}/api/subscription-plans` → `/assinaturas/{id}` (priority 0.5, changefreq monthly)
9. End stream → `streamToPromise` → string XML
10. Retornar string

**Execução como script principal:**
- Chamar `generateSitemapXml()`
- Se `process.env.VERCEL` **não** existir → `fs.writeFileSync(path.resolve('./public/sitemap.xml'), xml)`
- Log de sucesso/erro

**Prioridades e frequências:**

| Rota | Changefreq | Priority | lastmod |
|---|---|---|---|
| `/` | daily | 1.0 | data atual |
| `/loja-de-artigos-religiosos` | daily | 0.9 | data atual |
| `/assinaturas` | weekly | 0.8 | data atual |
| `/blog` | weekly | 0.7 | data atual |
| `/sobre`, `/contato`, `/faq`, etc | monthly | 0.5–0.7 | data atual |
| `/termos`, `/privacidade`, `/cookies` | yearly | 0.3 | data atual |
| `/produto/{slug}` | weekly | 0.8 | `product.updatedAt` |
| `/categoria/{slug}` | weekly | 0.7 | data atual |
| `/blog/{slug}` | weekly | 0.6 | `post.updatedAt` |
| `/assinaturas/{id}` | monthly | 0.5 | data atual |

**Exclusões (não indexáveis):**
- `/perfil/*`, `/carrinho`, `/checkout`, `/redefinir-senha`, `/cancelar-inscricao`, `/verificar-newsletter`, `/store`

### 3. Criar `api/sitemap.xml.ts` — Serverless Function (Vercel)

```typescript
import { generateSitemapXml } from '../scripts/generate-sitemap';

export default async function handler(req: Request, res: Response) {
  const xml = await generateSitemapXml();
  res.setHeader('Content-Type', 'application/xml');
  res.setHeader('Cache-Control', 'public, max-age=3600, s-maxage=86400');
  res.status(200).send(xml);
}
```

### 4. Modificar `package.json`

Adicionar no `scripts`:
```json
"prebuild": "tsx scripts/generate-sitemap.ts"
```

### 5. Modificar `vercel.json`

Adicionar rewrite específica para `/sitemap.xml` **antes** do catch-all:
```json
"rewrites": [
  { "source": "/sitemap.xml", "destination": "/api/sitemap.xml" },
  { "source": "/(.*)", "destination": "/index.html" }
]
```

### 6. Modificar `.gitignore`

Adicionar: `public/sitemap.xml`

### 7. Observações sobre o sitemap atual

O sitemap atual (`public/sitemap.xml`) tem 14 URLs com algumas rotas em inglês (`/about`, `/ethics`, `/benefits`) em vez de português (`/sobre`, `/etica`, `/beneficios`). Faltam páginas como `/buscar`, `/beneficios`, `/etica`, `/sobre`. O novo script deve usar os nomes em português conforme as rotas reais da aplicação.

## Critérios de Aceitação / Validação

1. **Build Docker/Nginx**: `npm run prebuild` gera `public/sitemap.xml` com todas as URLs (estáticas + dinâmicas)
2. **Vercel**: `npm run build` não gera o arquivo (detecta `VERCEL` env); a rota `/sitemap.xml` é resolvida pela serverless function
3. **Cache**: serverless function define `Cache-Control` com `s-maxage=86400` (1 dia no CDN)
4. **Cobertura**: sitemap inclui ~20 páginas estáticas + N produtos + M categorias + P blog posts + K planos
5. **Exclusões**: rotas não indexáveis estão ausentes do sitemap
6. **Validação XML**: o XML gerado é válido contra o schema `sitemaps.org`
7. **robots.txt**: permanece inalterado (já referencia `sitemap.xml` corretamente)

## Árvore de Dependência

```
scripts/generate-sitemap.ts (lógica central)
  ├── usado por: prebuild → gera public/sitemap.xml (Docker/Nginx)
  └── usado por: api/sitemap.xml.ts → resposta on-the-fly (Vercel)
        └── vercel.json roteia /sitemap.xml → /api/sitemap.xml
```
