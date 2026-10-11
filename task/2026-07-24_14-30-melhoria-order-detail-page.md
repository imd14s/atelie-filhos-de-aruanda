# Melhoria da Página de Detalhes do Pedido — UX/UI OrderDetailPage

**Data de Criação:** 2026-07-24 14:30
**Agente:** opencode
**Branch:** dev
**Status:** Aguardando Revisão

---

## 1. Objetivo

Redesenhar a página de detalhes do pedido (`/perfil/compras/:id`) para alinhá-la com padrões de e-commerces de referência (Amazon, Magazine Luiza, Mercado Livre), removendo ruído desnecessário e adicionando funcionalidades que o cliente realmente precisa.

---

## 2. Análise do Estado Atual

### 2.1 O que SERÁ removido (ruído para o cliente)

| Item | Linha(s) | Justificativa |
|------|----------|---------------|
| UUID do pedido (`cef85863-06be-...`) | 171-173 | Dado técnico interno. Cliente não precisa saber. Usar `order.orderNumber` (já existe no backend, Base36 de 13 chars). |
| Seção "Contato do Cliente" | 336-350 | Mostra nome, e-mail e telefone **do próprio cliente**. Dado interno/administrativo vazando para visão do cliente. |
| Payment status interno (`APPROVED`) | 360-364 | Código técnico `APPROVED` não significa nada para o cliente. Já mostra "Pago via PIX" ou "Cartão de Crédito". |

### 2.2 O que SERÁ adicionado (funcionalidades faltantes)

| Item | Prioridade | Depende de Backend? |
|------|------------|---------------------|
| Timeline visual de rastreamento | Alta | Não (usa `order.status` existente) |
| Previsão de entrega estimada | Alta | Não (cálculo provisório no frontend) |
| Botão copiar código de rastreio | Alta | Não |
| Botão "Comprar novamente" | Média | Não (reutiliza `cartService.add`) |
| Botão "Solicitar Troca ou Devolução" | Média | Não (redireciona para WhatsApp) |
| Suporte sempre visível | Média | Não |
| Logotipo/nome da transportadora | Baixa | Não |

---

## 3. Fluxo de Leitura Obrigatório

Antes de implementar, o agente DEVE ler nesta ordem:
1. `./task/2026-07-24_14-30-melhoria-order-detail-page.md` (este arquivo)
2. `./docs/MASTER_INDEX.md` (mapa do projeto)
3. `./docs/spec/order-management.md` (se existir)
4. `./docs/MEMORIA.md` (bugs e decisões anteriores)
5. Skills: `ui-ux-engineering`, `tdd-ddt`

---

## 4. Especificação Técnica

### 4.1 Componente: OrderTimeline

**Arquivo a criar:** `store/src/components/OrderTimeline.tsx`

**O que faz:** Exibe uma timeline visual vertical/mobile e horizontal/desktop mostrando as etapas do pedido.

**Estrutura visual (mobile = vertical):**
```
✓ Pedido realizado
  24/07/2026 14:30
│
✓ Pagamento confirmado
  24/07/2026 14:31
│
● Enviado
  25/07/2026 10:00
  📦 BR123456789
│
○ Saiu para entrega
│
○ Entregue
```

**Estrutura visual (desktop = horizontal):**
```
✓ ─── ✓ ─── ● ─── ○ ─── ○
Pedido  Pago  Enviado  Entrega  Entregue
```

**Props:**
```typescript
interface TimelineStep {
  key: string;
  label: string;
  icon: LucideIcon;
  completed: boolean;
  current: boolean;
  date?: string;
}

interface OrderTimelineProps {
  status: string;
  createdAt: string;
  updatedAt?: string;
  trackingCode?: string;
}
```

**Mapeamento status → etapas:**

