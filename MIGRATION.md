# Plano de Migração para VPS Hostinger

## Visão Geral

Este documento detalha o plano de migração do ambiente atual (desenvolvimento local + Neon DB + Cloudinary) para uma VPS Hostinger com Docker, Traefik, PostgreSQL e MinIO.

### Ambiente Atual

| Componente | Atual | Futuro (VPS) |
|------------|-------|--------------|
| Banco de dados | Neon (cloud) | PostgreSQL (VPS) |
| Imagens | Cloudinary | MinIO (VPS) |
| API | localhost:8000 | api.dominio.com |
| Proxy reverso | - | Traefik (Hostinger) |
| SSL | - | Let's Encrypt (automático) |

### Arquitetura na VPS

```
┌─────────────────────────────────────────────────────────────┐
│ VPS Hostinger                                               │
│ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌─────────────┐     │
│ │ Traefik  │ │   API    │ │   DB     │ │   MinIO     │     │
│ │ (existe) │ │  (nova)  │ │  (nova)  │ │   (novo)    │     │
│ └────┬─────┘ └────┬─────┘ └────┬─────┘ └──────┬──────┘     │
│      │            │            │              │            │
│      └────────────┴────────────┴──────────────┘            │
│                         │                                   │
│              Rede Docker interna                           │
│                                                            │
│ Armazenamento MinIO:                                       │
│ /var/lib/docker/volumes/minio_data/_data/                  │
└─────────────────────────────────────────────────────────────┘
```

---

## O que é cada componente?

### MinIO
- **O que é**: Servidor de armazenamento de objetos de código aberto
- **Compatibilidade**: API S3 (mesma da Amazon AWS S3)
- **Onde roda**: Como container Docker na VPS
- **Onde guarda arquivos**: No disco da VPS (diretório /data)
- **Custo**: Apenas o preço da VPS (sem custo adicional de armazenamento)

### Traefik
- **O que é**: Proxy reverso com roteamento automático
- **O que faz**: Recebe requisições HTTP/HTTPS e direciona para os serviços corretos
- **SSL**: Obtém certificados automáticos do Let's Encrypt
- **Configuração**: Através de labels no docker-compose.yml

---

## Fase 1: Preparação do Código

### 1.1 Adicionar dependência AWS SDK S3

**Arquivo**: `backend/pom.xml`

Adicionar dependência após a seção de dependências do Spring:

```xml
<!-- AWS SDK S3 (compatível com MinIO, R2, DigitalOcean Spaces) -->
<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
    <version>2.21.0</version>
</dependency>
```

### 1.2 Criar S3StorageService

**Arquivo**: `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/media/S3StorageService.java`

Este serviço implementa a interface `MediaStorageProvider` existente:

```java
@Service
@Slf4j
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3StorageService implements MediaGateway, MediaStorageProvider {

    private final S3Client s3Client;
    private final String bucket;
    private final String endpoint;
    private final JpaMediaAssetRepository repo;
    private final MediaPersistenceMapper mapper;

    // Métodos necessários:
    // - upload(MultipartFile) -> faz upload para MinIO
    // - upload(byte[]) -> faz upload para MinIO
    // - deleteByPublicId(String, String) -> deleta do MinIO
    // - extractPublicId(String) -> extrai nome do arquivo da URL
    // - transformToWebP(String) -> retorna URL direta (MinIO não transforma)
}
```

### 1.3 Atualizar application-prod.yml

**Arquivo**: `backend/src/main/resources/application-prod.yml`

```yaml
app:
  storage:
    provider: s3  # Mudar de "cloudinary" para "s3"
  s3:
    endpoint: ${S3_ENDPOINT}       # http://minio:9000 (comunicação interna SDK)
    public-url: ${S3_PUBLIC_URL}   # https://minio.seudominio.com (para retorno ao frontend)
    access-key: ${S3_ACCESS_KEY}   # ***REMOVED***
    secret-key: ${S3_SECRET_KEY}   # ***REMOVED***
    bucket: ${S3_BUCKET}           # atelie-media
    region: ${S3_REGION:us-east-1}
```

