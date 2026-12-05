# 💰 Financeiro, Estoque, Precificação, Canais de Venda e Insumos — Visão Global

## Visão Geral e Objetivo de Negócio

O módulo **Financeiro & Operação** concentra o controle financeiro do ateliê em uma única página do painel administrativo, com cinco abas:

1. **Financeiro** — vendas manuais (feiras, Instagram, WhatsApp), despesas, origens de venda, margem estimada e o resumo consolidado.
2. **Estoque** — saldo das variantes publicadas no site e itens avulsos de produção (embalagens, tecidos, materiais).
3. **Precificação** — fichas técnicas que somam apenas o **custo de produção** (insumos, mão de obra, custos fixos rateados e embalagem); as taxas da empresa e de cada canal de venda são aplicadas automaticamente e o preço sugerido de cada canal aparece ao abrir a ficha.
4. **Canais de Venda** — taxas fixas da empresa (impostos, custo do site, taxa de pagamento, perda e margem padrão) e cadastro dos canais de venda (Mercado Livre, TikTok, revenda...) com a lista livre de taxas de cada um.
5. **Insumos** — cadastro de insumos com quantidade e preço da embalagem para calcular o custo unitário.

Objetivo de negócio: substituir a planilha `controle_de_estoque.xlsx` por uma fonte de verdade única, rastreável e auditável, sem duplicar regra de cálculo entre telas.

### Decisões de negócio aprovadas

| Tema | Decisão |
|------|---------|
| Escopo do VGV | Vendas manuais **+ pedidos pagos do site**, com quebra por canal |
| Lucro | **Lucro estimado = VGV × margem informada** (paridade com a planilha) |
| Resultado | Lucro estimado − despesas do período |
| Estoque | **Híbrido**: variante real do catálogo para produtos do site; itens avulsos têm lista própria |
| Margem | Persistida como **fração** (0 a 1), exibida como percentual no painel |
| Data do corte do site | `createdAt` do pedido pago (até existir campo próprio de pagamento) |
| Fuso dos cortes | `America/Sao_Paulo` |
| Conteúdo da ficha | **Somente custo de produção** + margem desejada da ficha |
| Taxas da empresa | Cadastro único (impostos, custo do site, taxa de pagamento, perda e margem padrão) |
| Taxas por canal | Lista livre por canal (nome + tipo `%`/`R$` + valor); soma dos `%` entra na taxa variável do canal |
| Margem | **Por ficha**, com o padrão vindo das configurações da empresa; medida sobre o preço de venda |
| Lucro por canal | O preço do canal **preserva o mesmo lucro em R$** do preço base do site |

## Arquitetura e Fluxo de Integração

```mermaid
flowchart LR
    subgraph Dashboard
        FP[FinancePage]
        OV[FinanceOverviewTab]
        ST[StockTab]
        PR[PricingTab]
        CH[SalesChannelsTab]
        SU[SuppliesTab]
        FS[FinanceService]
        FP --> OV
        FP --> ST
        FP --> PR
        FP --> CH
        FP --> SU
        OV --> FS
        ST --> FS
        PR --> FS
        CH --> FS
        SU --> FS
    end

    subgraph Backend
        AFC[AdminFinanceController]
        ASC[AdminStockItemController]
        ARC[AdminPricingRecipeController]
        APS[AdminPricingSettingsController]
        ASL[AdminSalesChannelController]
        ASU[AdminSupplyController]
        FSS[FinanceSummaryService]
        FIN[FinanceService]
        STK[StockItemService]
        PRI[PricingService]
        PRS[PricingSettingsService]
        SCS[SalesChannelService]
        SUP[SupplyService]
        AFC --> FSS
        AFC --> FIN
        ASC --> STK
        ARC --> PRI
        APS --> PRS
        ASL --> SCS
        ASU --> SUP
        PRI --> PRS
        PRI --> SCS
    end

    subgraph Dados
        DB[(PostgreSQL)]
        INV[InventoryService]
    end

    FS -->|/api/admin/finance| AFC
    FS -->|/api/admin/finance/stock-items| ASC
    FS -->|/api/admin/finance/recipes| ARC
    FS -->|/api/admin/finance/pricing-settings| APS
    FS -->|/api/admin/finance/sales-channels| ASL
    FS -->|/api/admin/finance/supplies| ASU
    FIN --> DB
    FSS --> DB
    STK --> DB
    PRI --> DB
    PRS --> DB
    SCS --> DB
    SUP --> DB
    FIN -->|baixa/estorno de venda manual| INV
```

