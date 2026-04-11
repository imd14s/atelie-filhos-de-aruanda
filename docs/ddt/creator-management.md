# 🧪 DDT - Gestão de Criadores (Admin)

Este documento define os cenários de teste e a massa de dados (Golden Data) para as funcionalidades de gestão administrativa de criadores.

## 1. Cenários de Backend (API de Administração)

### 1.1 Criação de Criador Atomizada
**Endpoint:** `POST /api/admin/creators`
**Objetivo:** Criar um `User` (Customer) e um `Creator` aprovado em uma única transação.

| Caso | Input (Payload) | Resultado Esperado | Validação |
|------|-----------------|--------------------|-----------|
| Sucesso (CPF) | Nome, Email, CPF, Dados Bancários, Taxa, Código | 201 Created | Creator e User com IDs vinculados, Status APPROVED |
| Sucesso (CNPJ) | Nome, Email, CNPJ, Dados Bancários, Taxa, Código | 201 Created | DocumentType = CNPJ no User |
| Falha: Cupom Duplicado | Código já existente | 400 Bad Request | Mensagem indicando código em uso |
| Falha: Email Duplicado | Email de usuário já existente | 400 Bad Request | Erro de restrição de unicidade |
| Falha: CPF Inválido | Formato incorreto de CPF | 400 Bad Request | Validação via `ValidCPFValidator` |

### 1.2 Edição de Dados Bancários e Documentos
**Endpoint:** `PATCH /api/admin/creators/{id}`

| Caso | Input (Payload) | Resultado Esperado | Validação |
|------|-----------------|--------------------|-----------|
| Sucesso: Alterar Banco | `bankCode = "001"`, `bankAccount = "123"` | 200 OK | Dados atualizados no banco e no DTO de resposta |
| Sucesso: Alterar Taxa | `commissionRate = 12.5` | 200 OK | Nova taxa aplicada a cálculos futuros |
| Falha: Taxa Abusiva | `commissionRate = 100` | 400 Bad Request | Restrição `chk_commission_rate` (máx 50%) |

### 1.3 Consulta Detalhada
**Endpoint:** `GET /api/admin/creators/{id}`

| Caso | Resultado Esperado | Validação |
|------|--------------------|-----------|
| Sucesso: Dados Sensíveis | DTO com CPF, Banco, Agência, Conta | Conferir se campos não estão nulos |
| Sucesso: Histórico | `appliedAt`, `approvedAt` preenchidos | Datas coerentes com a criação |

## 2. Cenários de Frontend (Dashboard Admin)

### 2.1 Formulário de Novo Criador
- **Input**: Preencher todos os campos (Nome, Email, CPF, Banco, Código).
- **Ação**: Clicar em "Criar".
- **Expectativa**: Feedback de sucesso, modal fecha, lista atualiza com o novo criador.

### 2.2 Página de Detalhes (Modo Edição)
- **Ação**: Clicar no botão de editar seção bancária.
- **Expectativa**: Campos tornam-se inputs, botão "Salvar" aparece.
- **Ação**: Alterar Chave Pix e Salvar.
- **Expectativa**: Toast de sucesso, valores persistem após recarregar.

## 3. Dados de Teste (Golden Data)

```json
{
  "create_creator_success": {
    "name": "João Criador",
    "email": "joao.creator@test.com",
    "document": "12345678909",
    "documentType": "CPF",
    "code": "JOAO_TESTE",
    "commissionRate": 15.0,
    "bankCode": "001",
    "bankAgency": "1234",
    "bankAccount": "56789-0",
    "bankAccountType": "CHECKING",
    "pixKey": "joao.creator@test.com"
  }
}
```
