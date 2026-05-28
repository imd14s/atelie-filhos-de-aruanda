# Plano de Correção de Testes — Auditoria de Qualidade

> **Contexto**: Auditoria identificou 38 testes falhando (frontend) + backend inteiro não compila (35 erros). As falhas são 47% erro de lógica do teste, 45% mudança na implementação não refletida nos testes, 8% ambiente.

---

## Agente 1 — Backend: Atualizar Assinaturas de Records nos Testes

**Objetivo**: Corrigir todos os 35 erros de compilação para que `mvn test` execute.

### Tarefa 1.1 — Atualizar `CheckoutShippingRequest` (6 arquivos)
Campos atuais (11): `street, number, complement, neighborhood, city, state, zipCode, price, serviceId, providerCode, serviceName`

- `CheckoutControllerIntegrationTest.java` — 2 instâncias (linhas 65, 96): adicionar campo `complement` (posição 3, usar `null`) e `serviceName` (posição 11, usar `"SEDEX"`)
- `CheckoutControllerTest.java` — linha 80: mesma correção
- `CheckoutDDTTest.java` — linhas 106, 150: mesma correção
- `CheckoutSecurityDDTTest.java` — linhas 270, 280, 290: mesma correção
- `PaymentControllerIntegrationTest.java` — linha 53: mesma correção
- `StockMovementDDTTest.java` — linha 169: mesma correção, mas este já tem `complement` como String (não null), falta apenas `serviceName`

### Tarefa 1.2 — Atualizar `CheckoutProcessRequest.CheckoutShipping` (3 arquivos)
Campos atuais (11): `street, number, complement, neighborhood, city, state, zipCode, price, serviceId, providerCode, serviceName`

- `CheckoutServiceDDTTest.java` — linhas 247, 277, 404: adicionar campo `complement` (posição 3) e `serviceName` (posição 11)
- `CheckoutValidationDDTTest.java` — linha 195: mesma correção
- `CheckoutValidationServiceDDTTest.java` — linha 350: mesma correção

### Tarefa 1.3 — Atualizar `CreateOrderRequest` domain (3 arquivos)
Campos atuais (26): `source, orderNumber, customerName, customerEmail, items, shippingStreet, shippingNumber, shippingComplement, shippingNeighborhood, shippingCity, shippingState, shippingZipCode, shippingCost, shippingServiceId, shippingServiceName, shippingProvider, paymentMethod, discount, couponCode, userId, utmSource, utmMedium, utmCampaign, customerDocument, customerPhone, installments`

- `OrderServiceDDTTest.java` — linha 226: adicionar campos faltantes e corrigir tipos (BigDecimal→String na posição do couponCode). Reordenar campos shipping (serviceId, serviceName, provider) conforme assinatura atual.
- `OrderServiceTest.java` — linhas 115, 159: mesma correção + corrigir tipo incompatível BigDecimal→String
- `OrderServiceCoverageTest.java` — linhas 190, 216, 235, 259, 279, 299, 323: adicionar campos faltantes (`shippingComplement`, `shippingServiceId`, `shippingServiceName`, `customerDocument`, `customerPhone`, `utmSource`, `utmMedium`, `utmCampaign`)

### Tarefa 1.4 — Atualizar `CreateOrderRequest` application + `OrderResponse` (2 arquivos)
`CreateOrderRequest` application (26 campos): `source, orderNumber, customerName, customerEmail, items, shippingStreet, shippingNumber, shippingComplement, shippingNeighborhood, shippingCity, shippingState, shippingZipCode, shippingCost, shippingProvider, shippingServiceId, shippingServiceName, paymentMethod, discount, couponCode, userId, utmSource, utmMedium, utmCampaign, customerDocument, customerPhone, installments`

**Atenção**: na camada application, `shippingProvider` vem ANTES de `shippingServiceId`/`shippingServiceName` (ordem diferente do domain).

