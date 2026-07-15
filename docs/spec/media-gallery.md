# 🖼️ Media & Gallery - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Media & Gallery** gerencia upload, armazenamento e acesso a arquivos de mídia (imagens, vídeos) para produtos, blog e outros conteúdos. Suporta múltiplos provedores de armazenamento (Local, S3/MinIO, Cloudinary), categorização de mídia e gestão de imagem de capa.

### Problemas Resolvidos

- Armazenamento desorganizado de imagens de produtos e blog
- Sem categorização por tipo de mídia
- Dificuldade em gerenciar imagens de capa
- Sem suporte a vídeos
- URLs quebradas após migração de storage

### Objetivos

1. Upload de imagens e vídeos via multipart
2. Acesso público a arquivos de mídia
3. Categorização de mídia (products, blog, banners, profiles, general)
4. Gestão de imagem de capa (isCover)
5. Cleanup de mídia órfã
6. Suporte a múltiplos provedores de storage

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant F as Frontend (Store/Dashboard)
    participant B as Backend API
    participant S as Storage (Local/S3)
    participant DB as Banco de Dados

    Note over F, B: Fluxo 1: Upload
    F->>B: POST /api/media (multipart)
    B->>B: Valida tipo/tamanho
    B->>S: Salva arquivo
    B->>DB: Cria registro Media
    B-->>F: MediaResponse (id, url, type)

    Note over F, B: Fluxo 2: Acesso Público
    F->>B: GET /api/media/public/{filename}
    B->>S: Busca arquivo
    B-->>F: Arquivo (stream)

    Note over F, B: Fluxo 3: Local Media
    F->>B: GET /api/local-media/{filename}
    B-->>F: Arquivo local
    F->>B: GET /api/local-media/id/{id}
    B-->>F: Arquivo por ID

    Note over F, B: Fluxo 4: Gestão
    F->>B: PATCH /api/media/{id}/cover
    B->>DB: Marca como capa
    B-->>F: MediaResponse

    F->>B: DELETE /api/media/{id}
    B->>DB: Remove registro
    B->>S: Remove arquivo
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | MediaApplicationService, FileStorageService, CloudinaryService, LocalStorageService |
| **store (frontend)** | Upload de imagens de produto, exibição de mídia |
| **dashboard (admin)** | Galeria de mídia, gestão de capas, cleanup |

## APIs REST

### Media (`/api/media`)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/media` | Upload de mídia (multipart) | Authenticated |
| DELETE | `/api/media/{id}` | Remover mídia | ADMIN |
| PATCH | `/api/media/{id}/cover` | Definir como capa | ADMIN |

### Media Public (`/api/media/public/{filename}`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/media/public/{filename}` | Servir arquivo de mídia público |

### Local Media (`/api/local-media`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/local-media/{filename}` | Servir arquivo local por filename |
| GET | `/api/local-media/id/{id}` | Servir arquivo local por ID |

### Admin Media (`/api/admin/media`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/media/cleanup-orphans` | Limpar mídia órfã |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `MediaApplicationService` | Orquestração de upload e gestão |
| `FileStorageService` | Interface abstrata para storage |
| `CloudinaryService` | Integração Cloudinary |
| `LocalStorageService` | Armazenamento local |

## Regras de Negócio

### 1. Upload de Arquivos

- Tipos permitidos: JPEG, PNG, GIF, WEBP, MP4, WEBM, MOV, M4V
- Tamanho máximo: 50MB (configurável via `MAX_UPLOAD_MB`)
- Detecção de tipo: prioridade para campo `type` do DTO, fallback para extensão do arquivo
- Persistência local mapeada via volume Docker

### 2. Categorias de Mídia

| Categoria | Descrição |
|-----------|-----------|
| `products` | Imagens de produtos |
| `blog` | Imagens de posts do blog |
| `banners` | Banners promocionais |
| `profiles` | Fotos de perfil |
| `general` | Outros |

### 3. Imagem de Capa

- Primeira imagem de um produto com `isCover = true` é a capa
- Apenas ADMIN pode alterar a capa via PATCH /api/media/{id}/cover
- Apenas uma imagem pode ser capa por entidade

### 4. Provedores de Storage

| Provider | Config | Uso |
|----------|--------|-----|
| Local | `STORAGE_PROVIDER=local` | Desenvolvimento |
| Cloudinary | `STORAGE_PROVIDER=cloudinary` | Produção (legado) |
| S3/MinIO | `STORAGE_PROVIDER=s3` | Produção |

## Request / Response Examples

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

## Frontend Components

### Store (Frontend)

- **ProductImageGallery**: Galeria de imagens do produto
- **MediaViewer**: Visualizador de mídia (imagem/vídeo)

### Dashboard Admin

- **MediaGalleryPage**: Galeria centralizada com upload e categorias
- **MediaUploadForm**: Upload de mídia com seleção de categoria
- **CoverImageSelector**: Seleção de imagem de capa para produtos/blog

## Security Considerations

- Upload requires autenticação
- DELETE e PATCH cover exigem role ADMIN
- Acesso público apenas para mídia marcada como pública
- Proteção contra path traversal em endpoints de arquivo local
- Validação de tipo MIME no servidor (não confiar apenas no client)

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `STORAGE_PROVIDER` | Provedor (local/cloudinary/s3) | Sim |
| `STORAGE_LOCAL_PATH` | Path para storage local (ex: ./uploads) | Condicional |
| `STORAGE_LOCAL_BASE_URL` | URL base para servir arquivos locais | Condicional |
| `S3_ENDPOINT` | Endpoint interno do MinIO | Condicional |
| `S3_PUBLIC_URL` | URL externa para o frontend | Condicional |
| `S3_ACCESS_KEY` | Chave de acesso S3 | Condicional |
| `S3_SECRET_KEY` | Chave secreta S3 | Condicional |
| `S3_BUCKET` | Nome do bucket | Condicional |
| `CLOUDINARY_URL` | URL Cloudinary | Condicional |
| `MAX_UPLOAD_MB` | Tamanho máximo de upload (MB) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🖼️ Media & Gallery
- **Arquivo:** `docs/spec/media-gallery.md`
- **Domínio:** Media
- **Descrição:** Upload, armazenamento, categorização e gestão de imagens e vídeos
```
