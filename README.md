.

## 🛡️ Validação Pré-Push

Este repositório possui um sistema de validação automática que verifica a qualidade do código antes de cada push.

### Configuração Rápida

```bash
# Configurar git hooks (após clonar)
./setup-hooks.sh

# Ou manualmente
chmod +x pre-push.sh
```

### O Que é Verificado

| Projeto | Typecheck | Lint | Build | Testes |
|---------|-----------|------|-------|--------|
| Backend | ✅ | ✅ | ✅ | ✅ |
| Frontend | ✅ | ✅ | ✅ | ✅ |
| Dashboard | ✅ | ✅ | ✅ | ✅ |

### Comandos

```bash
# Rodar validação completa
./pre-push.sh

# Apenas typecheck
npm run typecheck  # em frontend/ ou dashboard-admin/

# Apenas lint
npm run lint  # em frontend/ ou dashboard-admin/
```

📚 **Leia mais:** [PIPELINE_VALIDACAO.md](./PIPELINE_VALIDACAO.md)


### para testa google shopping

bash```
curl -i 'http://localhost:8000/api/products/feed/google-shopping'
```

SITEMAPS: https://mundodearuanda.com.br/sitemap.xml