# 🛡️ Mega Operação: Refatoração de Nomenclatura & Build Guardian

## 📋 Visão Geral

Esta operação visa garantir que todo o código do projeto siga convenções de nomenclatura rigorosas:
- **Variáveis, parâmetros e campos**: mínimo de 4 caracteres (whitelist: `id`, `sku`, `cep`, `log`, `url`)
- **Métodos**: camelCase com mínimo de 3 caracteres (whitelist: `run`)
- **Classes**: PascalCase

---

## 🧰 Ferramentas de Suporte

### OpenRewrite (Recomendado)
Ferramenta automatizada para refatoração em larga escala de código Java.

**Como usar:**
```bash
# Verificar recipes disponíveis
mvn -U org.openrewrite.maven:rewrite-maven-plugin:run \
  -Drewrite.activeRecipes=org.openrewrite.java.recipes.FindAndReplace
```

**Criar recipe personalizada** (`rewrite.yml`):
```yaml
---
type: specs.openrewrite.org/v1beta/recipe
name: com.atelie.RenameShortVariables
recipeList:
  - org.openrewrite.java.ChangeName:
      oldName: "e"
      newName: "exception"
  - org.openrewrite.java.ChangeName:
      oldName: "i"
      newName: "index"
  - org.openrewrite.java.ChangeName:
      oldName: "p"
      newName: "product"
  - org.openrewrite.java.ChangeName:
      oldName: "c"
      newName: "category"
  - org.openrewrite.java.ChangeName:
      oldName: "u"
      newName: "user"
```

**Executar:**
```bash
mvn -U org.openrewrite.maven:rewrite-maven-plugin:run \
  -Drewrite.activeRecipes=com.atelie.RenameShortVariables
```

**Documentação:** https://docs.openrewrite.org/

---

## 📋 Checklist de Execução

### 🏗️ Fase 1: Ajuste de Governança (PMD & Checkstyle)
- [x] Atualizar `pmd.xml` para exigir 4+ caracteres com whitelist estrita (`id`, `sku`, `cep`, `log`, `url`, `cpf`).
- [x] Atualizar `pmd.xml` para ignorar constantes de enum (UPPER_CASE).
- [x] Atualizar `checkstyle.xml` para sincronizar as regras de nomenclatura.

---

### 🧹 Fase 2: Preparação & Mapeamento

#### 2.1 Executar PMD para mapear violações
```bash
cd /home/imdias/workspace/AtelieFilhosDeAruanda-/backend
mvn pmd:pmd pmd:check 2>&1 | tee pmd-report.txt
```
- [x] Executar comando acima
- [x] Analisar relatório `target/pmd.xml` ou `pmd-report.txt`
- [x] Extrair lista completa de violações por categoria:
  - [x] Variáveis locais (1-3 letras)
  - [x] Parâmetros de método (1-3 letras)
  - [x] Campos de classe (1-3 letras)
  - [x] Variáveis em lambdas (ex: `p ->`)
  - [x] Variáveis em try-catch (ex: `e`)
  - [x] Variáveis em loops (ex: `i`, `j`, `k`)

#### 2.2 Criar plano de renomeação
Criar arquivo `refactoring-plan.md` com:
- Arquivo origem → linha → variável atual → variável sugerida
- Priorização por impacto (número de ocorrências)

- [x] Criar `refactoring-plan.md`

---

### 🧹 Fase 3: Refatoração por Categoria

#### 3.1 Lambda Expressions
- [ ] Renomear `p ->` para `product ->` (ou contexto apropriado)
- [ ] Renomear `c ->` para `category ->`, `customer ->` ou `cart ->`
- [ ] Renomear `o ->` para `order ->` ou `object ->`
- [ ] Renomear `u ->` para `user ->` ou `url ->`
- [ ] Renomear `i ->` para `item ->` ou `index ->`
- [ ] Renomear `m ->` para `mapper ->` ou `message ->`
- [ ] Renomear outras lambdas conforme contexto

#### 3.2 Try-Catch Blocks
- [ ] Renomear `e` para `exception` em todos os catch blocks
- [ ] Renomear `ex` para `exception` (se houver)
- [ ] Verificar se há múltiplos catch blocks (não pode repetir nomes)

#### 3.3 Loops e Iteradores
- [ ] Renomear `i` para `index` (loops numéricos) ou `item` (foreach)
- [ ] Renomear `j` para `innerIndex` ou `secondaryIndex`
- [ ] Renomear `k` para `thirdIndex` ou contexto específico
- [ ] Renomear `it` para `iterator` ou `item`
- [ ] Renomear `iter` para `iterator`