### 1.4 Atualizar .env template

**Arquivo**: `backend/.env`

Substituir a linha `CLOUDINARY_URL=` por:

```env
# MinIO S3 Storage
S3_ENDPOINT=http://minio:9000
S3_PUBLIC_URL=https://minio.seudominio.com
S3_ACCESS_KEY=***REMOVED***
S3_SECRET_KEY=***REMOVED***
S3_BUCKET=atelie-media
S3_REGION=us-east-1
```

---

## Fase 2: Docker Compose

### 2.1 docker-compose.yml

**Arquivo**: `docker-compose.yml` (raiz do projeto)

```yaml
services:
  # Banco de dados PostgreSQL
  db:
    image: postgres:16-alpine
    container_name: atelie_db
    environment:
      POSTGRES_USER: atelie_user
      POSTGRES_PASSWORD: ${DB_PASSWORD}
      POSTGRES_DB: atelie_db
      TZ: America/Sao_Paulo
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U atelie_user -d atelie_db"]
      interval: 10s
      timeout: 5s
      retries: 5
    networks:
      - atelie-network
    labels:
      - "traefik.enable=false"

  # MinIO - Armazenamento de objetos (S3)
  minio:
    image: minio/minio
    container_name: atelie_minio
    command: server /data --console-address ":9001"
    environment:
      MINIO_ROOT_USER: ${S3_ACCESS_KEY}
      MINIO_ROOT_PASSWORD: ${S3_SECRET_KEY}
    volumes:
      - minio_data:/data
    networks:
      - atelie-network
    labels:
      - "traefik.enable=true"
      - "traefik.http.routers.minio.rule=Host(`minio.${DOMINIO}`)"
      - "traefik.http.routers.minio.entrypoints=web,websecure"
      - "traefik.http.routers.minio.tls=true"
      - "traefik.http.routers.minio.tls.certresolver=letsencrypt"
      - "traefik.http.services.minio.loadbalancer.server.port=9000"

  # API Backend
  api:
    build:
      context: ./backend
      dockerfile: Dockerfile
    container_name: atelie_api
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - DB_URL=jdbc:postgresql://db:5432/atelie_db
      - DB_USER=atelie_user
      - DB_PASSWORD=${DB_PASSWORD}
      - S3_ENDPOINT=http://minio:9000
      - S3_ACCESS_KEY=${S3_ACCESS_KEY}
      - S3_SECRET_KEY=${S3_SECRET_KEY}
      - S3_BUCKET=atelie-media
      - JWT_SECRET=${JWT_SECRET}
      - MERCADOPAGO_MODE=production
      - MERCADOPAGO_PRODUCTION_ACCESS_TOKEN=${MP_ACCESS_TOKEN}
      - MERCADOPAGO_PRODUCTION_PUBLIC_KEY=${MP_PUBLIC_KEY}
      - MERCADOPAGO_WEBHOOK_SECRET=${MP_WEBHOOK_SECRET}
      - FRONTEND_URL=${FRONTEND_URL}
      - CORS_ALLOWED_ORIGINS=${CORS_ALLOWED_ORIGINS}
    depends_on:
      db:
        condition: service_healthy
      minio:
        condition: service_started
    networks:
      - atelie-network
    labels:
      - "traefik.enable=true"
      - "traefik.http.routers.api.rule=Host(`api.${DOMINIO}`)"
      - "traefik.http.routers.api.entrypoints=web,websecure"
      - "traefik.http.routers.api.tls=true"
      - "traefik.http.routers.api.tls.certresolver=letsencrypt"
      - "traefik.http.services.api.loadbalancer.server.port=8000"

networks:
  atelie-network:
    driver: bridge

volumes:
  postgres_data:
  minio_data:
```

### 2.2 Variáveis de Ambiente (.env)

