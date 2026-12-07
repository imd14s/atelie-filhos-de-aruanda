# 🧾 Fiscal & Invoice — NF-e direto na Sefaz

> Atualizado em 2026-12-05 (task `task/2026-12-05_21-30-nfe_sefaz_direct_emission.md`).
> Substitui a versão anterior, que descrevia provedores (Bling/Tiny/eNotas), validação de
> documentos e telas que nunca existiram (ver auditoria em `docs/MEMORIA.md`).

## Visão geral e objetivo de negócio

A loja (empresa **MEI**, com **e-CNPJ A1**) emite **NF-e modelo 55, layout 4.00** diretamente no
web service da Sefaz autorizadora, sem intermediário pago. O admin:

- configura uma única vez padrões, numeração, ambiente e certificado digital (o **emitente** vem do
  cadastro único em **Configurações › Empresa**, ver `company-profile.md`);
- escolhe entre **emissão automática** (no pagamento aprovado) ou **manual** (botão no pedido);
- emite também a partir de uma **venda manual** do Financeiro;
- preenche num formulário **somente os dados obrigatórios que faltam**;
- abre o DANFE, baixa o XML, cancela e reenvia notas rejeitadas.

Fora de escopo: NFC-e (modelo 65), carta de correção, inutilização, contingência offline,
nota de devolução e emissão em lote.

## Fontes oficiais (base das regras)

Baixadas do Portal SVRS (`dfe-portal.svrs.rs.gov.br`, espelho oficial do Portal Nacional, que
falha na verificação TLS):

| Documento | Regra aplicada |
|---|---|
| MOC 7.00 – Anexo I (leiaute NF-e 4.00) | Campos e tamanhos (emitente, destinatário, itens, totais, transporte, pagamento) |
| NT 2024.001 | CRT **4 = MEI**; CSOSN permitidos 102/300/400/900; venda = **CSOSN 102**; regra NA01-20 dispensa o grupo ICMSUFDest para MEI |
| NT 2026.005 / NT 2025.002 | MEI **não** envia o grupo IBSCBS (IBS/CBS para CRT 1, 2 e 4 só a partir de 2027) |
| NT 2023.002 | Autorização **síncrona** (`indSinc=1`) |
| MOC — homologação | Nome do destinatário obrigatório: `NF-E EMITIDA EM AMBIENTE DE HOMOLOGACAO - SEM VALOR FISCAL` |
| MOC — pagamento (YA02) | tPag 01 dinheiro, 03 crédito, 04 débito, 15 boleto, 17 PIX, 99 outros (com `xPag`) |

Biblioteca: `com.github.wmixvideo:nfe` 5.1.14 (Apache-2.0) — montagem, assinatura, transmissão,
cancelamento e DANFE.

## Regras de negócio