### Fluxo de cálculo do preço de venda

```mermaid
sequenceDiagram
    participant Admin as Painel
    participant API as AdminPricingRecipeController
    participant Pri as PricingService
    participant Set as PricingSettingsService
    participant Ch as SalesChannelService
    participant DB as PostgreSQL

    Admin->>API: POST /api/admin/finance/recipes/simulate
    API->>Pri: simulate(request)
    Pri->>Set: currentSettings()
    Set->>DB: Busca das taxas da empresa
    Pri->>Ch: listActiveChannels()
    Ch->>DB: Canais ativos com taxas
    Pri->>Pri: Custo de produção + preço base
    loop Para cada canal ativo
        Pri->>Pri: Preço do canal (taxas % + fixas)
    end
    Pri-->>Admin: Composição, preço base e preço por canal
```

### Fluxo de venda manual com baixa de estoque

```mermaid
sequenceDiagram
    participant Admin as Painel
    participant API as AdminFinanceController
    participant Fin as FinanceService
    participant Inv as InventoryService
    participant DB as PostgreSQL

    Admin->>API: POST /api/admin/finance/sales
    API->>Fin: createSale(request)
    Fin->>DB: Grava venda manual (margem em fração)
    alt Variante informada e "afeta estoque"
        Fin->>Inv: Baixa de estoque da variante
        Inv->>DB: Movimento OUT + saldo
        Fin->>DB: Marca stockApplied = true
    end
    Fin-->>Admin: Venda criada
    Note over Admin,DB: Exclusão/edição devolve o saldo quando stockApplied = true
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | Endpoints ADMIN, serviços de domínio financeiro, migrations V17/V18/V19, testes DDT e de integração |
| **dashboard** | Página unificada com abas, modais de venda/despesa/insumo/item/movimento/ficha/canal, cards de resumo e gráficos |
| **store** | Sem alteração direta; consome estoque e pedidos pagos que alimentam o VGV do site |

## APIs REST (todas exigem role ADMIN)

### Financeiro (`/api/admin/finance`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/summary?period=7d\|30d\|90d&originId={id}` | Totais de hoje, mês, período, período anterior, série diária, canais e top produtos; `originId` recorta todos os indicadores |
| GET | `/sales` | Lista vendas manuais paginadas (`startDate`, `endDate`, `originId`, `q`) |
| POST | `/sales` | Registra venda manual (produto do site ou produto externo) |
| PUT | `/sales/{id}` | Edita venda manual e reconcilia estoque |
| DELETE | `/sales/{id}` | Exclui venda manual e devolve estoque quando aplicável |
| GET | `/expenses` | Lista despesas paginadas (`startDate`, `endDate`, `originId`, `q`) |
| POST | `/expenses` | Registra despesa |
| PUT | `/expenses/{id}` | Edita despesa |
| DELETE | `/expenses/{id}` | Exclui despesa |
| GET | `/origins` | Lista origens de venda/despesa |
| POST | `/origins` | Cria origem |
| PUT | `/origins/{id}` | Edita origem |
| DELETE | `/origins/{id}` | Exclui origem sem uso |
| GET | `/settings` | Lê a margem do site |
| PUT | `/settings` | Salva a margem do site (fração) |

### Estoque avulso (`/api/admin/finance/stock-items`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/stock-items` | Lista itens avulsos em ordem alfabética |
| POST | `/stock-items` | Cria item com saldo inicial opcional (gera movimento IN) |
| PUT | `/stock-items/{id}` | Edita nome, unidade e estoque mínimo |
| DELETE | `/stock-items/{id}` | Exclui item e histórico |
| POST | `/stock-items/{id}/movements` | Registra IN, OUT ou ADJUST |
| GET | `/stock-items/{id}/movements` | Histórico do mais recente para o mais antigo |