**Arquivo**: `.env` (para produção na VPS)

```env
# Domínio
DOMINIO=seudominio.com.br

# Banco de dados
DB_PASSWORD=senha_forte_do_banco

# MinIO
S3_ACCESS_KEY=***REMOVED***
S3_SECRET_KEY=senha_minio_forte
S3_BUCKET=atelie-media
# Segurança
JWT_SECRET=sua_chave_jwt_aqui

# Mercado Pago (produção)
# MinIO
S3_ACCESS_KEY=***REMOVED***
S3_SECRET_KEY=senha_minio_forte
S3_BUCKET=atelie-media
S3_PUBLIC_URL=https://minio.seudominio.com.br

# Frontend
FRONTEND_URL=https://seudominio.com.br
CORS_ALLOWED_ORIGINS=https://seudominio.com.br,https://api.seudominio.com.br
```

---

## Fase 3: Migrar Banco de Dados

### 3.1 Backup do banco atual (Neon)

No seu computador atual:

```bash
pg_dump -h host-neon.cloud.neon.tech \
  -U neon_owner \
  -d atelie_db \
  -f backup_atelie_db.sql
```

### 3.2 Restaurar na VPS

Na VPS Hostinger:

```bash
# Copiar o arquivo para a VPS
scp backup_atelie_db.sql usuario@ip-da-vps:/home/

# Restaurar
psql -h db -U atelie_user -d atelie_db < /home/backup_atelie_db.sql
```

---

## Fase 4: Migrar Mídias (Cloudinary → MinIO)

### 4.1 Script de Migração (Python)

```python
#!/usr/bin/env python3
"""
Script para migrar mídias do Cloudinary para MinIO
Execute localmente antes do deploy
"""

import cloudinary
import boto3
from botocore.config import Config
import psycopg2
import requests
from io import BytesIO
import os

# Configuração
CLOUDINARY_CLOUD_NAME = 'seu_cloud_name'
CLOUDINARY_API_KEY = 'sua_api_key'
CLOUDINARY_API_SECRET = 'sua_api_secret'

MINIO_ENDPOINT = 'http://localhost:9000'  # Ou IP da VPS
MINIO_ACCESS_KEY = '***REMOVED***'
MINIO_SECRET_KEY = '***REMOVED***'
MINIO_BUCKET = 'atelie-media'

# Configurar clientes
cloudinary.config(
    cloud_name=CLOUDINARY_CLOUD_NAME,
    api_key=CLOUDINARY_API_KEY,
    api_secret=CLOUDINARY_API_SECRET
)

s3 = boto3.client(
    's3',
    endpoint_url=MINIO_ENDPOINT,
    aws_access_key_id=MINIO_ACCESS_KEY,
    aws_secret_access_key=MINIO_SECRET_KEY,
    Config(signature_version='s3v4')
)

# Criar bucket se não existir
try:
    s3.create_bucket(Bucket=MINIO_BUCKET)
except:
    print(f"Bucket {MINIO_BUCKET} já existe")

# Listar recursos
print("Listando recursos do Cloudinary...")
result = cloudinary.api.resources(resource_type='image')
recursos = result['resources']
print(f"Encontrados {len(recursos)} recursos")

# Migrar cada recurso
for i, recurso in enumerate(recursos):
    url_original = recurso['secure_url']
    public_id = recurso['public_id']
    resource_type = recurso.get('resource_type', 'image')
    file_format = recurso['format']
    
    print(f"[{i+1}/{len(recursos)}] Migrando: {public_id}")
    
    # Download
    resposta = requests.get(url_original)
    
    # Upload para MinIO
    content_type = f"{resource_type}/{file_format}"
    s3.upload_fileobj(
        BytesIO(resposta.content),
        MINIO_BUCKET,
        public_id,
        ExtraArgs={'ContentType': content_type}
    )
    
    # Nova URL (ajuste conforme seu domínio)
    nova_url = f"https://minio.seudominio.com/{MINIO_BUCKET}/{public_id}"
    
    # Aqui você pode salvar um CSV com o mapping
    # para atualizar o banco depois
    print(f"  {url_original} -> {nova_url}")

print("\nMigração concluída!")
print("Execute as atualizações de URL no banco de dados.")
```

