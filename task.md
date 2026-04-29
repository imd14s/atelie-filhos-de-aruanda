# Refatoração: Estrutura Produto/Variante - Ateliê Filhos de Aruanda

## 📋 Visão Geral
Refatoração completa da estrutura de produtos para alinhar com a realidade do negócio:
- **Produto** = Agrupador/Container (apenas informações genéricas)
- **Variante** = Produto Real (nome, preço, descrição, estoque, etc.)

## ✅ Concluído

### 1. Banco de Dados
- [x] Migration V55 criada
- [x] Colunas removidas de `products`: name, description, price, weight, height, width, length, last_notified_price, slug
- [x] Colunas adicionadas em `product_variants`: slug, last_notified_price
- [x] Colunas renomeadas: variant_name→title, variant_description→description, stock_quantity→stock, variant_color→color, variant_size→size

### 2. Backend - Entidades
- [x] `ProductEntity.java` - Campos removidos, apenas container
- [x] `ProductVariantEntity.java` - Campos renomeados e adicionados
- [x] `Product.java` (Domain) - Campos removidos
- [x] `ProductVariant.java` (Domain) - Campos renomeados

### 3. Backend - DTOs
- [x] `ProductResponse.java` - Campos removidos
- [x] `ProductVariantResponse.java` - Campos renomeados/adicionados

### 4. Backend - Mappers
- [x] `ProductResponseMapper.java` - Ajustado mapeamento
- [x] `ProductPersistenceMapper.java` - Removido discountPercentage
- [x] `ProductFavoriteMapper.java` - Usando dados da variante
- [x] `CartPersistenceMapper.java` - Usando dados da variante

### 5. Frontend
- [x] `product.ts` - Types atualizados (Product sem title/price, Variant com title obrigatório)
- [x] `ProductService.ts` - Mapeamento atualizado
- [x] `ProductsPage.tsx` - Renderização usando dados da variante principal
- [x] `ProductsPage.test.tsx` - Testes refeitos com mocks corretos

### 6. Checkstyle/PMD
- [x] Imports não utilizados removidos
- [x] Variáveis renomeadas (v→variant)

## ⏳ Em Progresso

### Backend - Services (Corrigir usos de product.getName() e product.getPrice())
- [ ] `ProductService.java` - ~5 ocorrências
- [ ] `ProductSubscriptionService.java` - 1 ocorrência (preço)
- [ ] `ProductVariantService.java` - Ajustar lógica
- [ ] `OrderService.java` - ~3 ocorrências
- [ ] `CheckoutValidationService.java` - ~2 ocorrências
- [ ] `AnalyticsService.java` - ~2 ocorrências
- [ ] `PriceDropNotificationService.java` - ~5 ocorrências
- [ ] `PriceDropListener.java` - ~1 ocorrência

## 📊 Estrutura Final

### Tabela: products
| Campo | Tipo | Descrição |
|-------|------|-----------|
| id | UUID | Identificador do agrupador |
| category_id | UUID | Categoria genérica |
| active | BOOLEAN | Status do agrupador |
| alert_enabled | BOOLEAN | Alerta de estoque |
| parent_variant_id | UUID | Variante principal (FK) |
| created_at, updated_at | TIMESTAMP | Datas |

### Tabela: product_variants
| Campo | Tipo | Descrição |
|-------|------|-----------|
| id | UUID | Identificador da variante |
| product_id | UUID | Produto pai (FK) |
| sku | VARCHAR(255) | Código único comercial |
| gtin | VARCHAR(255) | Código de barras |
| title | VARCHAR(255) | Nome da variante (ex: "P", "M", "Azul") |
| slug | VARCHAR(255) | SEO |
| description | TEXT | Descrição completa |
| price | DECIMAL(19,2) | Preço de venda |
| original_price | DECIMAL(19,2) | Preço original |
| last_notified_price | DECIMAL(19,2) | Último preço notificado |
| stock | INTEGER | Quantidade em estoque |
| weight, height, width, length | DECIMAL(19,2) | Dimensões |
| color | VARCHAR(255) | Cor |
| size | VARCHAR(255) | Tamanho |
| is_main | BOOLEAN | É a variante principal? |
| active | BOOLEAN | Status |
| created_at, updated_at | TIMESTAMP | Datas |

### Frontend: Product Type
```typescript
interface Product {
  id: string;
  active: boolean;
  alertEnabled?: boolean;
  category: string;
  parentVariantId?: string;
  stock: number; // Soma das variantes ativas
  variants: ProductVariant[];
  media?: ProductMedia[];
  tenantId: string;
  createdAt: string;
  updatedAt: string;
}

interface ProductVariant {
  id?: string;
  sku: string;
  gtin?: string;
  title: string; // Nome da variante (ex: "P", "Azul")
  slug?: string;
  description?: string;
  price: number;
  originalPrice?: number;
  lastNotifiedPrice?: number;
  stock: number;
  weight?: number;
  height?: number;
  width?: number;
  length?: number;
  color?: string;
  size?: string;
  imageUrl?: string;
  isMain?: boolean;
  active?: boolean;
  media?: ProductMedia[];
  createdAt?: string;
  updatedAt?: string;
}
```

## 🔧 Regra de Acesso

### Para obter dados do produto (nome, preço, descrição, etc.):
```java
// JAVA
ProductVariant mainVariant = product.getVariants().stream()
    .filter(v -> v.getIsMain())
    .findFirst()
    .orElse(product.getVariants().get(0));

String title = mainVariant.getTitle();
BigDecimal price = mainVariant.getPrice();
String description = mainVariant.getDescription();
```

```typescript
// TypeScript
const mainVariant = product.variants.find(v => v.id === product.parentVariantId || v.isMain) 
    || product.variants[0];

const title = mainVariant?.title;
const price = mainVariant?.price;
const description = mainVariant?.description;
```

## 📁 Arquivos Modificados

### Backend
- `backend/src/main/resources/db/migration/V55__refactor_product_variant_structure.sql`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/product/entity/ProductEntity.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/product/ProductVariantEntity.java`
- `backend/src/main/java/com/atelie/ecommerce/domain/catalog/model/Product.java`
- `backend/src/main/java/com/atelie/ecommerce/domain/catalog/model/ProductVariant.java`
- `backend/src/main/java/com/atelie/ecommerce/application/dto/catalog/product/ProductResponse.java`
- `backend/src/main/java/com/atelie/ecommerce/application/dto/catalog/product/ProductVariantResponse.java`
- `backend/src/main/java/com/atelie/ecommerce/api/catalog/product/mapper/ProductResponseMapper.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/product/mapper/ProductPersistenceMapper.java`
- `backend/src/main/java/com/atelie/ecommerce/api/marketing/mapper/ProductFavoriteMapper.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/cart/mapper/CartPersistenceMapper.java`

### Frontend
- `dashboard-admin/src/types/product.ts`
- `dashboard-admin/src/services/ProductService.ts`
- `dashboard-admin/src/pages/products/ProductsPage.tsx`
- `dashboard-admin/src/pages/products/ProductsPage.test.tsx`

### Pendentes (Services)
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/ProductService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/ProductSubscriptionService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/order/OrderService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/checkout/CheckoutValidationService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/analytics/AnalyticsService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/PriceDropNotificationService.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/PriceDropListener.java`

## 🎯 Próximos Passos

1. Corrigir Services Backend (substituir product.getName() por variant.getTitle(), etc.)
2. Compilar backend (`mvn clean compile -DskipTests`)
3. Executar testes backend (`mvn test`)
4. Executar testes frontend (`npm test`)
5. Validar integração