### Precificação (`/api/admin/finance/recipes`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/recipes` | Lista fichas com custo de produção, preço base e preço por canal |
| POST | `/recipes/simulate` | Simula a ficha sem gravar |
| POST | `/recipes` | Cria ficha |
| PUT | `/recipes/{id}` | Edita ficha |
| DELETE | `/recipes/{id}` | Exclui ficha |

### Taxas da empresa (`/api/admin/finance/pricing-settings`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/pricing-settings` | Lê impostos, custo do site, taxa de pagamento, perda e margem padrão |
| PUT | `/pricing-settings` | Salva as taxas fixas da empresa |

### Canais de venda (`/api/admin/finance/sales-channels`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/sales-channels` | Lista canais com as taxas e o total de cada tipo |
| POST | `/sales-channels` | Cria canal com a lista livre de taxas |
| PUT | `/sales-channels/{id}` | Edita canal e substitui a lista de taxas |
| DELETE | `/sales-channels/{id}` | Exclui canal e suas taxas |

### Insumos (`/api/admin/finance/supplies`)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/supplies` | Lista insumos com custo unitário |
| POST | `/supplies` | Cria insumo |
| PUT | `/supplies/{id}` | Edita insumo |
| DELETE | `/supplies/{id}` | Exclui insumo não usado em fichas |

> Ajuste rápido de variante do catálogo reutiliza `POST /api/inventory/{variantId}` (já existente, ADMIN).

## Regras de Negócio

### 1. Venda manual

- `grossValue = unitPrice × quantity` (`HALF_UP`, 2 casas).
- `estimatedProfit = grossValue × marginPercent`, com margem em fração.
- Produto do site: guarda `variantId`, título, SKU, rótulo da variante e imagem.
- Produto externo: título livre, sem variante.
- `affectsStock = true` só tem efeito quando há variante; a baixa usa `InventoryService`.
- Exclusão ou edição com redução devolve o saldo quando `stockApplied = true`.
- Estoque insuficiente retorna **409** com mensagem específica.

### 2. Despesa e origem

- Despesa pertence a uma origem e tem data, motivo e valor.
- Origem em uso por venda ou despesa não pode ser excluída (conflito).
- Origens e despesas alimentam o resultado do período.

### 3. Resumo financeiro

| Indicador | Fórmula |
|-----------|---------|
| VGV site | Soma dos pedidos pagos no intervalo |
| VGV manual | Soma de `grossValue` das vendas manuais |
| VGV total | VGV site + VGV manual |
| Lucro manual | Soma de `estimatedProfit` |
| Lucro site | `VGV site × margem do site` (0 quando não configurada) |
| Despesas | Soma das despesas do intervalo |
| Resultado | Lucro manual + lucro site − despesas |
| Margem média | Lucro total ÷ VGV total (4 casas, fração) |
| Período anterior | Mesma janela imediatamente antes do período escolhido |

- Recortes: hoje, mês corrente e período (7/30/90 dias).
- `previousPeriodTotals` é `null` quando não há janela anterior calculável.
- Canal "SITE" é sintetizado na quebra por canal, sem origem cadastrada.
- O parâmetro opcional `originId` aplica o recorte da origem a **todos** os indicadores (hoje, mês, período atual e anterior, série diária, canais e top produtos), não apenas às listas.
- Ao filtrar uma origem que não é o `SITE`, os pedidos pagos do site saem do recorte e as despesas da origem permanecem. Ao filtrar a origem `SITE`, o VGV dos pedidos pagos é preservado e as vendas manuais saem do recorte.

#### Fuso horário da persistência