### 4.2 Atualizar URLs no Banco

Após a migração das imagens, execute estes SQLs para atualizar as URLs:

```sql
-- Atualizar tabela de mídias
UPDATE media_assets 
SET storage_key = REPLACE(storage_key, 'res.cloudinary.com', 'minio.seudominio.com/atelie-media')
WHERE storage_key LIKE '%cloudinary%';

-- Atualizar imagens de produtos
UPDATE product_images 
SET image_url = REPLACE(image_url, 'res.cloudinary.com', 'minio.seudominio.com/atelie-media')
WHERE image_url LIKE '%cloudinary%';

-- Atualizar capa de posts do blog
UPDATE blog_posts 
SET cover_image_url = REPLACE(cover_image_url, 'res.cloudinary.com', 'minio.seudominio.com/atelie-media')
WHERE cover_image_url LIKE '%cloudinary%';
```

---

## Fase 5: Deploy

### 5.1 Preparar a VPS

```bash
# Instalar Docker (se ainda não tiver)
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER

# Instalar Docker Compose
sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose
```

### 5.2 Fazer o deploy

```bash
# Copiar arquivos para VPS
scp -r ./backend usuario@ip-da-vps:/home/atelie/
scp docker-compose.yml usuario@ip-da-vps:/home/atelie/
scp .env usuario@ip-da-vps:/home/atelie/

# Acessar VPS
ssh usuario@ip-da-vPS

# Criar imagem Docker
cd /home/atelie/backend
docker build -t atelie-api:latest .

# Subir serviços
cd /home/atelie
docker-compose up -d

# Verificar logs
docker-compose logs -f api
```

---

## Checklist Pré-Migração

### Código
- [ ] Adicionar dependência AWS SDK S3 no pom.xml
- [ ] Criar S3StorageService.java
- [ ] Atualizar application-prod.yml
- [ ] Atualizar arquivo .env

### Infraestrutura VPS
- [ ] Criar docker-compose.yml
- [ ] Configurar variáveis de ambiente
- [ ] Configurar DNS (registros A para api e minio)

### Migração
- [ ] Backup do banco Neon
- [ ] Restaurar banco na VPS
- [ ] Executar script de migração de mídias
- [ ] Atualizar URLs no banco

### Testes
- [ ] Testar upload de imagem (Backend Integration)
- [ ] Criar S3StorageServiceDDTTest.java (DDT)
- [ ] Validar URLs geradas (devem usar S3_PUBLIC_URL)
- [ ] Verificar SSL no MinIO (evitar Mixed Content)
- [ ] Testar exclusão de imagem
- [ ] Verificar funcionamento completo da API

---

## Ordem Recomendada da Migração

1. **Preparar código** (S3StorageService)
2. **Testar localmente** com MinIO local
3. **Setup VPS** (Docker, docker-compose)
4. **Migrar banco** (sem downtime para dados, só mudança de conexão)
5. **Migrar mídias** (pode ser feitas antes ou depois do deploy)
6. **Deploy API** (trocar endpoint no frontend)
7. **Testes finais**

---

## Glossário

| Termo | Significado |
|-------|-------------|
| S3 | Amazon Simple Storage Service - API de armazenamento em nuvem |
| MinIO | Servidor S3 de código aberto |
| Traefik | Proxy reverso com descoberta automática de serviços |
| Let's Encrypt | Autoridade de certificação SSL gratuita |
| Docker Compose | Orquestrador de containers Docker |
| Labels | Metadados nos containers para configuração do Traefik |
| Neon | Serviço de banco de dados PostgreSQL cloud |
| Cloudinary | Serviço de gerenciamento de mídia cloud |