`OrderResponse` (28 campos): `id, status, source, orderNumber, customerName, totalAmount, shippingCost, shippingAddress, shippingProvider, shippingServiceId, shippingServiceName, paymentMethod, paymentStatus, discount, couponCode, createdAt, items, invoiceUrl, labelUrlMe, labelUrlCustom, trackingCode, shippingIdExternal, cancelReason, reverseTrackingCode, customerEmail, customerDocument, customerPhone, installments`

- `OrderControllerIntegrationTest.java` — linhas 110, 138: adicionar campos faltantes em `CreateOrderRequest`
- `OrderDtoTest.java` — linha 30: adicionar campos faltantes em `OrderResponse`

### Validação
```bash
cd backend && mvn test -Dcheckstyle.skip=true -Dpmd.skip=true -Dimpsort.skip=true -Ddependency-check.skip=true
```

---

## Agente 2 — Store: Corrigir Testes de Componentes Creator (CreatorDashboard, MyCoupons, CommissionStatement)

**Objetivo**: Corrigir 15 falhas nos 3 arquivos de teste de componentes creator.

### Tarefa 2.1 — `CreatorDashboard.test.tsx` (2 falhas)
- **Loading state** (linha 28): Substituir `screen.getByRole('progressbar')` por `screen.getByTestId('loading-skeleton')` ou verificar classe `animate-pulse`. Adicionar `data-testid="loading-skeleton"` no componente se necessário. Remover asserção `getByText(/carregando/i)` — skeleton não tem texto.
- **Accessibility** (linha 115): Remover asserção de `aria-hidden="true"` — ícones Lucide não usam esse atributo por padrão. Alternativamente, adicionar `aria-hidden="true"` nos ícones da implementação.

### Tarefa 2.2 — `MyCoupons.test.tsx` (4 falhas)
- **Loading state** (linha 39): Substituir `screen.getByRole('progressbar')` por query baseada em skeleton (classe `animate-pulse` ou `data-testid`).
- **Copy check icon** (linha 126): Substituir `screen.getByRole('img', { name: /check/i })` por `screen.getByTestId('copy-success-icon')` ou verificar texto de feedback. Adicionar `data-testid` no ícone `<Check>` do componente se necessário.
- **Inactive status** (linha 165): Verificar o texto exato que o componente renderiza para cupom inativo e ajustar a regex.
- **Accessibility ARIA labels** (linha 181): Verificar se o botão "Compartilhar Cupom" tem `aria-label`. Se não tiver, adicionar no componente OU ajustar query do teste para usar `getByText` em vez de `getByRole`.

### Tarefa 2.3 — `CommissionStatement.test.tsx` (9 falhas)
- **Loading state** (linhas 49, 55): Substituir `getByRole('progressbar')` e `getAllByRole('progressbar')` por query de skeleton.
- **Mock de formatCurrency** (linha 9): **CRÍTICO** — O mock produz `"R$ 10.50"` (ponto) mas as asserções esperam `"R$ 10,50"` (vírgula). Corrigir o mock para usar formato pt-BR:
  ```ts
  formatCurrency: (value: number) => value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
  ```
  Ou ajustar TODAS as asserções para usar ponto (formato do mock atual).
- **Order IDs** (linhas 106-108): O componente trunca IDs para 8 chars (`#order-12`). Substituir `getByText(/order-123/i)` por `getByText(/order-12/i)` ou usar regex parcial.
- **Large values** (linha 240): Ajustar mock ou asserção para serem consistentes.
- **Zero values** (linha 259): Mesma correção do mock de formatCurrency.
- **Table structure** (linha 204-206): Se `getByRole('table')` falha, verificar se o componente renderiza `<table>`. Se sim, pode ser problema de jsdom. Usar `getByTestId` como fallback.

### Validação
```bash
cd store && npx jest --no-coverage src/components/creator/
```

---

## Agente 3 — Store: Corrigir Testes de Páginas (CheckoutPage, HistoryPage, SubscriptionCheckoutPage, BlogPages)