- Os cortes de hoje/mês/período usam `America/Sao_Paulo` explicitamente (`FinanceService.SAO_PAULO_ZONE`).
- As colunas `sale_date`, `expense_date` e `next_delivery` são `DATE` sem fuso; por isso o fuso padrão da JVM **precisa** ser `America/Sao_Paulo` desde o carregamento da aplicação (`EcommerceApplication`), e não em um `@PostConstruct`.
- Motivo: a camada de persistência captura o fuso padrão durante a inicialização. Quando a JVM sobe em UTC (runners da CI), a leitura de `DATE` retrocede um dia e os lançamentos de "hoje" somem dos cards de hoje/mês.
- Containers de produção e de desenvolvimento já sobem com `TZ=America/Sao_Paulo`; a fixação no código garante o mesmo comportamento quando a variável não é informada.
- Para evitar regressões, a suíte do backend deve ser validada também com a JVM em UTC (`-DargLine=-Duser.timezone=UTC`), provando que a aplicação não depende do fuso do host.

### 4. Insumo

- `unitCost = packagePrice ÷ packageQuantity` (`HALF_UP`, 2 casas).
- `packageQuantity > 0`; `packagePrice >= 0`.
- Nome único (case-insensitive).

### 5. Ficha de precificação

A ficha guarda **somente o custo de produção** do produto e a margem desejada (sobre o preço de venda):

```
custoProducao = Σ(quantidadeUsada × custoUnitárioInsumo)
              + mãoDeObra + custosFixosRateados + embalagem

taxaVariavelEmpresa = margemFicha + impostos + taxaPagamento + perda

preçoBase = (custoProducao + custoSite) ÷ (1 − taxaVariavelEmpresa)

lucroBase = preçoBaseExato × margemFicha        (2 casas para exibição)

taxasEmpresaSemMargem = impostos + taxaPagamento + perda

preçoCanal = (custoProducao + custoSite + Σ(taxas fixas do canal) + lucroBase)
             ÷ (1 − taxasEmpresaSemMargem − Σ(percentuais do canal))
```

- `taxaVariavelEmpresa >= 1` ou `(taxasEmpresaSemMargem + percentuais do canal) >= 1` (denominador ≤ 0) → **400 Bad Request** com mensagem clara.
- Arredondamento `HALF_UP`, 2 casas. O lucro do canal usa o preço base exato (sem arredondar o preço base) para não acumular diferença de centavos.
- Canal sem taxas reproduz exatamente o preço base, porque o lucro em reais é o mesmo e o denominador é idêntico.
- A resposta expõe a composição (`suppliesCost`, `laborCost`, `fixedCost`, `packagingCost`, `productionCostTotal`, `siteCost`, `variableRateTotal`, `profit`, `context`) e a lista `channelSuggestions` com preço sugerido, valor recebido, **lucro preservado** e margem resultante de cada canal ativo.
- A margem resultante do canal é medida **depois de todas as taxas** (da empresa e do canal); ela cai quando o canal cobra comissão, mas o lucro em reais permanece igual ao do site.

### 6. Taxas da empresa

| Campo | Padrão (planilha "TABELA DE GASTOS") | Faixa |
|-------|--------------------------------------|-------|
| Margem padrão | 50% | 0% a 100% |
| Impostos (DAS) | 5% | 0% a 100% |
| Custo do site | R$ 1,20 | >= 0 |
| Taxa de pagamento | 5% | 0% a 100% |
| Perda e devolução | 3% | 0% a 100% |

- Configuração única da empresa; quando não houver registro gravado, o padrão acima é aplicado.
- A margem padrão é usada como valor inicial das novas fichas; cada ficha pode ter a sua própria margem.

### 7. Canal de venda

- Lista livre de taxas: descrição + tipo (`PERCENT` ou `FIXED`) + valor.
- Percentuais entre 0% e 100%; valores fixos ≥ 0; taxa percentual exige percentual e taxa fixa exige valor.
- Nome do canal único (case-insensitive); canais inativos não entram nas sugestões de preço.
- Os percentuais do canal somam-se às taxas da empresa **sem a margem** (a margem vira lucro em R$ no numerador); as taxas fixas somam-se ao custo por venda.
- Canal sem taxas cadastradas repete o preço base da ficha, mantendo o mesmo lucro em reais.

### 8. Estoque avulso

