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
2. Create ProductEntity with UUID
↓
3. Map Domain → Entity (mapToEntity)
↓
4. Set Category (if provided)
↓
5. Process Variants (clear, add new)
↓
6. Validate SKU (duplicates)
↓
7. Sync Media (estrutura inicial)
↓
8. Save → ProductEntity (transação banco)
↓
9. Publish ProductSavedEvent(isNew=true)
↓
10. Upload images to Cloudinary (se houver imagens) → cidMap
↓
11. sanitizeAndMapEntityImages (processa media com URLs do Cloudinary)
↓
12. Save → ProductEntity (apenas se houve upload de imagens)
↓
13. Return persistenceMapper.toDomain(saved)
```

> **Importante:** O upload para o Cloudinary (passo 10) ocorre **após** o salvamento inicial do produto no banco de dados (passo 8). Isso garante que:
> - Validações de SKU e regras de negócio são verificadas antes de qualquer upload
> - Não há lixo no Cloudinary se validações falharem
> - A transação do banco é atômica (produto válido)
> - Servidor externo (Cloudinary) é acionado apenas após garantia de consistência
> - O processamento de mídia (sanitizeAndMapEntityImages) ocorre sempre, mesmo sem upload

## 7. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **SKU** | Gerado automaticamente se não fornecido (formato: `SKU-{NAME/PROD}-{UUID-PREFIX}`). Não pode duplicar se fornecido manualmente |
| **GTIN** | EAN-13 gerado automaticamente se não fornecido |
| **Imagem Capa** | `isCover=true` apenas uma por variante |
| **Estoque** | Movimento IN/OUT registrado no InventoryService |
| **Cache** | `@CacheEvict(value="products")` no save/update |
| **Slug** | Gerado automaticamente a partir do nome |
| **Nome** | Obrigatório. Usado para gerar slug e SKU automático |
| **Variantes** | Se nenhuma variante informada, cria variante padrão com preço 0 |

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

- **Cenário:** Criação de produto sem imagens
- Given: Product válido sem imagens
- When: saveProduct() chamado
- Then: Produto salvo sem upload para Cloudinary

- **Cenário:** Criação de produto com imagens
- Given: Product válido com MultipartFile[]
- When: saveProduct() chamado
- Then: 1) Produto salvo no banco, 2) Upload para Cloudinary realizado, 3) URLs atualizadas

### Testes de Integração
- `ProductServiceDDTTest` - Data-driven tests
- `ProductControllerIntegrationTest` - Endpoints

### Problemas Conhecidos (Auditoria)
- **Refatoração CA:** ProductImageResponse movido para domain.catalog.model
- **Violação CA:** import `api.catalog.product.dto.ProductImageResponse` encontrado - corrigido
- **Fluxo de Upload:** Upload de imagens movido para pós-transação para evitar lixo no Cloudinary em caso de falha de validação
- **Lombok Fix:** Substituido `@Builder` de classe por construtor explícito com `@Builder` em `ProductEntity` para suportar campos delegados (`name`, `description`, `price`, etc.) que são automaticamente propagados para a variante principal via `ensureMainVariant()`

## 9. Credenciais e Variáveis de Ambiente
```env
# Cloudinary (formato completo: cloudinary://api_key:api_secret@cloud_name)
# A API extrai automaticamente: cloud_name, api_key, api_secret a partir de CLOUDINARY_URL
CLOUDINARY_URL=cloudinary://1234567890abcdef:abcdef1234567890@mycloudname
CLOUDINARY_FOLDER=products

# Cache
SPRING_CACHE_TYPE=simple
```

> **Nota:** O projeto utiliza apenas a variável `CLOUDINARY_URL` que contém todas as credenciais concatenadas. A biblioteca Cloudinary extrai automaticamente os valores de `cloud_name`, `api_key` e `api_secret` a partir dessa URL.

---

## Bloco para MASTER_INDEX.md

```markdown
### 🛍️ Product Service (Produtos)
- **Arquivo:** `spec/backend/product-service.md`
- **Domínio:** Catalog
- **Descrição:** Serviço de gestão de produtos, variantes, imagens e estoque
```