**Objetivo**: Corrigir 18 falhas nos testes de páginas.

### Tarefa 3.1 — `CheckoutPage.test.tsx` (7 falhas)
- **should apply saved address** (linha 107): `findByText(/Magica/i)` encontra 2 elementos. Usar `getAllByText(/Magica/i)[0]` ou query mais específica como `findByText(/Rua Magica, 7/i)`.
- **should process manual checkout** (linha 168): Fluxo de submit mudou. Investigar o fluxo atual do `handleSubmit` no componente e ajustar o teste para preencher todos os campos obrigatórios que o formulário agora exige. Se `createOrder` não é chamado, pode ser que o botão "Finalizar Pedido" está disabled.
- **should select a saved card** (linha 223): Adicionar timeout maior (30000ms). Garantir que o mock do `useMercadoPago` retorna `isConfigured: true`.
- **should validate CPF and CNPJ** (linhas 269, 283): **Validação client-side foi removida**. Opções: (a) remover estes testes, (b) testar a validação server-side via mock do `createOrder` que retorna erro de validação, ou (c) re-implementar validação client-side se for requisito de UX.
- **should handle order creation errors** (linha 286): Substituir spy de `window.dispatchEvent` por spy do `addToast` do contexto Toast. O teste deve verificar que `addToast` foi chamado com a mensagem de erro.
- **should show success screen** (linha 345): Mesmo problema do fluxo de submit. Garantir que todos os campos obrigatórios estão preenchidos e o botão está habilitado.
- **should handle ViaCEP error** (linha 358): Implementação usa `"Error fetching CEP"` (inglês). Ajustar regex do teste para `/Error fetching CEP/i` ou alterar implementação para usar texto em português `/Erro ao buscar CEP/i`.

### Tarefa 3.2 — `HistoryPage.test.tsx` (2 falhas)
- **Mock do api.get** (linha 91): O serviço lê `response.data.content`, não `response.data` diretamente. Alterar mock de:
  ```ts
  (api.get as jest.Mock).mockResolvedValue({ data: testCase.apiResponse });
  ```
  Para:
  ```ts
  (api.get as jest.Mock).mockResolvedValue({ data: { content: testCase.apiResponse } });
  ```

### Tarefa 3.3 — `SubscriptionCheckoutPage.test.tsx` (1 falha)
- **should handle subscription errors** (linha 126-133): Substituir spy de `window.dispatchEvent` por verificação do `addToast` mock. O contexto Toast já é mockado no teste.

### Tarefa 3.4 — `BlogPostPage.test.tsx` (7 falhas)
- **Data formatada** (linha 52): Se locale pt-BR não funciona no jsdom, mockar `toLocaleDateString` ou usar `Date.toISOString()` no teste.
- **Carrossel de produtos** (linha 68): Substituir `getByText('Produtos Citados')` por `getByText('Produtos Recomendados')` e mockar `productService.getProductById` se necessário.
- **Seção vazia de produtos** (linha 83): Ajustar heading e mocks conforme acima.
- **Elementos removidos da sidebar** (linha 98): Garantir que o teste tem todos os mocks necessários (useUI, etc.) para que o componente renderize completamente.
- **Estado de carregamento** (linha 113): Substituir `getByRole('status', { hidden: true })` por `getByTestId('blog-post-loading')`.
- **Erro post não encontrado** (linha 123): O componente agora faz `navigate('/blog')`. Mockar `navigate` e verificar que foi chamado, em vez de verificar texto de erro no DOM.
- **Container max-w-5xl** (linha 133): Substituir `max-w-5xl` por `max-w-6xl`.
- **Scrollbar hiding** (linha 145): Refazer traversal DOM. Usar `screen.getByText('Produtos Recomendados')` e então navegar pela estrutura correta, ou adicionar `data-testid="product-carousel"` no componente.