#### 3.4 Variáveis Locais Curtas
- [ ] Renomear `dto` para `dataTransferObject` ou `[Tipo]Dto`
- [ ] Renomear `req` para `request`
- [ ] Renomear `res` para `response`
- [ ] Renomear `resp` para `response`
- [ ] Renomear `ctx` para `context`
- [ ] Renomear `cfg` para `configuration`
- [ ] Renomear `msg` para `message`
- [ ] Renomear `err` para `error`
- [ ] Renomear `val` para `value`
- [ ] Renomear `num` para `number` ou `[tipo]Count`
- [ ] Renomear `str` para `string` ou `[contexto]String`
- [ ] Renomear `obj` para `object` ou `[Tipo]Object`
- [ ] Renomear `key` → **manter** se fizer sentido (4 caracteres = whitelist borderline)
- [ ] Renomear `map` → **manter** se fizer sentido

#### 3.5 Parâmetros de Método
- [ ] Renomear `id` → **manter** (whitelist permitida)
- [ ] Renomear `sku` → **manter** (whitelist permitida)
- [ ] Renomear `dto` para `requestDto`, `responseDto`, etc.
- [ ] Renomear `req` para `request`
- [ ] Renomear `dto` para `[Entidade]Dto`

#### 3.6 Campos de Classe (Fields)
- [ ] Verificar constantes: `log` → `LOG` se for static final
- [ ] Verificar `logger` → **manter** ou `LOGGER` se for static final
- [ ] Verificar `mapper` → **manter** se estiver na whitelist
- [ ] Renomear campos com 1-3 letras para nomes descritivos

#### 3.7 Específicos de E-commerce
- [ ] Renomear `prod` para `product`
- [ ] Renomear `cat` para `category`
- [ ] Renomear `cust` para `customer`
- [ ] Renomear `ord` para `order`
- [ ] Renomear `pay` para `payment`
- [ ] Renomear `ship` para `shipping`
- [ ] Renomear `addr` para `address`
- [ ] Renomear `zip` → **manter** se referir a CEP (whitelist borderline)

---

### 🧹 Fase 4: Validação Pós-Refatoração

#### 4.1 Verificação de Compilação
```bash
mvn clean compile
```
- [ ] Executar e garantir zero erros de compilação

#### 4.2 Verificação PMD
```bash
mvn pmd:check
```
- [ ] Executar e garantir zero violações de nomenclatura

#### 4.3 Verificação Checkstyle
```bash
mvn checkstyle:check
```
- [ ] Executar e garantir zero violações de nomenclatura

#### 4.4 Verificação com pre-push.sh
```bash
./pre-push.sh
```
- [ ] Executar script de pré-push
- [ ] Garantir 100% de aprovação
- [ ] Zero erros
- [ ] Zero warnings

---

### 🚀 Fase 5: Documentação & Sincronização

- [ ] Atualizar `CHANGELOG.md` se existir
- [ ] Verificar se há documentação de API (Swagger/OpenAPI) que precisa de ajuste
- [ ] Verificar se há documentação técnica interna que menciona variáveis renomeadas
- [ ] Comitar alterações com mensagem descritiva:
  ```
  refactor: standardiza nomenclatura de variáveis (4+ caracteres)
  
  - Renomeia variáveis curtas (1-3 letras) para nomes descritivos
  - Mantém whitelist: id, sku, cep, log, url
  - Aplica padrões: lambdas, try-catch, loops, locais, parâmetros
  - Alinha com PMD e Checkstyle rules
  ```

---

## 📝 Notas de Implementação

### Convenções de Renomeação Sugeridas

| Padrão Original | Sugestão de Renomeação | Contexto |
|-----------------|----------------------|----------|
| `p` | `product` | Produto |
| `c` | `category`, `customer` | Categoria ou Cliente |
| `u` | `user` | Usuário |
| `o` | `order` | Pedido |
| `e` | `exception` | Exceção em catch |
| `i` | `index` | Índice de loop |
| `i` | `item` | Item em foreach |
| `d` | `dto` | Quando for DTO |
| `m` | `mapper` | Mapper/Mapeador |
| `r` | `result` | Resultado |
| `v` | `value` | Valor |
| `k` | `key` | Chave (4 chars = manter) |
| `t` | `type`, `target` | Tipo ou Alvo |

### Dicas de Execução

1. **Use IntelliJ IDEA**: Refactor > Rename (Shift+F6) renomeia automaticamente todas as referências
2. **Comite por categoria**: Faça commits separados para lambdas, try-catch, etc.
3. **Teste incremental**: Compile após cada arquivo ou categoria
4. **Verifique imports**: Renomeação pode afetar imports estáticos
5. **Cuidado com reflection**: Verifique se há uso de reflection que depende de nomes

### Comandos Úteis

```bash
# Buscar variáveis curtas (1-3 letras) em Java
grep -rE '\b[a-z]{1,3}\b' --include="*.java" src/

# Buscar lambdas com parâmetro curto
grep -rE '\([a-z]{1,3}\s*->' --include="*.java" src/

# Buscar catch com e ou ex
grep -rE 'catch\s*\(\s*[A-Za-z]+\s+[a-z]{1,3}\s*\)' --include="*.java" src/
```
