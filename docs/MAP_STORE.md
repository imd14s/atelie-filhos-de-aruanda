# 🎨 MAPA DE CONTEXTO: STORE (E-commerce do Cliente)

## 📌 Stack Tecnológica
- React (Vite)
- **Linguagem Oficial:** TypeScript / TSX (Migração em andamento. Proibido criar novos arquivos `.js` ou `.jsx`)
- Gerenciamento de Estado: React Context
- Roteamento: React Router

## 🏗️ Estrutura de Diretórios e Regras de Isolamento

### 1. `src/types/` (Contratos de Dados)
- **O que faz:** Define todas as interfaces e tipagens do sistema (Store).
- **Regras Estritas:**
  - Espelha os DTOs do Backend Java.
  - É **expressamente proibido** o uso do tipo `any`. Use `unknown` se estritamente necessário e faça a validação (type narrowing).

### 2. `src/services/` (Comunicação com API / Backend)
- **O que faz:** Todas as chamadas HTTP para o backend.
- **Regras Estritas:**
  - PROIBIDO usar `fetch` ou `axios` diretamente nas Pages ou Components.
  - Todas as respostas de API devem ser tipadas usando as interfaces definidas em `src/types/` (ex: `Promise<ProductResponse>`).
  - O arquivo `api.ts` contém a configuração base.
  - **Tratamento de Erros (UX):** É expressamente proibido exibir mensagens de erro vindas diretamente da API sem o devido tratamento. Toda mensagem deve ser traduzida e simplificada para uma linguagem amigável ao usuário final antes de ser exibida no DOM.

### 3. `src/components/` (Componentes Visuais)
- **O que faz:** Elementos de UI reutilizáveis (ex: `ProductCard.tsx`, `Header.tsx`).
- **Regras Estritas:**
  - Tipagem obrigatória para todas as `Props` (ex: `interface ProductCardProps { ... }`).
  - Componentes devem ser o mais "burros" possível. Recebem dados, emitem eventos. Lógica complexa fica nas páginas.

### 4. `src/pages/` (Páginas / Views)
- **O que faz:** Agrupa componentes para formar as telas do sistema e gerencia o ciclo de vida.
- **Regras Estritas:**
  - É aqui que os Hooks de estado e chamadas a `services` devem ocorrer.

### 5. `src/context/` (Estado Global)
- **O que faz:** Compartilha estados entre componentes distantes (ex: `FavoritesContext.tsx`).
- **Regras Estritas:**
  - O contexto e seus provedores devem ter tipagem estrita para os valores que exportam.

### 6. Isolamento de Testes (TDD & E2E)
- **Testes Unitários/Componente:** Arquivos `.test.tsx` devem residir dentro de uma pasta `__tests__` localizada no mesmo nível do arquivo que está sendo testado (ex: `src/components/__tests__/ProductCard.test.tsx`).
- **Testes E2E (Playwright):** Devem residir em uma pasta isolada `/e2e` na raiz do projeto Store, separados do código fonte da aplicação.

## 🧠 Regras de Negócio da Store

### 1. Experiência do Usuário (UX) e Design
- **Aparência Premium:** Seguir a estética de alto padrão com a paleta oficial:
  - **Azul Profundo**, **Dourado Suave**, **Branco Off-white**.
- **Tipografia:** Fontes modernas (`Playfair Display`, `Lato`).
- **Feedback Visual (Toasts):** Devem possuir prioridade máxima (`z-index: 10000`).
- **Indicadores de posição:** Use sempre `src/components/ui/PaginationDots.tsx` em carrosséis e galerias. Não crie novos contadores textuais "1 / N". Ver `docs/spec/ui-pagination-dots.md`.
- **Cache de entrega:** HTML e rotas SPA com `no-cache`; `/assets/*` com `immutable`; navegações do Service Worker em `NetworkFirst`. Ver `docs/spec/frontend-asset-cache.md`.

### 2. Dinamismo e Reatividade
- **Título de Produto:** Deve refletir exatamente a variante selecionada (evitar redundâncias).
- **Preços Dinâmicos:** Selos de `% OFF` e preços riscados só aparecem se aplicáveis.
- **Sincronização de Estado:** A troca de variante deve atualizar instantaneamente Preço, Estoque e Galeria de Imagens.

### 3. Padrões Técnicos
- **Semântica:** Uso rigoroso de HTML5 semântico para SEO e acessibilidade.
- **Tolerância Zero para 'any':** Todo código deve ser rigorosamente tipado.
- **Imagens de Capa:** Vídeos são permitidos na galeria, mas nunca como imagem de capa (`isCover`).
- **Resiliência de chunk:** O `ErrorBoundary` global captura falhas de lazy import, remove Service Workers obsoletos e recarrega no máximo uma vez a cada 60s.

## 🔄 Fluxo Obrigatório para Nova Feature (Exemplo: "Página de Promoções")
1. Defina a interface em `src/types/marketing.ts` (espelhando o DTO do Java).
2. Adicione os métodos no serviço `src/services/marketingService.ts` retornando o tipo correto.
3. Crie os testes falhos em `__tests__` baseados nos requisitos.
4. Crie componentes visuais puros e tipados em `src/components/` (ex: `OutdoorCarousel.tsx`) até o teste passar.
   - O outdoor segue exatamente este fluxo: tipos em `types/marketing.ts`, `getOutdoorBanners()` em `marketingService.ts` e consumo em `pages/Home.tsx` antes do Hero. Ver `docs/spec/outdoor.md`.
5. Monte a página em `src/pages/PromotionsPage.tsx` chamando o serviço e passando dados para os componentes.