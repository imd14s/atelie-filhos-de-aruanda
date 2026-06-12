# Correção — Imagens 404 (`/api/local-media/...`)

**Data:** 2026-06-12
**Sintoma:** todas as imagens da loja retornando `404` em `https://api.srv1710396.hstgr.cloud/api/local-media/<uuid>.<ext>`, mesmo com os arquivos presentes no disco (`backend/uploads/`).

---

## Causa-raiz

A `media_assets.storage_key` guarda a **URL inteira** congelada no upload (`baseUrl + "/" + filename`),
e o controller buscava o arquivo por essa URL inteira (`findByStorageKey`). Logo, o **scheme** (`http`/`https`)
gravado em cada linha tinha que ser **idêntico** ao `STORAGE_LOCAL_BASE_URL` atual. Trocar a env de `http`→`https`
(e o `docker compose restart`, que **não recarrega o `.env`**) deixou o banco e a env em schemes divergentes → o
lookup não casava → `404`. Os arquivos sempre estiveram no disco.

> O endurecimento permanente (branch `harden/local-media-lookup-by-filename`) faz o controller buscar pelo
> **sufixo `/<filename>`** (o UUID, identidade real no disco), tornando o lookup **independente de http/https**.
> Depois que esse merge subir em produção, o passo 2 abaixo (normalização do banco) passa a ser opcional —
> mas continua recomendado para remover o *Mixed Content* das URLs exibidas.

---

## Passo a passo (rodar no VPS)

> Ajuste `<user>` e `<db>` conforme o `.env`/compose do Postgres.

### 0. Diagnóstico (confirmar o estado antes de mudar)

```bash
# Valor que o container está REALMENTE rodando (revela o restart que não recarregou o .env):
docker exec atelie_backend printenv STORAGE_LOCAL_BASE_URL

# Distribuição de schemes no banco (quantas linhas http vs https):
docker exec -it atelie_postgres psql -U <user> -d <db> -c \
  "SELECT split_part(storage_key,':',1) AS scheme, count(*) FROM media_assets GROUP BY 1;"
```

### 1. Definir o `STORAGE_LOCAL_BASE_URL` correto (com `s`)

No `.env` na raiz do deploy (`/opt/atelie/AtelieFilhosDeAruanda-/.env`):

```dotenv
STORAGE_LOCAL_BASE_URL=https://api.srv1710396.hstgr.cloud/api/local-media
```

### 2. Normalizar as URLs gravadas no banco (`http://` → `https://`)

São 4 colunas que guardam a URL inteira. Faça **em transação** e confira os `SELECT` antes do `COMMIT`:

```sql
BEGIN;

-- Pré-checagem (quantas linhas serão afetadas):
SELECT 'media_assets'  AS tabela, count(*) FROM media_assets  WHERE storage_key     LIKE 'http://api.%'
UNION ALL SELECT 'product_media', count(*) FROM product_media  WHERE url             LIKE 'http://api.%'
UNION ALL SELECT 'review_media',  count(*) FROM review_media   WHERE media_url       LIKE 'http://api.%'
UNION ALL SELECT 'blog_posts',    count(*) FROM blog_posts     WHERE cover_image_url LIKE 'http://api.%';

UPDATE media_assets  SET storage_key     = replace(storage_key,     'http://api.', 'https://api.') WHERE storage_key     LIKE 'http://api.%';
UPDATE product_media SET url             = replace(url,             'http://api.', 'https://api.') WHERE url             LIKE 'http://api.%';
UPDATE review_media  SET media_url       = replace(media_url,       'http://api.', 'https://api.') WHERE media_url       LIKE 'http://api.%';
UPDATE blog_posts    SET cover_image_url = replace(cover_image_url, 'http://api.', 'https://api.') WHERE cover_image_url LIKE 'http://api.%';

-- Conferir que não sobrou nenhuma http://api.* antes de confirmar:
SELECT count(*) AS restantes_http FROM media_assets WHERE storage_key LIKE 'http://api.%';

COMMIT;
```

> Se preferir backup antes: `docker exec atelie_postgres pg_dump -U <user> <db> > /opt/atelie/backup-pre-media-fix.sql`

### 3. Aplicar a env recriando o container (NÃO usar `restart`)

```bash
cd /opt/atelie/AtelieFilhosDeAruanda-
docker compose up -d backend     # recria o container e carrega o .env novo
docker exec atelie_backend printenv STORAGE_LOCAL_BASE_URL   # deve mostrar https://...
```

### 4. Validar

```bash
# Deve responder 200 (troque por um arquivo real de backend/uploads/):
curl -s -o /dev/null -w "HTTP %{http_code}\n" \
  "https://api.srv1710396.hstgr.cloud/api/local-media/954b36e2-bc1e-475d-ab9a-1da31577572e.webp"
```

Abra a loja em aba anônima (Ctrl+Shift+R numa aba normal para descartar cache do bundle antigo).

---

## Notas

- **`docker compose restart` ≠ aplicar `.env`.** `restart` reusa o container e sua config antiga.
  Para mudança de variável de ambiente é sempre `docker compose up -d`.
- **Invariante:** o scheme do `STORAGE_LOCAL_BASE_URL` deve ser igual ao gravado nas `storage_key`.
  Com o endurecimento (lookup por filename) essa amarra deixa de existir no servir de imagens — mas a env
  ainda define o scheme das URLs **novas** que serão exibidas, então mantenha-a em `https`.
- **"Duas versões do site"** (aba anônima nova vs. aba normal antiga) é só cache do navegador/Vercel — benigno.
