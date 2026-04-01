# 📊 Relatório de Testes: Criação e Edição de Produtos

Este relatório detalha a cobertura de testes para a página de criação de novos produtos (`/products/new`) e os fluxos de edição, abrangendo tanto o Dashboard Admin quanto o Backend.

---

## 🖥️ Dashboard Admin (Frontend)

A funcionalidade de produtos no dashboard é validada por uma suíte robusta de testes que simula desde interações isoladas até fluxos de integração complexos.

### 1. `ProductForm.test.tsx` (Teste de Unidade/Componente)
Este é o teste principal do componente `ProductForm`, garantindo que a interface se comporte corretamente em diferentes estados.
- **Criação de Produto:** Valida se o formulário renderiza corretamente para novos produtos e se o envio chama o serviço de criação.
- **Edição de Produto:** Valida o carregamento de dados existentes e a persistência de alterações ao clicar em "Salvar".
- **Gestão de Variantes:** Testas a adição, edição e remoção de variantes dentro do formulário, garantindo independência entre elas (ex: preços e títulos diferentes).
- **Validações de Campo:** Verifica se campos obrigatórios (Título, Categoria, Imagem Principal) bloqueiam a submissão se vazios.
- **IA Integration:** Testa a funcionalidade "Gerar por IA", garantindo que a descrição e título sugeridos sejam preenchidos corretamente.
- **Mídia:** Valida a lógica de seleção de imagem de capa (isMain) e impede que vídeos sejam marcados como imagem principal.

### 2. `ProductIntegrationDDT.test.tsx` (Data-Driven Testing)
Utiliza uma matriz de cenários para validar a lógica de negócio de forma exaustiva.
- **Cenários de Integração:** Testa o fluxo "Novo -> Salvar -> Voltar para Lista" usando dados parametrizados.
- **Swap Parent (Troca de Pai):** Valida se, ao trocar a variante principal (pai), o sistema atualiza o preço e o título do produto na listagem corretamente.
- **Consistência de Estado:** Garante que o estado global (mock store) reflita exatamente as mudanças feitas no formulário.

### 3. `ProductIntegrationFlow.test.tsx` e `ProductFlowSimulation.test.tsx`
Simulações de fluxos completos de alta fidelidade.
- **Fluxo Completo:** Simula a jornada `Criar -> Editar -> Adicionar 2ª Variante -> Trocar Pai -> Verificar na Lista`.
- **Estabilidade de Navegação:** Garante que as rotas mudem corretamente após o sucesso das operações.
- **Skeletons e Loading:** Valida que a interface lida corretamente com os estados de carregamento durante a busca de dados.

### 4. `ProductsPage.test.tsx` (Listagem)
- **Exibição Estrita:** Garante que a lista mostre os dados da variante marcada como 'pai', e não dados genéricos do produto raiz.
- **Filtros e Busca:** Valida se a busca por texto e filtros de categoria/estoque disparam as chamadas corretas para a API.
- **Ações Rápidas:** Testa os botões de Ativar/Desativar e Excluir diretamente na tabela.

---

## ⚙️ Backend (Java / Spring Boot)

O backend garante a integridade dos dados e o cumprimento das regras de negócio através de testes de integração de API.

### 1. `ProductControllerTest.java` (Controller Integration)
Valida os endpoints da API de produtos (`/api/products`).
- **`createProduct` (POST):**
    - Valida o processamento de payloads multipart (JSON + Imagens).
    - Garante que o produto seja salvo com as variantes vinculadas e retorne status 201.
- **`updateProduct` (PUT):**
    - Valida a atualização de produtos existentes e suas variantes.
    - Testa o tratamento de erro 404 para IDs inexistentes.
- **`getAllProducts` (GET):**
    - **Busca por Termo:** Valida a busca textual.
    - **Accent Insensitivity:** Garante que buscas como "exu" encontrem "Tridente de Exú" (normalização de acentos).
    - **Filtros:** Testa a filtragem combinada por categoria, marketplace e status de estoque (baixo estoque).
- **`deleteProduct` (DELETE):**
    - Valida a remoção física do produto e integridade operacional.

---

## 🛡️ Qualidade e Cobertura

Todos os testes seguem os padrões definidos no projeto:
- **Linguagem:** Testes escritos em Inglês com descrições em Português no relatório.
- **Padrão DDT:** Uso extensivo de simulação de dados para cobrir casos de borda.
- **Build Guard:** Todos os testes acima foram validados para passar sem erros antes de qualquer push, garantindo 0 regressions.

> [!TIP]
> Para executar os testes localmente:
> - **Dashboard:** `npm test dashboard-admin/src/pages/products`
> - **Backend:** `mvn test -Dtest=ProductControllerTest`
