# 📊 MAPA DE CONTEXTO: DASHBOARD ADMIN

## 📌 Stack Tecnológica
- React (Vite)
- **Linguagem Oficial:** TypeScript / TSX (Proibido criar arquivos `.jsx` ou `.js` para código fonte)
- Estilização: Tailwind CSS
- Gestão de Multi-Tenant implícita.

## 🏗️ Estrutura de Diretórios e Regras de Isolamento

### 1. `src/types/` (Contratos de Dados)
- **O que faz:** Define todas as interfaces e tipagens do sistema.
- **Regras Estritas:**
  - É **expressamente proibido** o uso de `any`.
  - Antes de criar um serviço ou componente, defina a interface correspondente (ex: `types/product.ts`, `types/order.ts`).

### 2. `src/services/` (Integração e Lógica)
- **O que faz:** Comunicação com a API do Admin Backend.
- **Regras Estritas:**
  - Todas as respostas de API devem ser tipadas usando as interfaces definidas em `src/types/`.
  - Exemplo: `ProductService.ts` deve retornar `Promise<Product>`.
  - Usa a configuração centralizada em `src/api/axios.ts`.
  - **Abstração de Erros:** Proibido o repasse de mensagens técnicas da API para o UI. Utilize um mapeador ou serviço de tradução para garantir que o administrador receba mensagens claras e acionáveis.

### 3. `src/components/` (Componentes Isolados)
- Dividido em genéricos (`ui/Button.tsx`, `ui/BaseModal.tsx`) e de domínio (`products/MediaGallery.tsx`).
- **Regras Estritas:**
  - Tipagem obrigatória para todas as `Props`.
  - Componentes em `ui/` não podem ter dependência de domínio (não podem importar serviços ou tipos específicos de negócio).

### 4. `src/pages/` (Módulos de Gestão)
- **Módulos de Gestão:** agrupados por domínio (`marketing/`, `orders/`, `products/`, `blog/`, `settings/`).
- **Configurações:** IA, Equipe, Notificações (Staff), Frete, Pagamentos, Integrações.
- **Regras Estritas:**
  - Lógica complexa de formulários ou validações deve ser mantida aqui ou em hooks específicos, consumindo os serviços tipados.

### 5. Isolamento de Testes (TDD & E2E)
- **Testes Unitários/Componente:** Arquivos `.test.tsx` devem residir dentro de uma pasta `__tests__` localizada no mesmo nível do arquivo que está sendo testado (ex: `src/components/ui/__tests__/Button.test.tsx`). Devem usar Jest + React Testing Library.
- **Testes E2E (Playwright):** Devem residir em uma pasta isolada `/e2e` na raiz do projeto do Dashboard, separados do código fonte da aplicação, focando nos fluxos administrativos críticos.

## 🧠 Regras de Negócio do Dashboard (Admin)

### 1. Gestão de Acesso e Segurança
- **RBAC (Role Based Access Control):** Diferenciação estrita entre `ADMIN` (acesso total) e outras roles futuras.
- **Auditoria:** Ações críticas (excluir produto, cancelar pedido, trocar chaves de API) devem ser confirmadas via modal e registradas em Auditoria.
- **Exclusão de Produtos:** A exclusão de produtos é do tipo **Hard Delete**. O sistema garante a integridade dos pedidos vinculados através da auto-suficiência dos itens de pedido (nome, SKU e imagem persistidos).

### 2. Interface e UX Administrativa
- **Validação de Formulários:** Validação em tempo real para campos críticos (SKU, Preço, Dimensões).
- **Feedback Visual (Toasts):** Padrão de feedback para sucessos e erros de API com `z-index` elevado.
- **Filtros e Métricas:** Relatórios e listagens devem suportar filtros dinâmicos persistidos na URL para facilidade de compartilhamento.

### 3. Identidade Visual
- **Paleta:** Segue o padrão institucional, mas com foco em legibilidade de dados e estados (sucesso, aviso, erro).
- **Consistência:** Componentes de `ui/` devem ser agnósticos ao domínio.

## 🔄 Fluxo Obrigatório para Nova Feature (Exemplo: "Configuração de Frete")
1. Defina a interface em `src/types/store-settings.ts`.
2. Adicione os métodos CRUD no serviço `src/services/ShippingService.ts`.
3. Crie os testes falhos em `__tests__` baseados nas regras de negócio da nova funcionalidade.
4. Crie os sub-componentes visuais tipados em `src/components/shipping/` iterando até os testes passarem.
5. Monte a tela interativa em `src/pages/settings/ShippingPage.tsx` e valide o fluxo com testes E2E se for um fluxo crítico.