| # | Regra |
|---|---|
| RN01 | Emissão automática começa **desligada** e o ambiente começa em **homologação**. |
| RN02 | Emissão automática ligada: ao aprovar o pagamento, a emissão é agendada **depois do commit** da transação do pagamento, em outra thread. Falha da Sefaz nunca desfaz o pagamento; erro ao ler a configuração fiscal também não (a emissão automática é ignorada e registrada no log). |
| RN03 | Na emissão automática, se faltarem dados ou a Sefaz recusar, a equipe recebe o alerta `INVOICE_EMISSION_FAILED` (deduplicado na janela P1) e emite manualmente pelo pedido. |
| RN04 | Só se fatura pedido pago (não `PENDING`/`CANCELED`). Venda manual sempre pode ser faturada. |
| RN05 | No máximo **uma nota viva** (em processamento ou autorizada) por venda e ambiente — validado no serviço e garantido por índice único parcial no banco. |
| RN05a | Nota "em processamento" há mais de **15 minutos** (queda entre o envio e a gravação do resultado) deixa de bloquear e pode ser reenviada com o mesmo número. |
| RN06 | Número reservado com **lock pessimista** em transação própria; nota rejeitada/com falha é reenviada com **o mesmo número** (mesma série e ambiente). |
| RN07 | Cada tentativa guarda um **snapshot JSON dos dados** (`draft_json`); o reenvio carrega a última tentativa, sem redigitação. |
| RN08 | Itens sem NCM recebem o **NCM padrão** da loja; o NCM usado numa nota autorizada fica **lembrado na variante**. |
| RN09 | Código IBGE do município é obtido pelo CEP (ViaCEP), no backend e no formulário. |
| RN10 | Tributação MEI: CRT 4, CSOSN 102, origem nacional, PIS/COFINS CST 07, CFOP **5102** (mesma UF) ou **6102** (outra UF), `indFinal=1`, `indPres` 1 (presencial) ou 2 (internet, com `indIntermed=0`). Frete e desconto rateados entre os itens (sobra no último). |
| RN11 | Certificado A1: aceita só .pfx/.p12 até 50 KB; recusa senha errada, certificado vencido ou de **outro CNPJ**. Fica **criptografado** no banco (`EncryptionUtility`) e nunca é gravado em disco nem devolvido pela API. |
| RN12 | Cancelamento: apenas nota autorizada, justificativa de **15 a 255** caracteres, no mesmo ambiente em que foi emitida; recusa da Sefaz mantém a nota autorizada. |
| RN13 | O link da nota no pedido (`invoiceUrl`) aponta para o DANFE protegido da API; é limpo no cancelamento. A limpeza de documentos expirados **não** apaga a nota. |
| RN14 | DANFE gerado sob demanda a partir do XML autorizado (`nfeProc`) guardado em `fiscal_invoices`. |
| RN15 | Toda alteração de configuração, certificado, emissão e cancelamento é auditada (`AuditResource.FISCAL`). |

## Modelo de dados (Flyway `V21__fiscal_nfe_sefaz.sql`)

- `fiscal_settings` (linha única): emissão automática, ambiente, série, próximo número, NCM padrão,
  natureza da operação, informações complementares, certificado e senha criptografados, titular e
  validade. Os dados do emitente (razão social, fantasia, CNPJ, IE, endereço com IBGE, telefone)
  foram movidos para `company_profile` (`V22`) e as colunas removidas daqui (`V23`).
- `fiscal_invoices`: origem (`ORDER`/`MANUAL_SALE`), ambiente, série/número, chave, protocolo,
  situação (`PROCESSING`, `AUTHORIZED`, `REJECTED`, `FAILED`, `CANCELED`), código/mensagem da Sefaz,
  destinatário, total, XML autorizado, snapshot dos dados, emissão/cancelamento, autor.
  Índices únicos: (ambiente, série, número) e nota viva por (origem, referência, ambiente).
- `product_variants.ncm`: NCM lembrado por variante.

A tabela/CRUD legado `fiscal_integrations` (`/api/fiscal-integrations`) foi mantida intacta.

## Arquitetura

| Camada | Componentes |
|---|---|
| domain/fiscal | `FiscalSettings`, `FiscalInvoice`, `InvoiceDraft`, `InvoiceItem`, `InvoiceRecipient`, `InvoiceAddress`, `InvoicePaymentMethod`, `FiscalDataValidator`, gateways `FiscalSettingsGateway`, `FiscalInvoiceGateway`, `SefazGateway`, `CityCodeLookup`, `VariantFiscalGateway` |
| application/service/fiscal | `FiscalSettingsService`, `InvoiceDraftService`, `InvoiceEmissionService`, `AutomaticInvoiceJob`, `SefazFiscalProvider`, `FiscalProviderFactory` (devolve o provedor Sefaz só com a emissão automática ligada), `InvoiceService` (inalterado) |
| infrastructure | `WmixSefazGateway`, `NfeDocumentBuilder`, `InMemoryNfeConfig` (keystore em memória), `ViaCepCityCodeLookup`, adaptadores JPA em `persistence/fiscal` |
| api | `AdminFiscalController` + `FiscalApiMapper`; DTOs em `application/dto/fiscal` |

Os provedores-esqueleto Bling/Tiny/eNotas foram removidos.

**Cliente HTTP:** a biblioteca traz o Apache HttpClient 5; `RestTemplateConfig` e os serviços de IA
fixam `SimpleClientHttpRequestFactory` para não trocar silenciosamente o cliente HTTP do Spring.

