# Documentação de Validações do Backend

## Visão Geral

Este documento descreve as validações implementadas no backend (Java 21/Spring Boot 3.2.1) que devem ser utilizadas pelo frontend para garantir consistência e segurança na entrada de dados.

---

## Validadores Disponíveis

### 1. CPF (`@ValidCPF`)

Valida CPF brasileiro com verificação de dígitos verificadores.

**Características:**
- Aceita CPF com ou sem máscara (ex: `123.456.789-09` ou `12345678909`)
- Rejeita CPFs sequenciais (ex: `111.111.111-11`)
- Rejeita CPFs com dígitos verificadores inválidos
- Rejeita CPFs com menos ou mais de 11 dígitos

**Exemplo de uso em DTO:**
```java
@NotBlank(message = "{checkout.document.required}")
@ValidCPF(message = "{document.cpf.invalid}")
private String documento;
```

---

### 2. CNPJ (`@ValidCNPJ`)

Valida CNPJ brasileiro com verificação de dígitos verificadores.

**Características:**
- Aceita CNPJ com ou sem máscara (ex: `12.345.678/0001-90` ou `12345678000190`)
- Rejeita CNPJs com dígitos verificadores inválidos
- Rejeita CNPJs com menos ou mais de 14 dígitos

**Exemplo de uso em DTO:**
```java
@NotBlank(message = "{checkout.document.required}")
@ValidCNPJ(message = "{document.cnpj.invalid}")
private String documento;
```

---

### 3. Telefone Brasileiro (`@ValidPhoneBR`)

Valida telefones brasileiros flexíveis.

**Características:**
- Aceita formatos com e sem máscara
- Aceita código do país (+55)
- Funciona para telefones celulares e fixos
- Exemplos válidos:
  - `(11) 99999-9999`
  - `11999999999`
  - `+5511999999999`
  - `(11) 3333-3333`

**Exemplo de uso em DTO:**
```java
@NotBlank(message = "{checkout.phone.required}")
@ValidPhoneBR(message = "{phone.invalid}")
private String telefone;
```

---

### 4. CEP (`@ValidCEP`)

Valida CEP brasileiro.

**Características:**
- Aceita CEP com ou sem máscara (ex: `12345-678` ou `12345678`)
- Valida formato: 8 dígitos numéricos

**Exemplo de uso em DTO:**
```java
@NotBlank(message = "{address.zipCode.required}")
@ValidCEP(message = "{address.zipCode.invalid}")
private String zipCode;
```

---

### 5. Senha (`@ValidPassword`)

Valida complexidade de senha.

**Características:**
- Comprimento mínimo configurável (padrão: 6 caracteres)
- Pode exigir maiúsculas, minúsculas, números e caracteres especiais

**Exemplo de uso em DTO:**
```java
@NotBlank(message = "{password.required}")
@ValidPassword(
    minLength = 6,
    requireUppercase = false,
    requireLowercase = false,
    requireDigit = false,
    requireSpecial = false,
    message = "{password.min.length}"
)
private String password;
```

---

## Validação Dinâmica de Documento

Para casos onde o tipo de documento pode ser CPF ou CNPJ, utilize `@ValidDocumentDynamically`:

```java
@Data
@ValidDocumentDynamically(message = "{checkout.document.invalid}")
public class CheckoutCustomerRequest {
    
    @NotNull(message = "{checkout.documentType.required}")
    private ValidDocument.DocumentType tipoDocumento;
    
    @NotBlank(message = "{checkout.document.required}")
    private String documento;
}
```

---

## Mensagens de Erro

As mensagens de erro estão centralizadas em `messages.properties`:

