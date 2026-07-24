# Steering Files — Índice

Este diretório contém regras persistentes carregadas automaticamente pelo Kiro CLI. Cada arquivo tem um propósito específico e deve ser consultado conforme o contexto da tarefa.

---

## Regras Gerais do Projeto

| Arquivo | Quando usar |
|---------|-------------|
| **01-project-rules.md** | Regras gerais: comunicação (pt-BR), padrões de código (inglês, camelCase), workflow (Single-Agent/Multi-Agent), protocolo de auto-correção |
| **02-backend-architecture.md** | Qualquer alteração no backend Java (Clean Architecture, camadas domain/application/api/infrastructure) |
| **03-frontend-architecture.md** | Novas telas, componentes ou reestruturação no frontend (store/dashboard) |
| **04-security-enforcer.md** | Endpoints, autenticação (JWT), autorização, proteção IDOR, validação de entrada |
| **05-lgpd-compliance.md** | Fluxos que manipulam dados pessoais (cadastro, checkout, newsletter, cookies, marketing) |
| **06-tdd-ddt.md** | Criação de testes (unit/integration/E2E), cobertura de segurança, validação antes da implementação |
| **07-ui-ux-engineering.md** | Criação/alteração de componentes visuais, layouts, feedback de estado, acessibilidade |
| **08-melhor-envio-api.md** | Integrações com API Melhor Envio (cálculo de frete, etiquetas, rastreio) |
| **09-pipeline-guardian.md** | Configuração de pipelines CI/CD com gates de qualidade (tipagem, testes, builds determinísticos) |
| **10-seo-optimization.md** | Otimização para motores de busca (meta tags, JSON-LD, semântica HTML, Core Web Vitals) |
| **11-documentation.md** | Geração de documentação técnica (specs, MASTER_INDEX.md, docs específicos) |

---

## Hierarquia de Uso

1. **Comece sempre** lendo o `01-project-rules.md` para entender o workflow geral
2. **Identifique o domínio** da tarefa (backend/frontend/security/docs/etc.)
3. **Consulte o arquivo correspondente** para as regras específicas
4. **Valide com os testes** antes de considerar a tarefa concluída

---

## Notas

- Todos os arquivos seguem o formato de *steering files* nativo do Kiro
- Arquivos são carregados automaticamente em todas as sessões
- Regras são binárias: **não siga** se violar um "proibido" ou "nunca"
- Documentação e testes são fontes de verdade — código deve seguir specs