- `create` aceita saldo inicial; se positivo, registra movimento `IN` "Saldo inicial".
- `update` não altera saldo — toda mudança de saldo passa por movimentação.
- `IN` e `OUT` exigem quantidade > 0; `OUT` não pode deixar saldo negativo (**409**).
- `ADJUST` define o saldo alvo diretamente (não pode ser negativo).
- `lowStock = quantity <= minimumQuantity`.
- Nome único; unidade e mínimo obrigatórios.

### 9. Auditoria

- Toda escrita financeira (venda, despesa, origem, margem, insumo, ficha, canal de venda, taxas da empresa, estoque) é registrada em `AuditService` com recurso `FINANCE`.
- A tela de auditoria lista os eventos do mais recente para o mais antigo.

## KPIs do Painel

| KPI | Onde aparece |
|-----|--------------|
| VGV Total (7/30/90 dias) | Card principal + comparativo com período anterior |
| Resultado do período | Card + gráfico diário |
| Despesas do período | Card + série diária |
| Margem média | Card |
| VGV de hoje / do mês | Cards de recorte |
| Quebra por canal | Lista/gráfico de canais |
| Top produtos | Lista dos mais vendidos |
| Itens avulsos e abaixo do mínimo | Aba Estoque |
| Preço sugerido médio | Aba Precificação |
| Custo unitário por insumo | Aba Insumos |
| Preço base e preço por canal | Aba Precificação (modal da ficha) |
| Taxas da empresa e por canal | Aba Canais de Venda |

## Dependências Externas Compartilhadas

- PostgreSQL (migrations `V17` financeiro, `V18` estoque/precificação/insumos e `V19` taxas da empresa + canais de venda).
- `InventoryService` para baixa/estorno de variantes e ajuste rápido.
- Nenhuma dependência de gateway de pagamento ou emissão fiscal.

## Segurança

- Todos os endpoints exigem `hasRole('ADMIN')`.
- DTOs de resposta não expõem dados internos de infraestrutura.
- Escritas registram o usuário autenticado na auditoria.
- Valores monetários e percentuais são validados na borda (`@Valid`) e no domínio.

## Testes Essenciais

| Suíte | Cobertura |
|-------|-----------|
| `FinanceSummaryComparisonDDTTest` | Comparativo com período anterior, margem do site e recortes |
| `PricingCalculationDDTTest` | Custo unitário, custo de produção, preço base e lucro em reais com oráculos da planilha (SABONETE 21,75; VELAS RITUALÍSTICAS 22,72; VELAS AROMÁTICAS 36,73; ESCALDA-PÉ 24,76) |
| `ChannelPricingDDTTest` | Preço por canal preservando o lucro (13%, 20% + R$ 1,50, sem taxas), valor recebido, lucro preservado, margem resultante e denominador inválido |
| `FinanceControllerIntegrationTest` | Contrato dos endpoints financeiros e RBAC |
| `StockAndPricingIntegrationTest` | Insumos, fichas, estoque avulso, movimentações, CRUD de canais, taxas da empresa, preço/lucro por canal e RBAC |
| `FinancePage.test.tsx` | Abas, filtros (período e origem), estados vazio/erro e comparativo |
| `RecipeEditor.test.tsx` | Insumo novo em branco no topo com seleção consciente, simulação e lucro em reais |
| `RecipeDetailsModal.test.tsx` | Preço sugerido por canal |

## Variáveis de Ambiente

| Variável | Descrição | Obrigatória |
|----------|-----------|-------------|
| `SPRING_DATASOURCE_*` | Conexão com PostgreSQL | Sim |
| (nenhuma chave específica do módulo) | Margem e parâmetros ficam no banco | — |

## Bloco para MASTER_INDEX.md

```markdown
### 💰 Financeiro, Estoque, Precificação, Canais de Venda e Insumos
- **Arquivo:** `spec/finance.md`
- **Domínio:** Finance / Operations
- **Descrição:** Vendas manuais, despesas, VGV com site, resultado, estoque híbrido, fichas de precificação com custo de produção, taxas da empresa, canais de venda e insumos em uma página com abas
```