| Status | Etapas completas | Etapa atual |
|--------|-----------------|-------------|
| `PENDING` | Pedido realizado | Pagamento pendente |
| `PAID` | Pedido realizado, Pagamento confirmado | Aguardando envio |
| `SHIPPED` | Pedido realizado, Pagamento, Enviado | Em trânsito |
| `OUT_FOR_DELIVERY` | + Saiu para entrega | Entrega hoje |
| `DELIVERED` | Todas completas | Nenhuma |
| `CANCELED` | Pedido realizado | Cancelado (ícone de erro) |

**Ícones lucide-react:** `CheckCircle`, `CreditCard`, `Truck`, `Package`, `Clock`, `XCircle`

**Posição na página:** Inserir entre o header (status badge) e a seção de "Produtos Adquiridos".

**Responsividade:**
- Mobile (`< md`): Timeline vertical, ícone à esquerda, texto à direita
- Desktop (`>= md`): Timeline horizontal, passos conectados por linha

**Referência visual:** Magazine Luiza "Detalhes da entrega", Amazon Order Tracking

---

### 4.2 Previsão de Entrega Estimada

**Onde:** Dentro do card de rastreio, abaixo do código de rastreio

**Cálculo provisório (sem backend):**

```typescript
// store/src/utils/deliveryEstimate.ts

const SERVICE_DAYS: Record<string, number> = {
  'SEDEX': 3,
  'PAC': 10,
  'JADLOG': 5,
  'JADLOG EXPRESS': 3,
  'JADLOG STANDARD': 5,
  'DEFAULT': 7,
};

export function getEstimatedDeliveryDays(serviceName?: string): number {
  if (!serviceName) return SERVICE_DAYS.DEFAULT;
  const upper = serviceName.toUpperCase();
  for (const [key, days] of Object.entries(SERVICE_DAYS)) {
    if (upper.includes(key)) return days;
  }
  return SERVICE_DAYS.DEFAULT;
}

export function calculateEstimatedDate(createdAt: string, serviceName?: string): Date {
  const created = new Date(createdAt);
  const days = getEstimatedDeliveryDays(serviceName);
  const estimated = new Date(created);
  estimated.setDate(estimated.getDate() + days);
  return estimated;
}

export function formatEstimatedDate(date: Date): string {
  return date.toLocaleDateString('pt-BR', {
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  });
}

export function isDeliveryDelayed(estimatedDate: Date, status: string): boolean {
  if (status === 'DELIVERED' || status === 'CANCELED') return false;
  return new Date() > estimatedDate;
}
```

**Exibição no card de rastreio (`OrderDetailPage.tsx`):**

```tsx
{order.trackingCode && order.status !== 'CANCELED' && (
  <div className="mt-3 pt-3 border-t border-gray-100">
    {isDeliveryDelayed(estimatedDate, order.status) ? (
      <p className="text-xs text-orange-600 font-semibold flex items-center gap-1">
        <AlertTriangle size={12} /> Entrega com atraso — previsão era {formattedDate}
      </p>
    ) : (
      <p className="text-xs text-gray-500">
        Previsão de entrega: <span className="font-semibold text-gray-700">{formattedDate}</span>
      </p>
    )}
  </div>
)}
```

---

### 4.3 Botão Copiar Código de Rastreio

**Onde:** Dentro do card de rastreio, ao lado do código

**Código:**
```tsx
<button
  onClick={() => {
    navigator.clipboard.writeText(order.trackingCode || '');
    addToast('Código de rastreio copiado!', 'success');
  }}
  className="inline-flex items-center gap-1 text-xs text-gray-500 hover:text-gray-700 bg-gray-100 px-2 py-1 rounded transition-colors ml-2"
  aria-label="Copiar código de rastreio"
>
  <Copy size={12} /> Copiar
</button>
```

**Import:** `Copy` do `lucide-react`

---

### 4.4 Botão "Comprar Novamente"

**Onde:** No header da página, ao lado do badge de status (quando `DELIVERED` ou `CANCELED`)

