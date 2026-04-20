## 🚀 Fase: Migração para VPS Hostinger

| ID | Tarefa | Descrição | Status |
|----|--------|-----------|--------|
| M01 | S3StorageService | Implementar provedor S3 no Backend | [ ] |
| M02 | S3 DDT Test | Criar S3StorageServiceDDTTest.java | [ ] |
| M03 | Frontend Opt | Ajustar imageUtils.ts para suportar MinIO e novos domínios | [ ] |
| M04 | Infra Compose | Configurar Traefik com SSL para API e MinIO | [ ] |
| M05 | DB Migration | Executar dump/restore do Neon para VPS | [ ] |
| M06 | Media Migration | Rodar script de migração Cloudinary -> MinIO | [ ] |

**Arquivos Impactados:**
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/media/S3StorageService.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/service/media/S3StorageServiceDDTTest.java`
- `frontend/src/utils/imageUtils.ts`
- `docker-compose.yml`

---

*Planejamento de migração adicionado em 2026-04-20*