```properties
# Documentos
document.cpf.invalid=CPF inválido
document.cnpj.invalid=CNPJ inválido

# Endereço
address.street.required=Rua é obrigatória
address.number.required=Número é obrigatório
address.neighborhood.required=Bairro é obrigatório
address.city.required=Cidade é obrigatória
address.state.required=Estado é obrigatório
address.state.size=UF deve ter 2 letras
address.zipcode.required=CEP é obrigatório
address.zipcode.invalid=CEP inválido

# Telefone
phone.invalid=Telefone inválido
phone.required=Telefone é obrigatório

# Checkout
checkout.name.required=Nome é obrigatório
checkout.name.size=O nome deve ter entre {min} e {max} caracteres
checkout.lastname.required=Sobrenome é obrigatório
checkout.lastname.size=O sobrenome deve ter entre {min} e {max} caracteres
checkout.email.required=E-mail é obrigatório
checkout.email.invalid=E-mail inválido
checkout.phone.required=Telefone é obrigatório
checkout.phone.invalid=Telefone inválido
checkout.document.required=Documento é obrigatório
checkout.document.invalid=Documento inválido
checkout.documentType.required=Tipo de documento é obrigatório

# Senha
password.required=Senha é obrigatória
password.min.length=A senha deve ter pelo menos {min} caracteres
```

---

## Como Consumir do Frontend

### Exemplo de erro retornado pelo backend:

```json
{
  "timestamp": "2026-04-07T15:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "errors": [
    {
      "field": "documento",
      "message": "CPF inválido"
    },
    {
      "field": "telefone",
      "message": "Telefone inválido"
    }
  ]
}
```

### Exemplo de tratamento no Frontend (React):

```typescript
try {
  await api.post('/checkout', checkoutData);
} catch (error) {
  if (error.response?.status === 400) {
    const validationErrors = error.response.data.errors;
    const formErrors = {};
    
    validationErrors.forEach(err => {
      formErrors[err.field] = err.message;
    });
    
    setErrors(formErrors);
  }
}
```

---

## DTOs de Checkout com Validações

### CheckoutCustomerRequest

```java
@Data
@ValidDocumentDynamically(message = "{checkout.document.invalid}")
public class CheckoutCustomerRequest {
    @NotBlank(message = "{checkout.name.required}")
    @Size(min = 2, max = 100, message = "{checkout.name.size}")
    private String nome;

    @NotBlank(message = "{checkout.lastname.required}")
    @Size(min = 2, max = 100, message = "{checkout.lastname.size}")
    private String sobrenome;

    @NotBlank(message = "{checkout.email.required}")
    @Email(message = "{checkout.email.invalid}")
    private String email;

    @NotBlank(message = "{checkout.phone.required}")
    @ValidPhoneBR(message = "{checkout.phone.invalid}")
    private String telefone;

    @NotNull(message = "{checkout.documentType.required}")
    private ValidDocument.DocumentType tipoDocumento;

    @NotBlank(message = "{checkout.document.required}")
    private String documento;
}
```

### CheckoutShippingRequest

```java
public record CheckoutShippingRequest(
    @NotBlank(message = "{address.street.required}")
    String street,

    @NotBlank(message = "{address.number.required}")
    String number,

    String complement,

    @NotBlank(message = "{address.neighborhood.required}")
    String neighborhood,

    @NotBlank(message = "{address.city.required}")
    String city,

    @NotBlank(message = "{address.state.required}")
    @Size(min = 2, max = 2, message = "{address.state.size}")
    String state,

    @NotBlank(message = "{address.zipcode.required}")
    @ValidCEP(message = "{address.zipcode.invalid}")
    String zipCode,

    @NotNull(message = "{checkout.shipping.price.required}")
    BigDecimal price,

    @NotBlank(message = "{checkout.shipping.service.required}")
    String serviceId
) {}
```

---

## Executando Testes Unitários

Para executar os testes de validação:

```bash
cd backend
mvn test -Dtest=ValidCPFTest,ValidCNPJTest,ValidPhoneBRTest,ValidCEPTest
```

---

## Critérios de Sucesso

- [x] Todas validações críticas implementadas no backend
- [x] Testes unitários para validadores (CPF, CNPJ, PhoneBR, CEP)
- [ ] 80% de cobertura de testes nos validadores
- [ ] Testes de integração passando
- [ ] Frontend consumindo validações do backend
- [x] Documentação atualizada