## API (somente `ROLE_ADMIN`)

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/admin/fiscal/settings` | Configuração + `ready` + pendências (sugere dados do remetente do frete) |
| PUT | `/api/admin/fiscal/settings` | Salva configuração |
| POST | `/api/admin/fiscal/certificate` | Multipart `file` + `password` |
| GET | `/api/admin/fiscal/drafts/order/{id}` | Rascunho do pedido + pendências + notas existentes |
| GET | `/api/admin/fiscal/drafts/manual-sale/{id}` | Idem para venda manual |
| POST | `/api/admin/fiscal/invoices` | Emite (201 com a situação devolvida pela Sefaz) |
| GET | `/api/admin/fiscal/invoices?status=&page=` | Lista paginada |
| GET | `/api/admin/fiscal/invoices/{id}` | Detalhe |
| GET | `/api/admin/fiscal/invoices/{id}/danfe` | PDF |
| GET | `/api/admin/fiscal/invoices/{id}/xml` | XML autorizado |
| POST | `/api/admin/fiscal/invoices/{id}/cancel` | Cancela (`reason`) |

Erros (padrão do `GlobalExceptionHandler`): dados faltando, regra violada ou validação de entrada
→ 422; nota viva existente → 409; não encontrado → 404; funcionário (`ROLE_EMPLOYEE`) → 403.

## Dashboard

- **Configurações › Nota Fiscal** (`/settings/nota-fiscal`, `InvoiceSettingsPage`): status e
  pendências, switch de emissão automática, ambiente (confirmação para produção), emitente **somente
  leitura** vindo de Configurações › Empresa, padrões, série/número, certificado A1 (titular, validade, aviso a 30 dias) e lista de
  notas (DANFE, XML, cancelar, corrigir e reenviar). O antigo endereço `/settings/fiscal` redireciona
  para **Configurações › Empresa**.
- **Pedido** (`OrderDetailModal`): "Emitir nota fiscal" para pedido pago sem nota; "Nota Fiscal
  (NF-e)" abre o DANFE com a sessão do admin.
- **Financeiro › vendas manuais**: ação "Nota" em cada venda.
- `InvoiceEmissionModal`: seções resumidas; só abrem as que têm dados faltando; validação local
  igual à do servidor (`utils/fiscalValidation.ts`); mostra código e mensagem da Sefaz em rejeições.

## Testes essenciais

| Camada | Testes |
|---|---|
| Domínio | `FiscalDataValidatorDDTTest` (pendências de configuração e de venda) |
| Infra | `NfeDocumentBuilderDDTTest` (CRT 4, CSOSN 102, CFOP 5102/6102, homologação, ausência de IBSCBS/ICMSUFDest, rateio) |
| Aplicação | `FiscalSettingsServiceDDTTest`, `InvoiceDraftServiceDDTTest`, `InvoiceEmissionServiceDDTTest`, `AutomaticInvoiceDDTTest` |
| API | `AdminFiscalControllerDDTTest` (RBAC, validação, contratos sem XML/certificado) |
| Arquitetura | `FiscalArchitectureDDTTest`, `CleanArchitectureDDTTest` |
| Contratos legados (inalterados) | `InvoiceService*`, `FiscalIntegration*`, `OrderService*` |
| Dashboard | `fiscalValidation.test.ts`, `InvoiceEmissionModal.test.tsx`, `InvoiceSettingsPage.test.tsx` |

**Pendente (manual, fora do CI):** emissão real em **homologação** com o certificado da loja:
venda manual → completar dados → nota autorizada → DANFE abre → cancelar. Só então mudar para
produção. Confirmar NCMs e regime com o contador.

## Riscos conhecidos

- Timeout depois que a Sefaz já recebeu a nota: a tentativa fica `FAILED` com a chave guardada; o
  reenvio com o mesmo número pode receber rejeição de duplicidade. Nesse caso, consulte a chave no
  portal da Sefaz antes de reenviar.
- O prazo de cancelamento é validado pela Sefaz (a rejeição é exibida ao admin).
