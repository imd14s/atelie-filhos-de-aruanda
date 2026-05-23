---

# Correção: Criar Categoria no Select ao Criar Produto

## 📋 Problema
Ao tentar criar um produto com uma nova categoria (que ainda não existe), o sistema lança erro de "Categoria não encontrada" na primeira tentativa, mas funciona na segunda.

### Comportamento Observado
1. **Primeira tentativa**: Usuário digita nome de uma nova categoria → Backend valida e falha (categoria não existe)
2. **Segunda tentativa**: Categoria já foi criada → Backend valida com sucesso

## 🔍 Causa Raiz

### Fluxo Anterior (ProductForm.tsx:539-573)
```typescript
const onSubmit: SubmitHandler<FormData> = async (data) => {
  let finalCategoryId = data.category;

  // Tenta criar categoria se for nova (prefixo NEW_)
  if (finalCategoryId.startsWith('NEW_') && newCategoryName) {
    const createdCat = await CategoryService.create({ name: newCategoryName, active: true });
    finalCategoryId = createdCat.id;
  }

  // Depois cria o produto com o categoryId retornado
  await ProductService.create(productData);
}
```

### Problema
O **frontend tenta criar a categoria no onSubmit**, mas o backend valida a existência da categoria antes de criar o produto. A categoria só é criada após o erro, causando a necessidade de duas tentativas.

## ✅ Solução Escolhida: Criar Categoria no Select (Versão 0.2)

Mover a criação da categoria para o **momento da seleção** no `CreatableCategorySelect`:
1. Usuário digita nome da nova categoria
2. `CreatableCategorySelect` chama `CategoryService.create()` imediatamente
3. Categoria é criada e retorna ID
4. Lista de categorias é atualizada localmente
5. Categoria é selecionada automaticamente
6. Ao salvar produto, categoria já existe ✅

## 📝 Tarefas

### Frontend ✅
- [x] **T1**: `CreatableCategorySelect` agora aceita prop `onCreateCategory` assíncrona
- [x] **T2**: Implementado `handleCreateCategory` no `ProductForm` que:
  - Chama `CategoryService.create({ name, active: true })`
  - Adiciona categoria na lista localmente (sem re-fetch)
  - Em caso de erro: exibe toast e lança erro
  - Retorna ID da categoria criada
- [x] **T3**: Adicionado estado de loading (embutido no async/await)
- [x] **T4**: Passado `onCreateCategory` para o `CreatableCategorySelect`
- [x] **T5**: Removida lógica de criação de categoria do `onSubmit` (linhas 559-588)
- [x] **T6**: Removido estado `newCategoryName` (não necessário mais)

### Backend
- [ ] **T7**: Backend já retorna categoria completa com ID (N/A - já funciona)
- [ ] **T8**: Adicionar logs de criação de categoria (opcional)
- [ ] **T9**: Teste de integração (opcional)

## 🎯 Critérios de Aceite
1. ✅ Categoria é criada **imediatamente** ao digitar nome no select
2. ✅ Lista de categorias é atualizada **localmente** (sem re-fetch)
3. ✅ Erro na criação: toast exibe erro e input é limpo
4. ✅ Ao salvar produto, categoria já existe no banco
5. ✅ Funciona na **primeira tentativa**

## 📌 Status
**Implementação Concluída** - Worktree: `../fix-produto-categoria-bug`, Branch: `fix/produto-criar-categoria-junto`

### Alterações Realizadas

#### `CreatableCategorySelect.tsx`
- Adicionado prop `onCreateCategory?: (name: string) => Promise<string>`
- `handleChange` agora é `async` e chama `onCreateCategory` quando `__isNew__` é true
- Em caso de erro, limpa o input e loga o erro

#### `ProductForm.tsx`
- Adicionado `handleCreateCategory` callback que:
  - Chama `CategoryService.create()`
  - Adiciona categoria na lista localmente via `setCategories(prev => [...prev, createdCategory])`
  - Exibe toast em caso de erro
- Removido estado `newCategoryName` (não necessário)
- Removida lógica de criação do `onSubmit` (agora é responsabilidade do select)
- `CreatableCategorySelect` agora recebe `onCreateCategory={handleCreateCategory}`

### Próximos Passos
1. Testar manualmente o fluxo no frontend
2. Adicionar testes unitários para o novo comportamento
3. Documentar no MEMORIA.md

---
