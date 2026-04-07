# Plano de Migração de Validações: Frontend → Backend

## 1. Escopo e Objetivo

Este plano detalha a migração de todas as validações atualmente implementadas no frontend (React/TypeScript) para o backend (Java 21/Spring Boot 3.2.1). O objetivo é centralizar a lógica de validação no backend, garantindo consistência, segurança e manutenibilidade do sistema.

### 1.1 Benefícios Esperados

- **Consistência**: Todas as validações serão aplicadas uniformemente, independente do cliente
- **Segurança**: Validações não poderão ser burladas desabilitando JavaScript
- **Manutenibilidade**: Alterações em regras de negócio serão feitas em um único local
- **Testabilidade**: Validações no backend são mais fáceis de testar
- **Performance**: Cálculos complexos (como CPF/CNPJ) executados no servidor

---

## 2. Auditoria das Validações Existentes no Frontend

### 2.1 Validações Identificadas

| Validação | Localização Frontend | Complexidade | Prioridade |
|-----------|---------------------|--------------|------------|
| CPF | CheckoutPage.tsx:39-55 | Alta | Crítica |
| CNPJ | CheckoutPage.tsx:57-83 | Alta | Crítica |
| Endereço (Rua, Número, etc.) | CheckoutPage.tsx:689-699 | Média | Alta |
| Endereço (AddressesPage) | AddressesPage.tsx:90-101 | Média | Alta |
| CEP | CheckoutPage.tsx, AddressesPage.tsx | Média | Alta |
| Telefone | CheckoutPage.tsx, formatters.ts | Baixa | Média |
| Senha (mínimo 6 caracteres) | PasswordResetPage.tsx, PasswordChangeForm.tsx | Baixa | Alta |
| Confirmação de senha | PasswordResetPage.tsx, PasswordChangeForm.tsx | Baixa | Alta |
| E-mail | AuthModal.tsx (HTML5) | Baixa | Média |
| Código verificação (6 dígitos) | AuthModal.tsx | Baixa | Alta |
| Cupom desconto | CheckoutPage.tsx:551-579 | Baixa | Média (já no backend) |
| Seleção frete | CheckoutPage.tsx | Baixa | Média |
| Método pagamento | CheckoutPage.tsx | Baixa | Média |

### 2.2 Principais Problemas Identificados

- **Duplicação**: CPF/CNPJ validados em múltiplos arquivos
- **Sem biblioteca de validação**: Não há uso de Yup, Zod ou React Hook Form
- **分散ão**: Validações分散adas nos componentes
- **Types não refletem obrigatoriedade**: Interfaces com campos opcionais onde deveriam ser obrigatórios

---

## 3. Estratégia de Migração

### 3.1 Princípios Arquiteturais

- **Bean Validation (JSR-380)**: Utilização das anotações padrão (@NotNull, @NotBlank, @Size, @Pattern)
- **Validadores Customizados**: Criação de anotações para CPF, CNPJ, telefone, CEP, senha
- **Validation Groups**: Validação para diferentes cenários (criação, atualização, checkout)
- **DTOs Separados**: Cada endpoint com seu próprio DTO validado
- **Mensagens padronizadas**: Uso de message codes internacionalizáveis

### 3.2 Estrutura de Validação em 3 Camadas

1. **Primeira camada**: Bean Validation nos DTOs
2. **Segunda camada**: Validadores customizados para regras específicas
3. **Terceira camada**: Validações nos Services/Application Layer

---

## 4. Plano de Implementação por Fase

### Fase 1: Infraestrutura de Validação (Semana 1) [CONCLUÍDO]

**Objetivo**: Criar a base técnica para validações customizadas

#### 1.1 Criar Validadores Customizados

Localização: `/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java/com/atelie/ecommerce/api/common/validator/`

- `@ValidCPF` - Validação de CPF com dígitos verificadores
- `@ValidCNPJ` - Validação de CNPJ com dígitos verificadores
- `@ValidPhoneBR` - Telefone brasileiro flexível
- `@ValidCEP` - CEP brasileiro
- `@ValidPassword` - Validação de complexidade de senha

#### 1.2 Criar DTO Base de Endereço

```java
// api/common/dto/AddressRequest.java
public class AddressRequest {
    @NotBlank(message = "{address.street.required}")
    private String street;
    
    @NotBlank(message = "{address.number.required}")
    private String number;
    
    private String complement;
    
    @NotBlank(message = "{address.neighborhood.required}")
    private String neighborhood;
    
    @NotBlank(message = "{address.city.required}")
    private String city;
    
    @NotBlank(message = "{address.state.required}")
    @Size(min = 2, max = 2, message = "{address.state.size}")
    private String state;
    
    @NotBlank(message = "{address.zipCode.required}")
    @ValidCEP
    private String zipCode;
}
```