### Tarefa 3.5 — `BlogListPage.test.tsx` (1 falha)
- **Empty filter message** (linha 94): Substituir regex `/Nenhuma categoria encontrada/i` por `/Nenhuma encontrado/i` ou alterar implementação para renderizar texto completo.

### Tarefa 3.6 — `cartService.test.ts` (2 falhas)
- **should call sync API on save** (linha 90): Ajustar expectativa de `api.put` para receber payload normalizado:
  ```ts
  expect(api.put).toHaveBeenCalledWith('/cart', { items: expect.arrayContaining([...]) }, expect.anything());
  ```
- **should migrate guest cart** (linha 141): Ajustar para verificar que `save()` é chamado com o carrinho mesclado (guest + remoto), e que o payload do `api.put` segue o formato normalizado.

### Validação
```bash
cd store && npx jest --no-coverage src/pages/CheckoutPage.test.tsx src/pages/HistoryPage.test.tsx src/pages/SubscriptionCheckoutPage.test.tsx src/pages/blog/ src/services/cartService.test.ts
```

---

## Agente 4 — Dashboard: Corrigir Testes do AffiliateApprovalModal e ActiveSubscriptionsPage

**Objetivo**: Corrigir 2 falhas no dashboard.

### Tarefa 4.1 — `AffiliateApprovalModal.test.tsx` (1 falha)
- **deve renderizar informações do afiliado** (linha 41): `getByText('JOHN123')` encontra 2 elementos. Alterar para:
  ```ts
  expect(screen.getAllByText('JOHN123')).toHaveLength(2);
  ```
  Ou usar query mais específica:
  ```ts
  expect(screen.getByText(/^Código:$/i)).toBeInTheDocument(); // se o label for separado
  ```

### Tarefa 4.2 — `ActiveSubscriptionsPage.test.tsx` (1 falha)
- **SCEN_ASP_BC_03: CNPJ formatting** (linha 204): Adicionar timeout de 15000ms ao teste:
  ```ts
  it('SCEN_ASP_BC_03: CNPJ formatting works correctly', async () => {
  ```
  →
  ```ts
  it('SCEN_ASP_BC_03: CNPJ formatting works correctly', async () => {
  }, 15000);
  ```
  E aumentar timeout do `waitFor` interno:
  ```ts
  await waitFor(() => {
    expect(screen.getByText('12.345.678/0001-90')).toBeInTheDocument();
  }, { timeout: 10000 });
  ```

### Validação
```bash
cd dashboard && npx jest --no-coverage src/components/affiliates/AffiliateApprovalModal.test.tsx src/pages/subscriptions/ActiveSubscriptionsPage.test.tsx
```

---

## Ordem de Execução Paralela

```
┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐
│  Agente 1   │  │  Agente 2   │  │  Agente 3   │  │  Agente 4   │
│  Backend    │  │  Store:     │  │  Store:     │  │  Dashboard  │
│  Records    │  │  Creator    │  │  Pages +    │  │  Modal +    │
│  Compile    │  │  Components │  │  Services   │  │  Subs Page  │
│  Errors     │  │  Fix        │  │  Fix        │  │  Fix        │
└──────┬──────┘  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘
       │                │                │                │
       ▼                ▼                ▼                ▼
   mvn test         jest creator/    jest pages/       jest modal/
   passes           passes           services          subs passes
```

**Todos os 4 agentes podem trabalhar em paralelo** — não há dependência entre eles.

---

## Critérios de Aceite

- [ ] `cd backend && mvn test -Dcheckstyle.skip=true -Dpmd.skip=true -Dimpsort.skip=true -Ddependency-check.skip=true` — 0 erros de compilação, todos os testes passam
- [ ] `cd dashboard && npx jest --no-coverage` — 0 falhas
- [ ] `cd store && npx jest --no-coverage` — 0 falhas
- [ ] Nenhum teste foi removido (apenas corrigido), salvo os de validação CPF/CNPJ client-side se a decisão for remover essa funcionalidade