**Lógica:** Reutiliza `cartService.add()` — mesmo padrão do `OrdersPage.tsx:112-138`

```tsx
const handleReorder = async () => {
  if (!order?.items) return;
  try {
    for (const item of order.items) {
      const productId = item.productId || item.product?.id;
      const productName = item.productName || item.product?.name || item.name;
      const price = item.unitPrice || item.price || item.product?.price;
      if (productId && productName && price !== undefined) {
        await cartService.add(
          { id: productId, name: productName, price, images: item.product?.images || [] },
          item.quantity,
          null,
          item.color ?? null,
          item.size ?? null
        );
      }
    }
    addToast('Produtos adicionados ao carrinho!', 'success');
    navigate('/carrinho');
  } catch {
    addToast('Erro ao adicionar produtos ao carrinho.', 'error');
  }
};
```

**Visibilidade:**
```tsx
{(order.status === 'DELIVERED' || order.status === 'CANCELED') && (
  <Button variant="outline" onClick={handleReorder} className="mt-4 w-full">
    <RefreshCw size={14} /> Comprar novamente
  </Button>
)}
```

**Dependências:** `cartService` de `../services/cartService`, `useToast`, `useNavigate`

---

### 4.5 Botão "Solicitar Troca ou Devolução"

**Onde:** Sidebar, logo acima do botão "Cancelar Pedido" (quando `DELIVERED`)

**Implementação:** Reutiliza o modal WhatsApp existente (linhas 542-608)

```tsx
{(order.status === 'DELIVERED') && (
  <button
    onClick={() => {
      setReturnMessage(`Olá, gostaria de solicitar uma troca ou devolução do pedido #${order.orderNumber || order.id?.slice(0,8)}.`);
      setShowWhatsAppModal(true);
    }}
    className="w-full mt-4 py-3 border border-orange-300 text-orange-600 text-xs font-bold uppercase tracking-widest rounded hover:bg-orange-50 transition-colors flex items-center justify-center gap-2"
  >
    <RotateCcw size={14} /> Solicitar Troca ou Devolução
  </button>
)}
```

**Expandir o modal WhatsApp** para aceitar uma `returnMessage` dinâmica (atualmente usa mensagem fixa de cancelamento).

---

### 4.6 Suporte Sempre Visível

**Onde:** Último card da sidebar

**Código:**
```tsx
<div className="bg-white rounded-md shadow-sm border border-gray-200 p-6">
  <h3 className="text-sm font-bold text-gray-800 mb-3 flex items-center gap-2">
    <Phone size={14} /> Precisa de ajuda?
  </h3>
  <p className="text-xs text-gray-500 mb-3">
    Entre em contato conosco para dúvidas sobre seu pedido.
  </p>
  <a
    href="https://wa.me/5511963212172"
    target="_blank"
    rel="noopener noreferrer"
    className="flex items-center justify-center gap-2 w-full py-2.5 bg-green-50 text-green-700 text-xs font-bold uppercase tracking-widest rounded hover:bg-green-100 transition-colors border border-green-200"
  >
    <MessageCircle size={14} /> Falar no WhatsApp
  </a>
</div>
```

---

### 4.7 Logotipo/Nome da Transportadora

**Onde:** Dentro do card de rastreio, acima do código

**Mapeamento:**
```tsx
const PROVIDER_LABELS: Record<string, string> = {
  'MELHOR_ENVIO': 'Melhor Envio',
  'J3_FLEX': 'J3Flex',
  'CORREIOS': 'Correios',
  'JADLOG': 'Jadlog',
};
```

**Exibição:**
```tsx
<p className="text-xs text-gray-500 mb-2">
  📦 {PROVIDER_LABELS[order.shippingProvider?.toUpperCase() || ''] || order.shippingProvider || 'Transportadora'}
  {order.shippingServiceName && ` — ${order.shippingServiceName}`}