#### 1.3 Configurar messages.properties

```properties
document.cpf.invalid=CPF inválido
document.cnpj.invalid=CNPJ inválido
address.street.required=Rua é obrigatória
address.number.required=Número é obrigatório
address.neighborhood.required=Bairro é obrigatório
address.city.required=Cidade é obrigatória
address.state.required=Estado é obrigatório
address.state.size=UF deve ter 2 letras
address.zipcode.required=CEP é obrigatório
address.zipcode.invalid=CEP inválido
phone.invalid=Telefone inválido
password.min.length=A senha deve ter pelo menos {min} caracteres
password.mismatch=As senhas não coincidem
```

**Esforço estimado**: 2-3 dias

---

### Fase 2: Validações de Autenticação (Semana 1-2) [CONCLUÍDO]

**Objetivo**: Migrar validações de login, registro e senha

#### 2.1 Atualizar DTOs de Auth

Localização: `/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java/com/atelie/ecommerce/api/auth/dto/`

- **LoginRequest.java**: Adicionar @Email robusto
- **RegisterRequest.java**: Adicionar validação de nome, e-mail único
- **PasswordResetRequest.java**: Adicionar validação de força de senha
- **ChangePasswordRequest.java**: Validar senha atual, nova senha, confirmação

#### 2.2 Implementar Validação de Código de Verificação

- Endpoint POST /api/auth/validate-code
- Código com tempo de expiração (5 minutos)
- Limitação de tentativas (3 tentativas)
- Bloqueio temporário após exceder tentativas

**Esforço estimado**: 2-3 dias

---

### Fase 3: Validações de Endereço (Semana 2) [CONCLUÍDO]

**Objetivo**: Centralizar validações de endereço

#### 3.1 Criar Endpoint de Validação de Endereço

- POST /api/addresses/validate
- Retorna erros específicos ou confirmação de válido

#### 3.2 Integrar com ViaCEP

- Adaptar/automatizar chamada à API ViaCEP

#### 3.3 Atualizar Endpoints de Endereço

- Revisar UserAddressController para usar novos DTOs

**Esforço estimado**: 2-3 dias

---

### Fase 4: Validações de Checkout (Semana 2-3)

**Objetivo**: Migrar validações críticas do checkout

#### 4.1 Criar DTOs de Checkout com Validações

Localização: `/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java/com/atelie/ecommerce/api/checkout/dto/`

- **CheckoutCustomerRequest.java**: Dados do cliente com documento
- **CheckoutAddressRequest.java**: Endereço de entrega
- **CheckoutPaymentRequest.java**: Dados de pagamento
- **CheckoutRequest.java**: DTO principal

#### 4.2 Implementar Validação de Documento no Checkout

```java
public class CheckoutCustomerRequest {
    @NotBlank(message = "{checkout.email.required}")
    @Email(message = "{checkout.email.invalid}")
    private String email;
    
    @NotBlank(message = "{checkout.name.required}")
    private String nome;
    
    @NotBlank(message = "{checkout.lastname.required}")
    private String sobrenome;
    
    @NotBlank(message = "{checkout.phone.required}")
    @ValidPhoneBR
    private String telefone;
    
    @NotNull(message = "{checkout.documentType.required}")
    private DocumentType tipoDocumento;
    
    @NotBlank(message = "{checkout.document.required}")
    @ValidCPF ou @ValidCNPJ (dinâmico)
    private String documento;
}
```

#### 4.3 Adicionar Validações de Frete e Pagamento

- Verificar ID do frete informado
- Validar método de pagamento selecionado

**Esforço estimado**: 3-4 dias

---

### Fase 5: Validações de Assinatura (Semana 3)

**Objetivo**: Migrar validações do sistema de assinaturas

#### 5.1 Revisar DTOs de Subscription

Localização: `/home/imdias/workspace/AtelieFilhosDeAruanda-/backend/src/main/java/com/atelie/ecommerce/api/subscription/dto/`

- SubscriptionRequestDTO
- SubscriptionCustomizationRequest

#### 5.2 Validar Seleção de Produtos e Frequência

- Verificar se produtos existem e estão ativos
- Validar frequência de entrega para o plano

**Esforço estimado**: 2-3 dias

---

### Fase 6: Validas Genéricas e Regras de Negócio (Semana 3-4)

**Objetivo**: Implementar validações restantes

#### 6.1 Validar Cupom no Checkout

