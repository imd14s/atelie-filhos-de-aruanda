# Especificação: ProductService (Serviço de Produtos)

## 1. Objetivo
Serviço de aplicação para gestão completa de produtos do catálogo. Gerencia criação, atualização,删除, busca e upload de imagens de produtos, incluindo variantes, categorias e estoque.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/
├── application/service/catalog/product/
│   └── ProductService.java
├── domain/catalog/
│   ├── model/
│   │   ├── Product.java
│   │   ├── ProductVariant.java
│   │   ├── ProductMedia.java
│   │   └── ProductImageResponse.java
│   ├── gateway/
│   │   ├── ProductGateway.java
│   │   └── CategoryGateway.java
│   └── event/
│       └── ProductSavedEvent.java
├── api/catalog/product/
│   ├── ProductController.java
│   └── dto/
└── infrastructure/
    ├── persistence/product/
    │   ├── JpaProductRepository.java
    │   └── entity/
    └── service/media/
        └── CloudinaryService.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x + Spring Cache
- **Mapeamento:** MapStruct (ProductPersistenceMapper)
- **Upload:** Cloudinary (imagens/videos)
- **Transações:** @Transactional
- **Eventos:** ApplicationEventPublisher

## 4. Dependências Relacionadas
- `ProductGateway` (Porta de acesso a produtos)
- `CategoryGateway` (Porta de acesso a categorias)
- `CloudinaryService` (Upload de mídia)
- `InventoryService` (Gestão de estoque)
- `ProductPersistenceMapper` (Conversão Entity ↔ Domain)
- `AiContentService` (Geração de IA)

## 5. Contrato de Interface (API)

### Principais Métodos

| Método | Retorno | Descrição |
|--------|---------|-----------|
| `findById(UUID id)` | Product | Busca produto por ID |
| `saveProduct(Product, MultipartFile[])` | Product | Cria novo produto |
| `updateProduct(UUID, Product, MultipartFile[])` | Product | Atualiza produto |
| `deleteProduct(UUID id)` | void | Remove produto |
| `searchProducts(String query, Pageable)` | Page<Product> | Busca textual |
| `searchAndFilterProducts(String, UUID, String, String, Pageable)` | Page<Product> | Busca com filtros |
| `findAll(Pageable)` | Page<Product> | Lista todos (admin) |
| `uploadImage(MultipartFile)` | ProductImageResponse | Upload de imagem |
| `updateImageUrl(UUID, String)` | void | Atualiza URL da imagem |
| `toggleProductActive(UUID)` | void | Ativa/desativa produto |
| `toggleAlert(UUID)` | Product | Toggle alerta de preço |

---

### Product (Domain Model)
```java
public class Product {
    private UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private UUID categoryId;
    private List<ProductVariant> variants;
    private Boolean active;
    private Boolean alertEnabled;
    // ... outros campos
}
```

### ProductImageResponse (Retorno de upload)
```json
{
  "id": "uuid-a1b2c3d4",
  "url": "https://res.cloudinary.com/.../image.jpg"
}
```

## 6. Fluxo de Criação de Produto

```
1. Receive Product + MultipartFile[]
   ↓
2. Upload images to Cloudinary → cidMap
   ↓
3. Create ProductEntity with UUID
   ↓
4. Map Domain → Entity (mapToEntity)
   ↓
5. Set Category (if provided)
   ↓
6. Process Variants (clear, add new)
   ↓
7. Validate SKU (duplicates)
   ↓
8. Sync Media (images)
   ↓
9. Save → ProductEntity
   ↓
10. Publish ProductSavedEvent(isNew=true)
   ↓
11. Return persistenceMapper.toDomain(saved)
```

## 7. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **SKU** | Obrigatório, não pode duplicar |
| **GTIN** | EAN-13 gerado automaticamente se não fornecido |
| **Imagem Capa** | `isCover=true` apenas uma por variante |
| **Estoque** | Movimento IN/OUT registrado no InventoryService |
| **Cache** | `@CacheEvict(value="products")` no save/update |
| **Slug** | Gerado automaticamente a partir do nome |

## 8. Testes e Garantia de Qualidade

### Testes Unitários
- **Cenário:** Criar produto com SKU duplicado
  - Given: Product com SKU existente
  - When: saveProduct() chamado
  - Then: Lança DuplicateResourceException

- **Cenário:** Upload de imagem inválida
  - Given: MultipartFile vazio
  - When: uploadImage() chamado
  - Then: Lança IllegalArgumentException

- **Cenário:** Toggle product ativo
  - Given: Produto ativo
  - When: toggleProductActive() chamado
  - Then: Produto становится inativo

### Testes de Integração
- `ProductServiceDDTTest` - Data-driven tests
- `ProductControllerIntegrationTest` - Endpoints

### Problemas Conhecidos (Auditoria)
- **Refatoração CA:** ProductImageResponse movido para domain.catalog.model
- **Violação CA:** import `api.catalog.product.dto.ProductImageResponse` encontrado - corrigido

## 9. Credenciais e Variáveis de Ambiente
```env
# Cloudinary
CLOUDINARY_CLOUD_NAME=your_cloud_name
CLOUDINARY_API_KEY=your_api_key
CLOUDINARY_API_SECRET=your_api_secret
CLOUDINARY_FOLDER=products

# Cache
SPRING_CACHE_TYPE=simple
```

---

## Bloco para MASTER_INDEX.md

```markdown
### 🛍️ Product Service (Produtos)
- **Arquivo:** `spec/backend/product-service.md`
- **Domínio:** Catalog
- **Descrição:** Serviço de gestão de produtos, variantes, imagens e estoque
```