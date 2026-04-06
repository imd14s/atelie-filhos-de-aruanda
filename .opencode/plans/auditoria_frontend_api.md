# PLANO DE AUDITORIA FRONTEND - CONEXÃO COM API

## Análise Inicial do Projeto

### Estrutura Identificada:
- **Frontend**: React + TypeScript + Vite
- **HTTP Client**: Axios com interceptors customizados
- **Configuração**: Variáveis de ambiente via import.meta.env
- **Serviços**: Padrão de services separados (blog.service.ts)

### Checkpoints de Auditoria:

#### 1. Configuração de Ambiente
- Verificar .env e .env.exemple para VITE_API_URL
- Validar se a URL padrão (http://localhost:8000/api) está correta
- Checar diferenças entre ambientes (dev vs prod)

#### 2. Configuração do Axios
- Analisar interceptors de request (token injection)
- Validar interceptors de response (error handling)
- Verificar headers padrão (Content-Type, X-App-ID)
- Checar configuração withCredentials

#### 3. Serviços de API
- Revisar blog.service.ts como exemplo
- Validar tratamento de erros em cada chamada
- Checar tipos TypeScript nas interfaces
- Analisar padrões de retry

#### 4. Autenticação
- Verificar armazenamento de token (localStorage)
- Analisar tratamento de 401 (sessão expirada)
- Validar redirecionamento para login

#### 5. Logs e Monitoramento
- Examinar guardian-error.log
- Analisar outros logs disponíveis
- Verificar se há métricas de performance

#### 6. Testes
- Revisar testes de integração existentes
- Validar testes e2e com Playwright
- Checar testes de falha de conexão

### Próximas Ações:
1. Ler arquivo .env para ver configuração atual
2. Analisar logs de erro recentes
3. Testar conectividade manual com a API
4. Examinar testes existentes
5. Propor melhorias baseadas nas descobertas

### Arquivos Chave para Análise:
- frontend/.env
- frontend/src/services/api.ts
- frontend/src/services/blog.service.ts
- frontend/src/config/env.ts
- dashboard-admin/src/api/axios.ts
- Logs de erro (guardian-error.log, etc.)