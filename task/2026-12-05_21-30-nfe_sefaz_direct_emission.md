# Emissão de NF-e direto na Sefaz (MEI, certificado A1)

**Data de Criação:** 2026-12-05 21:30
**Agente:** Claude Code (Opus 5.5)
**Branch / worktree:** `nfe-sefaz` em `../atelie-nfe-sefaz`

## Objetivo (resumo de negócio)
Substituir o módulo fiscal "esqueleto" (Bling/Tiny/eNotas nunca implementados) por emissão real de
NF-e modelo 55 direto no webservice da Sefaz-SP, usando o certificado e-CNPJ A1 da loja (MEI).

- O admin configura tudo numa tela única, mobile-first ("Nota Fiscal").
- O admin liga/desliga a **emissão automática** (no pagamento aprovado). Desligada = emissão manual.
- O admin emite manualmente a partir de um **pedido** ou de uma **venda manual**; um formulário mostra
  o que já se sabe e pede só os dados obrigatórios faltantes.
- O admin baixa DANFE (PDF) e XML, cancela (com motivo) e reenvia notas rejeitadas.

## Fontes oficiais usadas (baixadas do portal SVRS — dfe-portal.svrs.rs.gov.br/Nfe/Documentos)
- MOC 7.00 Anexo I (leiaute e regras de validação NF-e/NFC-e).
- NT 2024.001 — CRT=4 (MEI): CSOSN aceitos na NF-e = 102, 300, 400, 900; venda com CSOSN 102 só CFOP
  5102 (interna) / 6102 (interestadual) (regras N12a-80, N12a-90); `orig` não obrigatório p/ CRT 4 (N11-10).
- NT 2026.005 — MEI (CRT=4) **não deve** informar o grupo IBSCBS.
- NT 2025.002 v1.60 — IBS/CBS para CRT 1/2/4 só a partir de 2027 (NT futura).
- NT 2023.002 v1.02 — autorização **somente síncrona** (indSinc=1) — rejeição 129 caso contrário.
- Biblioteca `com.github.wmixvideo:nfe:5.1.14` (Apache-2.0): README oficial — `NFeConfig`, `WSFacade.enviaLote`
  (síncrono), `NFNotaProcessada`, `geraDanfe`, `cancelaNota`, `DFCadeiaCertificados`. `NFRegimeTributario.MEI("4")`.

## Decisões técnicas
1. **Contratos existentes preservados** (testes são fonte da verdade, nenhum teste alterado):
   `InvoiceService(FiscalProviderFactory)`, `emitInvoiceForOrder(UUID)` nunca lança, alerta
   `INVOICE_EMISSION_FAILED`, `FiscalProvider`, `FiscalProviderFactory.getActiveProvider()`.
   A fábrica passa a devolver o provedor Sefaz **somente se** emissão automática ligada e configuração pronta.
2. O provedor Sefaz só **agenda** a emissão para depois do commit da transação do pagamento (assíncrono):
   falha/lentidão da Sefaz nunca desfaz a aprovação do pagamento.
3. Estratégias Bling/Tiny/eNotas (stubs, sem testes) removidas. CRUD legado `/api/fiscal-integrations`
   mantido intocado (coberto por testes) mas não usado na emissão.
4. Certificado .pfx + senha: validados em memória (PKCS12) e gravados **criptografados** (`EncryptionUtility`,
   padrão `AiConfigService`) no banco; nunca em disco; resposta expõe só titular/validade/configurado.
5. DANFE gerado sob demanda a partir do XML autorizado guardado no banco (sem arquivo em disco).
6. Numeração: reserva com lock pessimista na linha de configuração; nota rejeitada reenviada reaproveita o
   mesmo número.
7. Código IBGE do município obtido pelo CEP (ViaCEP) quando ausente.
8. NCM informado no formulário é lembrado na variante (`product_variants.ncm`) para próximas emissões.

## Arquivos (principais)
- Migration `V21__fiscal_nfe_sefaz.sql`: `fiscal_settings`, `fiscal_invoices`, `product_variants.ncm`.
- Domain `domain/fiscal/model/*` (settings, invoice, draft, validator), gateways e porta `SefazGateway`.
- Infra: `infrastructure/persistence/fiscal/*` (entities/adapters), `infrastructure/fiscal/sefaz/*` (wmix),
  `infrastructure/fiscal/cep/ViaCepCityCodeLookup`.
- Application: `FiscalSettingsService`, `InvoiceDraftService`, `InvoiceEmissionService`, `SefazFiscalProvider`,
  `FiscalProviderFactory` (reescrita), `SefazFiscalProvider` + `AutomaticInvoiceJob` (agenda após o commit).
- API: `api/admin/AdminFiscalController` (`/api/admin/fiscal/**`, ADMIN) + DTOs em `application/dto/fiscal`.
- Dashboard: página `/settings/nota-fiscal`, `InvoiceEmissionModal`, lista de notas, botões no pedido e na
  venda manual, `services/FiscalService.ts`, `types/fiscal.ts`.
- Docs: `docs/spec/fiscal-invoice.md`, `docs/MASTER_INDEX.md`, `docs/MEMORIA.md`.

## Critérios de aceitação
- [x] Pagamento aprovado continua aprovado mesmo com Sefaz fora / dados faltando.
- [x] Automática desligada → nenhuma tentativa de emissão no pagamento.
- [x] Rascunho a partir de pedido e venda manual lista corretamente os campos faltantes.
- [x] NF-e montada para MEI com CRT 4, CSOSN 102, CFOP 5102/6102, sem grupo IBSCBS, autorização síncrona.
- [x] Uma só NF autorizada por pedido/venda.
- [x] Certificado inválido/senha errada/CNPJ diferente do emitente → erro claro.
- [x] Typecheck + lint zerados; layout mobile-first (coluna única, alvos de 44px).
- [ ] Conferência visual em 320px no navegador — pendente.
- [x] `mvn clean compile` + testes impactados + arch tests verdes.
- [ ] Teste real em **homologação** com o certificado do usuário (manual, fora do CI) — pendente do usuário.

## Status
- [x] Implementado na branch `nfe-sefaz` (worktree `../atelie-nfe-sefaz`), aguardando autorização para merge na `dev`
- [ ] Teste real em homologação com o certificado da loja (usuário)
