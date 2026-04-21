# 🖼️ Media & Gallery - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Media & Gallery** é responsável pelo upload, armazenamento e gestão de arquivos de mídia (imagens, vídeos) para produtos, blog e outros conteúdos. Suporta múltiplos provedores de armazenamento (Cloudinary, Local) e fornece redimensionamento automático.

### Problemas Resolvidos

- Armazenamento desorganizado de imagens
- Sem redimensionamento para diferentes tamanhos
- Dificuldade em gerenciar mídia por categoria
- Sem suporte a vídeos

### Objetivos

1. Upload de imagens e vídeos
2. Provedores alternativos (Cloudinary, Local)
3. Categorização de mídia
4. Galeria centralizada de assets
5. Suporte a CDN

## APIs REST

### Media Upload (`/api/media`) - RBAC: ADMIN, EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/media` | Upload de mídia |
| GET | `/api/media` | Listar mídias |
| GET | `/api/media/{id}` | Detalhes da mídia |
| DELETE | `/api/media/{id}` | Remover mídia |

### Local Media (`/api/local-media`) - RBAC: PUBLIC (read), ADMIN (write)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/local-media/{**filename}` | Servir arquivo local |

### Product Images (`/api/products/images`) - RBAC: ADMIN, EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/products/images` | Upload de imagem de produto |
| DELETE | `/api/products/images/{id}` | Remover imagem |

### Product Variant (`/api/products/variants`) - RBAC: ADMIN, EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/products/{id}/variants` | Listar variantes |
| POST | `/api/products/{id}/variants` | Criar variante |
| PUT | `/api/products/variants/{id}` | Atualizar variante |
| DELETE | `/api/products/variants/{id}` | Remover variante |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `MediaApplicationService` | Orquestração de upload |
| `FileStorageService` | Interface para storage |
| `CloudinaryService` | Integração Cloudinary |
| `LocalStorageService` | Armazenamento local |
| `MediaAssetService` | Gestão de assets |

## Regras de Negócio

### 1. Upload de Arquivos

- Tipos permitidos: JPEG, PNG, GIF, WEBP, MP4, WEBM, MOV, M4V
- Tamanho máximo: 50MB (configurável via `MAX_UPLOAD_MB`)
- Geração automática de thumbnails (Cloudinary)
- **Detecção de Tipo:** Prioridade para o campo `type` do DTO. Caso ausente, utiliza detecção baseada na extensão do arquivo.
- **Persistência Local:** Mapeada via volume Docker para garantir durabilidade entre restarts.

### 2. Categorias de Mídia

| Categoria | Descrição |
|-----------|-----------|
| `products` | Imagens de produtos |
| `blog` | Imagens de posts |
| `banners` | Banners promocionais |
| `profiles` | Fotos de perfil |
| `general` | Outros |

### 3. Provedores de Storage

| Provider | Config | Uso |
|----------|--------|-----|
| Local | `app.storage.provider=local` | Desenvolvimento |
| Cloudinary | `app.storage.provider=cloudinary` | Produção (Legado) |
| S3/MinIO | `app.storage.provider=s3` | Produção (Novo) |

### 4. URLs de Mídia

- Cloudinary: CDN com redimensionamento dinâmico.
- S3/MinIO: Armazenamento compatível com S3 na VPS própria.
- Local: Servido via `/api/local-media`.

### 5. Imagens de Produto

- Primeira imagem = capa (isCover = true)
-Order configurável
- Suporta múltiplas imagens por variante

## Request/Response Examples

### POST /api/media
```
Form-Data:
- file: [arquivo]
- category: products
- public: true
```

```json
{
  "id": "uuid",
  "url": "https://cdn.example.com/media/uuid.jpg",
  "type": "IMAGE",
  "filename": "product-image.jpg"
}
```

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `STORAGE_PROVIDER` | Provedor (local/cloudinary/s3) | Sim |
| `STORAGE_LOCAL_PATH` | Path para storage local (ex: ./uploads) | Condicional (Local) |
| `STORAGE_LOCAL_BASE_URL` | URL base para servir arquivos locais | Condicional (Local) |
| `S3_ENDPOINT` | Endpoint interno do MinIO | Condicional (S3) |
| `S3_PUBLIC_URL` | URL externa para o frontend | Condicional (S3) |
| `S3_ACCESS_KEY` | Chave de acesso S3 | Condicional (S3) |
| `S3_SECRET_KEY` | Chave secreta S3 | Condicional (S3) |
| `S3_BUCKET` | Nome do bucket | Condicional (S3) |
| `CLOUDINARY_URL` | URL Cloudinary | Condicional (Cloudinary) |

## Testes DDT

### Cenários de Sucesso
- [CF] Upload de imagem JPEG
- [CF] Upload de vídeo
- [CF] Listar por categoria
- [CF] Remover mídia

### Cenários de Falha
- [FE] Arquivo muito grande
- [FE] Tipo não permitido
- [FI] Cloudinary indisponível
- [SI] Path traversal attempt

---

## Bloco para MASTER_INDEX.md

```markdown
### 🖼️ Media & Gallery
- **Arquivo:** `docs/spec/media-gallery.md`
- **Domínio:** Media
- **Descrição:** Upload, gestão e CDN de imagens e vídeos
```