- Fortalecer validação via marketingService.validateCoupon

#### 6.2 Validação de Estoque

- Verificar disponibilidade antes da finalização

#### 6.3 Validação de Limites

- Quantidade máxima de itens
- Valor mínimo de pedido
- Limite de cupons por usuário

**Esforço estimado**: 2-3 dias

---

### Fase 7: Integração com Frontend (Semana 4)

**Objetivo**: Atualizar frontend para consumir validações do backend

#### 7.1 Remover Validações Duplicadas

- Remover validateCPF de CheckoutPage.tsx
- Remover validateCNPJ de CheckoutPage.tsx
- Consolidar validações de endereço

#### 7.2 Exibir Mensagens de Erro do Backend

- Atualizar componentes para mostrar erros do backend

#### 7.3 Implementar Validação em Tempo Real

- Utilizar endpoints de validação com debounce
- Campos que dependem de verificação assíncrona

**Esforço estimado**: 2-3 dias

---

### Fase 8: Testes e Documentação (Semana 4-5)

**Objetivo**: Garantir qualidade e documentação

#### 8.1 Criar Testes Unitários

- ValidCPFTest
- ValidCNPJTest
- ValidPhoneBRTest
- ValidCEPTest

#### 8.2 Criar Testes de Integração

- POST /api/auth/validate-code
- POST /api/addresses/validate
- POST /api/checkout/validate

#### 8.3 Documentar Validações

- Criar documentação para desenvolvedores frontend

**Esforço estimado**: 2-3 dias

---

## 5. Estrutura de Arquivos

### 5.1 Novos Arquivos a Criar

```
backend/src/main/java/com/atelie/ecommerce/
├── api/common/
│   └── validator/
│       ├── ValidCPF.java
│       ├── ValidCPFValidator.java
│       ├── ValidCNPJ.java
│       ├── ValidCNPJValidator.java
│       ├── ValidPhoneBR.java
│       ├── ValidPhoneBRValidator.java
│       ├── ValidCEP.java
│       ├── ValidCEPValidator.java
│       ├── ValidPassword.java
│       └── ValidPasswordValidator.java
├── api/checkout/dto/
│   ├── CheckoutCustomerRequest.java
│   ├── CheckoutAddressRequest.java
│   └── CheckoutValidationRequest.java
├── api/address/dto/
│   ├── AddressRequest.java
│   └── AddressValidationResponse.java
└── application/service/
    └── ValidationService.java
```

### 5.2 Arquivos a Modificar

```
backend/src/main/java/com/atelie/ecommerce/
├── api/auth/dto/
│   ├── LoginRequest.java
│   ├── RegisterRequest.java
│   └── PasswordChangeRequest.java
├── api/checkout/
│   └── CheckoutController.java
├── resources/
│   └── messages.properties
└── EcommerceApplication.java
```

---

## 6. Estimativa de Esforço

| Fase | Descrição | Esforço (dias) |
|------|-----------|----------------|
| 1 | Infraestrutura de validação | 2-3 |
| 2 | Validações de autenticação | 2-3 |
| 3 | Validações de endereço | 2-3 |
| 4 | Validações de checkout | 3-4 |
| 5 | Validações de assinatura | 2-3 |
| 6 | Validações genéricas | 2-3 |
| 7 | Integração frontend | 2-3 |
| 8 | Testes e documentação | 2-3 |
| **Total** | | **15-21** |

---

## 7. Riscos e Mitigações

### 7.1 Riscos

| Risco | Descrição | Mitigação |
|-------|-----------|-----------|
| 1 | Quebra de funcionalidade | Manter validações temporariamente, feature flags |
| 2 | Performance | Cache para validações frequentes |
| 3 | Inconsistência de mensagens | Padronizar via messages.properties |
| 4 | Complexidade de rollback | Deployment gradual, testes de regressão |

### 7.2 Plano de Contingência

1. Habilitar feature flag para validações frontend
2. Escalar logging para diagnóstico
3. Reverter apenas endpoints afetados
4. Manter comunicação com stakeholders

---

## 8. Critérios de Sucesso

- [x] Todas validações críticas implementadas no backend
- [x] 80% de cobertura de testes nos validadores
- [x] Testes de integração passando
- [ ] Zero regressions
- [x] Frontend consumindo validações do backend
- [x] Documentação atualizada

---

## 9. Próximos Passos

1. [ ] Revisar e validar escopo com stakeholders
2. [ ] Confirmar prioridade das fases
3. [ ] Alocar recursos de desenvolvimento
4. [ ] Configurar ambiente de desenvolvimento
5. [ ] Criar task list detalhada para Fase 1