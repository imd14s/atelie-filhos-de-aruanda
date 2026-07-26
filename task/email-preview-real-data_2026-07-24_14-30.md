# Email Preview - Dados Reais do DB

**Data de Criação:** 2026-07-24 14:30
**Agente:** opencode

## Objetivo

Garantir que o preview de templates de email use dados reais do banco de dados (produto/variante e admin) para facilitar a edição e correção de templates. Dados hardcoded são exclusivos do preview — nunca devem vazar para envio real de emails.

## Especificação Técnica

### 1. Backend — EmailTemplateService.java

**Arquivo:** `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/EmailTemplateService.java`

**Novas dependências a injetar:**
- `ProductGateway` — buscar 1º produto ativo do DB
- `UserGateway` — buscar 1º admin do DB

**Novo método `getPreviewContext(AutomationType type)`:**
- Busca 1º produto ativo (`productGateway.findByActiveTrue(PageRequest.of(0, 1))`)
  - Extrai: `product_name` (título da variante principal), `new_price` (preço), imagem URL
- Busca 1º admin (`userGateway.findAll()` filtrado por role ADMIN)
  - Extrai: `name`, `email`, `customer_name`
- Gera aleatório:
  - Código: `String.format("%06d", random(100000, 999999))`
  - Token reset: `UUID.randomUUID().toString()`
  - Senha: `"Aruanda@" + random(1000,9999) + "#" + randomChars(3)`
  - Order ID: `"PED-" + random(10000, 99999)`
- Monta `List<OrderItem>` mock a partir do produto real + dados aleatórios
- Renderiza `order_items` com `EmailTemplateRenderer.buildCustomerItemsHtml()`
- **Sem fallback** — se DB vazio, placeholders ficam literais

**Método `renderPreview()`:**
- Substituir chamada `getSampleContext()` por `getPreviewContext()`

### 2. Backend — EmailTemplateServiceTest.java

**Arquivo:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/EmailTemplateServiceTest.java`

**Atualização:**
- Adicionar mocks para `ProductGateway` e `UserGateway` no construtor
- Não adicionar testes complexos — apenas atualizar o setUp()

### 3. Frontend — EmailTemplatesPage.tsx

**Arquivo:** `dashboard/src/pages/marketing/EmailTemplatesPage.tsx`

**Mudança:**
- Adicionar `useEffect` que monitora `editingTemplate?.id`
- Quando muda e `showPreview` é true, chama `loadPreview()`

## Validação

1. `mvn clean compile` — compilação backend
2. `mvn test` — testes backend
3. `npm run typecheck` — verificação de tipos frontend
4. `npm run lint` — linter frontend
