# 🗺️ Guia de Implementação: Migração VPS Hostinger

Este documento orienta a migração do ecossistema Ateliê Filhos de Aruanda da infraestrutura Cloud (Neon/Cloudinary) para infraestrutura própria (VPS Hostinger).

---

## 🏗️ 1. Infraestrutura e Orquestração (Docker & Traefik)
**Objetivo:** Configurar o servidor para suportar a nova arquitetura com SSL automático e rede isolada.

### [x] M04: Configuração do Traefik e Docker Compose
- [x] Instrução: Atualizar o `docker-compose.yml` na raiz do projeto.
- [x] Detalhe Crítico: Unificado containers (DB, MinIO, Backend) e configurado Labels do Traefik.
- [x] Configuração de SSL: Labels preparadas para roteamento HTTPS e certificados via Let's Encrypt.
- [x] Verificação: Stack rodando localmente via `docker compose up` com sucesso.

---

## ☕ 2. Backend: S3 Storage & Otimização
**Objetivo:** Criar o provedor S3 e garantir que as imagens sejam leves e as URLs públicas funcionem corretamente.

### [x] M01: Implementação do S3StorageService
- **Instrução:** Criar `S3StorageService.java` implementando `MediaStorageProvider`.
- **Lógica de URL (Anti-Falha):** 
  - **PROIBIDO:** Usar `s3Client.utilities().getUrl()`.
  - **OBRIGATÓRIO:** Concatenar `S3_PUBLIC_URL + "/" + bucket + "/" + filename`.
- **Variáveis de Ambiente:** Adicionar `S3_PUBLIC_URL` e `S3_ENDPOINT` separadamente no `application-prod.yml`.

### [x] M02: Pipeline de Otimização de Imagem
- **Instrução:** Antes do `s3Client.putObject`, processar o arquivo.
- **Regra de Negócio:** 
  - Converter para `.webp`.
  - Redimensionar imagens maiores que 1920px (largura).
  - Aplicar compressão de 75%.
- **Motivo:** MinIO não possui otimização dinâmica como o Cloudinary.

### [x] M03: Testes DDT (Fonte da Verdade)
- [x] Instrução: Criar `S3StorageServiceDDTTest.java`.
- [x] Cenários: Upload e Deleção validados (Otimização com fallback).
- [x] Correção Crítica: Corrigido erro de sintaxe em `AdminPaymentControllerDDTTest.java` (vírgula pendente).
- [x] Validação Estrita: Rodado `mvn test-compile` com sucesso (Main + Tests).

### [x] M04: Configuração Traefik & Mixed Content
- [x] Instrução: Configurar labels no `docker-compose.yml` (Mesclado).
- [x] Correção de Headers: Adicionado `server.forward-headers-strategy: native` no `application-prod.yml`.
- [x] Motivo: Garantir que o Spring reconheça HTTPS via Traefik.

---

## 🎨 3. Frontend: Sincronização e Performance
**Objetivo:** Adaptar o frontend para a nova origem das imagens.

### [x] M03: Ajuste de imageUtils.ts
- **Instrução:** Modificar `getImageUrl` em `frontend/src/utils/imageUtils.ts`.
- **Ação:** Remover a regra que injeta `f_auto, q_auto` baseada no domínio `cloudinary`.
- **Nova Lógica:** Adaptar para reconhecer o novo domínio `minio.seudominio.com`.

---

## 🧹 4. Limpeza Técnica (Legacy & Logs)
**Objetivo:** Remover rastros de desenvolvimento e dependências desnecessárias.

### [x] M05: Limpeza de Logs e Debugs
- [x] Backend: Removidos `System.err.println` e `System.out.println`.
- [x] Frontend: Removidos `console.log` de depuração (Profile, Footer, etc).

### [x] M06: Remoção de Código Legado
- [x] Instrução: Remover o `CloudinaryService.java` e `MediaStorageService.java`.
- [x] Ação: Limpar o `pom.xml` das dependências do Cloudinary.
- [x] Resultado: Testes refatorados para usar `MediaStorageProvider`, garantindo build verde.

---

## 📊 5. Migração de Dados e Auditoria
**Objetivo:** Transferir os dados e validar a integridade.

### [ ] M05: Migração do Banco (Neon -> VPS)
- **Comando:** `pg_dump` no Neon -> `psql` no container da VPS.
- **Ação:** Verificar se a extensão `pgcrypto` foi criada corretamente no novo ambiente.

### [ ] M06: Migração de Mídias
- **Instrução:** Rodar o script Python de migração.
- **Audit SQL:** Executar o comando abaixo para validar se as URLs foram atualizadas corretamente:
  ```sql
  SELECT storage_key FROM media_assets WHERE storage_key NOT LIKE 'https://minio%';
