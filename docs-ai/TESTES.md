## Metodologia de Trabalho (Humano & IA)

> [!IMPORTANT]
> **Diretiva de Veracidade**: Todas as informações contidas neste documento devem ser rigorosamente verídicas e baseadas em relatórios técnicos (JaCoCo para Backend, Istanbul/Jest para Frontend). É proibido inflar porcentagens manualmente.

Este documento atua como um **Contrato de Qualidade** entre desenvolvedores humanos e agentes de IA:
1.  **Validação Quantitativa**: A cobertura é medida pelo JaCoCo (Backend) e Istanbul (Frontend), focando em instruções e ramificações (branches).
2.  **Validação Qualitativa**: Além dos números, cada teste deve garantir a conformidade com as Regras de Negócio.
3.  **Fluxo de Trabalho**: Antes de concluir qualquer tarefa, a IA deve rodar os testes, gerar os relatórios e atualizar as planilhas abaixo.

---

# Backend

### 📊 Planilha de Cobertura e Arquivos Testados

| Arquivos Testados | Cobertura | Status |
| :--- | :--- | :--- |
| **ECOSISTEMA (BACKEND GERAL)** | **2.20%** | **EM EVOLUÇÃO** |
| `UserPromotionService.java` | 80.61% | SUCESSO |
| `ProductService.java` | 58.05% | SUCESSO |
| `ProductVariantEntity.java` | 65.72% | SUCESSO |
| `ProductEntity.java` | 29.64% | SUCESSO |
| `UserEntity.java` | 8.31% | SUCESSO |

### 🛡️ Detalhamento dos Testes

#### 1 - Test promoção de usuario
**Regra**: Apenas usuários com role `ADMIN` podem promover usuários. `EMPLOYEE` e `CUSTOMER` possuem restrições de acesso e promoção.
- **Arquivos**: `UserPromotionService.java`, `UserEntity.java`
- **Status**: Validado via `UserPromotionServiceTest`

#### 2 - Test independência de variantes
**Regra**: Cada variante possui registros independentes (Título/Descrição). Não herda dados de variantes vizinhas, apenas do Produto Pai se estiverem vazios.
- **Arquivos**: `ProductService.java`, `ProductVariantEntity.java`
- **Status**: Validado via `ProductServiceTest.saveProduct_WithMultipleVariants_ShouldMaintainIndependence`

---

# Dashboard

### 📊 Planilha de Cobertura e Arquivos Testados

| Arquivos Testados | Cobertura | Status |
| :--- | :--- | :--- |
| **DASHBOARD ADMIN (GERAL)** | **--%** | **EM TESTE** |
| `VariantsManager.tsx` | 100% | SUCESSO |
| `ProductForm.tsx` | 84.28% | SUCESSO |

### 🛡️ Detalhamento dos Testes

#### 1 - Test CRUD completo e independência de variantes
**Regra**: A aplicação deve garantir a criação e edição do produto junto com suas variantes. A inclusão de novas variantes ocorre isoladamente, não herdando dados da variante anterior (exceto quando explicitamente definido como herança do Pai). Cada variante agora possui campos fixos de `Cor` e `Tamanho`.
- **Arquivos**: `ProductForm.tsx`, `VariantsManager.tsx`
- **Status**: Validado via `should handle complete CRUD with variant independence and parent selection` e testes de atributos fixos.

#### 2 - Test edição de variante e migração de atributos fixos
**Regra**: O formulário deve garantir edição independente em variantes persistentes e salvamento de novas sub-informações. Atributos antes em JSON (`attributes_json`) agora são colunas fixas `color` e `size`, operando desacoplados de dados Master do Produto.
- **Arquivos**: `ProductForm.tsx`, `ProductVariantEntity.java`, `V27 migration`
- **Status**: Validado via `should load all variant data correctly into the form when switching between variants for editing`.

#### 3 - Test sincronização de dados Root e Variantes
**Regra**: Alterações no título e descrição do produto (root) devem ser refletidas automaticamente em todas as variantes que não possuem personalização própria (herança), garantindo que a informação correta seja persistida sem necessidade de preenchimento manual redundante.
- **Arquivos**: `ProductForm.tsx`
- **Status**: Validado via `should synchronize root title and description changes to inherited variants`

#### 4 - Test persistência de Variante Pai e Dimensões
**Regra**: A aplicação deve garantir que a primeira variante adicionada seja marcada como pai automaticamente e que essa seleção persista mesmo após a adição de múltiplas variantes. Além disso, valida a herança correta de dimensões e pesos.
- **Arquivos**: `ProductForm.tsx`
- **Status**: Validado via `should maintain parentVariantId when adding multiple variants without manual change` e `should show error for incomplete dimensions`

---

# Loja Virtual

### 📊 Planilha de Cobertura e Arquivos Testados

| Arquivos Testados | Cobertura | Status |
| :--- | :--- | :--- |
| **LOJA VIRTUAL (GERAL)** | **--%** | **PENDENTE** |

### 🛡️ Detalhamento dos Testes

> [!NOTE]
> Testes para a Loja Virtual estão em fase de planejamento para garantir a integridade do checkout e exibição de produtos.