</p>
```

---

## 5. Arquivos a Modificar

| Arquivo | Alteração |
|---------|-----------|
| `store/src/pages/OrderDetailPage.tsx` | Remover UUID, Contato, PaymentStatus. Adicionar timeline, estimativa, copiar, comprar novamente, devolução, suporte, transportadora |
| `store/src/components/OrderTimeline.tsx` | **NOVO** — componente de timeline |
| `store/src/utils/deliveryEstimate.ts` | **NOVO** — funções de cálculo de prazo |
| `store/src/types/order.ts` | Adicionar `estimatedDeliveryDate?: string` |
| `store/src/services/orderService.ts` | Nenhuma alteração necessária |
| `store/tests-e2e/orders.spec.ts` | Atualizar seletores E2E afetados |

---

## 6. Ícones Necessários (lucide-react)

| Ícone | Uso |
|-------|-----|
| `Copy` | Botão copiar código de rastreio |
| `RefreshCw` | Botão "Comprar novamente" |
| `RotateCcw` | Botão "Solicitar Troca ou Devolução" |
| `MessageCircle` | Suporte WhatsApp |
| `AlertTriangle` | Status de atraso na entrega |
| `CheckCircle` | Timeline — etapa concluída |
| `CreditCard` | Timeline — pagamento confirmado |
| `Truck` | Timeline — enviado / em trânsito |
| `Package` | Timeline — pedido realizado |
| `Clock` | Timeline — etapa pendente |
| `XCircle` | Timeline — pedido cancelado |

---

## 7. Critérios de Aceitação

| # | Critério |
|---|----------|
| AC1 | UUID completo não é mais exibido — apenas `orderNumber` ou fallback de 8 chars |
| AC2 | Seção "Contato do Cliente" removida |
| AC3 | Payment status `APPROVED` não é mais exibido como texto |
| AC4 | Timeline visual exibe todas as etapas do fluxo de pedido |
| AC5 | Timeline é responsiva (vertical no mobile, horizontal no desktop) |
| AC6 | Previsão de entrega é exibida quando há tracking code |
| AC7 | Alerta de atraso aparece quando data estimada foi ultrapassada |
| AC8 | Botão copiar código funciona (verificar com `navigator.clipboard.readText()`) |
| AC9 | Toast aparece ao copiar código |
| AC10 | "Comprar novamente" adiciona todos os itens ao carrinho e redireciona para `/carrinho` |
| AC11 | "Solicitar Troca ou Devolução" aparece apenas para status `DELIVERED` |
| AC12 | Modal WhatsApp exibe mensagem pré-preenchida com número do pedido |
| AC13 | Card de suporte WhatsApp visível na sidebar |
| AC14 | Nome da transportadora exibido no card de rastreio |
| AC15 | Nenhum erro de TypeScript (`npm run typecheck` passa limpo) |
| AC16 | Testes existentes não quebram |

---

## 8. Riscos e Dependências

| Risco | Mitigação |
|-------|-----------|
| Cálculo de prazo de entrega pode ser impreciso | É uma estimativa provisória. Será substituída por dado real do backend futuramente. |
| `navigator.clipboard.writeText` pode falhar em contextos não-seguros (HTTP) | Fallback: selecionar texto manualmente ou ignorar silenciosamente |
| Modal WhatsApp precisa ser expandido para aceitar mensagem dinâmica | Alteração simples — adicionar prop `message` ao state do modal |

---

## 9. Notas de Implementação

- **Toast:** Usar `useToast()` de `../context/ToastContext` em vez de `window.dispatchEvent(new CustomEvent('show-alert'))` (legacy). O OrderDetailPage atual usa o legacy — pode migrar os existentes também.
- **Padrão de código:** Seguir o padrão do arquivo — classes Tailwind, ícones lucide-react, componentes `ui/Button`.
- **Mobile-first:** Timeline vertical em mobile, horizontal em desktop.
- **Acessibilidade:** Botões com `aria-label`, timeline com `role="list"`.
