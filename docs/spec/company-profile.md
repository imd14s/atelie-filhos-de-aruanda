# Dados da Empresa (cadastro único)

## Visão geral e objetivo de negócio

Os dados da empresa (razão social, nome fantasia, CNPJ, IE, CPF do responsável, endereço, contato,
site, logo e redes sociais) são digitados **uma única vez** em **Configurações › Empresa** e usados
por todo o sistema:

- **Frete:** remetente da etiqueta da Melhor Envio;
- **NF-e:** emitente da nota (a tela Nota Fiscal só exibe e confere);
- **E-mails:** nome, contato, site, logo, WhatsApp e redes no layout, assinatura e textos padrão;
- **Loja:** rodapé, contato, políticas, termos, dados estruturados (JSON-LD) e SEO;
- **Feed do Google Shopping:** nome da loja, marca e site;
- **IA:** nome da loja nos prompts padrão (produto, blog e capa);
- **Links de mídia de avaliações:** domínio do site cadastrado é aceito.

Cada módulo guarda apenas o que é exclusivo dele (ex.: modelo de envio no frete; série, numeração e
certificado na NF-e). **Nenhum domínio ou e-mail da loja fica fixo no código**: campo vazio usa o
valor padrão atual (fallback), garantindo o mesmo comportamento enquanto a empresa não é preenchida.

## Regras de negócio

| # | Regra |
|---|-------|
| C01 | Linha única (`company_profile`). Sem cadastro, o sistema usa um cadastro vazio e nunca lança erro na leitura. |
| C02 | Documentos, CEP e telefones são gravados só com dígitos; UF em maiúsculas; texto vazio vira nulo. |
| C03 | CNPJ, CPF e IE validados com as regras compartilhadas do domínio (mesmas da NF-e). |
| C04 | CEP com 8 dígitos; município IBGE com 7 dígitos, preenchido automaticamente pelo CEP (falha do serviço externo não impede salvar). |
| C05 | Telefone/WhatsApp com DDD; e-mail válido; site, logo e redes começam com `http(s)://`. |
| C06 | Erros de validação respondem **422** com os problemas na mensagem. Toda alteração é registrada na auditoria. |
| C07 | O endpoint público **não expõe** IE, CPF do responsável nem endereço completo (só cidade e UF). |
| C08 | Remetente do frete = registro de envio (`MELHOR_ENVIO_SELLER`, só campos de envio) + dados da empresa. Campos de empresa enviados pela tela antiga de remetente são gravados na empresa (contrato de `/api/admin/orders/melhor-envio/seller-config` mantido). |
| C09 | Identidade da loja (`BrandIdentity`): nome = nome fantasia → razão social → padrão; demais campos vazios usam os padrões atuais. |
| C10 | Feed do Google Shopping: nome/marca e site da empresa vencem; vazios usam `app.google-shopping.feed.*` do `application.yml`. |
| C11 | Prompts de IA: só o prompt **padrão** recebe o nome da loja; pré-prompt configurado pelo admin é usado como está. |
| C12 | Mídia de avaliação: aceita Cloudinary, avatar do Google, `localhost`/`minio`, o host do armazenamento (`app.storage.local.base-url`) e o domínio do site cadastrado com subdomínios (`www.` ignorado). Domínio parecido (`site.com.evil.com`, `fakesite.com`) é recusado. |

## Modelo de dados

- **`V22__company_profile.sql`:** cria `company_profile` e migra os dados existentes — prioridade
  para `fiscal_settings` (já validados pela NF-e) e, no que faltar, `system_config.MELHOR_ENVIO_SELLER`.
- **`V23__fiscal_settings_drop_company_columns.sql`:** remove de `fiscal_settings` as colunas de
  empresa (razão social, fantasia, CNPJ, IE, endereço, telefone).

Campos: `legal_name`, `trade_name`, `company_document`, `state_registration`, `owner_document`,
endereço (`street`, `street_number`, `complement`, `district`, `city_name`, `city_ibge_code`,
`state_code`, `zip_code`), `contact_email`, `phone`, `whatsapp`, `site_url`, `logo_url`,
`instagram_url`, `tiktok_url`, `youtube_url`, `marketplace_url`, `created_at`, `updated_at`.

## Arquitetura (backend)

- **Domínio** `domain/company`: `CompanyProfile`, `CompanyAddress`, `CompanyProfileValidator`,
  `CompanyProfileGateway`.
- **Aplicação** `application/service/company`: `CompanyProfileService` (consultar, salvar,
  montar remetente do frete, aplicar campos de remetente), `BrandIdentity` + `BrandIdentityService`
  (identidade pública com padrões). Consumidores opcionais recebem `BrandIdentityService` por setter
  `@Autowired(required = false)`, mantendo os construtores (e testes) existentes.
- **API** `api/company`: `AdminCompanyProfileController`, `PublicCompanyProfileController`.
- **Infraestrutura:** persistência JPA de `company_profile`.

## API

| Método | Rota | Acesso | Descrição |
|--------|------|--------|-----------|
| GET | `/api/admin/company` | `ROLE_ADMIN` | Cadastro completo |
| PUT | `/api/admin/company` | `ROLE_ADMIN` | Salva (normaliza, valida, completa IBGE) |
| GET | `/api/config/public/company` | Público | Nome, razão social, CNPJ, cidade/UF, contato, site, logo e redes |

## Dashboard

- **Configurações › Empresa** (`/settings/company`, `CompanySettingsPage`): único lugar para editar
  os dados da empresa, com CEP automático. `/settings/fiscal` redireciona para cá.
- **Logo (Presença online):** não há campo para digitar endereço. O admin **envia o arquivo**
  (`CompanyLogoUpload`, via `MediaService.upload` → `POST /api/media`, `public=true`, sem marca
  d'água); o endereço devolvido pelo armazenamento da loja vai para `logoUrl` e é gravado ao salvar
  a empresa. Aceita PNG, JPEG e WebP de até 2 MB (`utils/companyLogo.ts`), validados antes do envio.
  "Remover" limpa o logo (e-mails voltam ao logo padrão do site). Usado no topo dos e-mails e no
  JSON-LD da loja; o cabeçalho da loja não usa este campo.
- **Envio:** só o modelo de envio/documento; resumo do remetente vem da empresa.
- **Nota Fiscal:** emitente somente leitura, vindo da empresa.
- **Assinatura de e-mail:** nome, site e contato vêm da empresa.
- **Configurações › IA:** prompts padrão de blog e capa usam o nome fantasia (ou razão social);
  prompt salvo vence o padrão; falha na leitura mantém o nome padrão.

## Loja

- `CompanyContext` + `companyService` leem `/api/config/public/company`; `config/company.ts`
  (`DEFAULT_COMPANY`) é o **único** lugar da loja com os valores padrão.
- Rodapé, contato, políticas, termos, JSON-LD, SEO, sitemap, robots e llms.txt usam esses dados.

## Configuração (`application.yml`)

- Removidas as chaves mortas `app.melhorenvio.seller-name`, `app.melhorenvio.seller-email` e
  `app.urls.frontend` (duplicata não lida de `app.frontend-url`).
- `app.google-shopping.feed.brand/store-name/base-url` permanecem apenas como reserva (C10).

## Testes essenciais

| Teste | Cobertura |
|-------|-----------|
| `CompanyProfileServiceDDTTest` | Normalização, IBGE pelo CEP, dados inválidos recusados, remetente do frete, falha de leitura devolve cadastro vazio |
| `CompanyProfileControllerDDTTest` | RBAC (funcionário não altera, admin lê) e público sem campos sensíveis |
| `GoogleShoppingFeedCompanyIdentityDDTTest` | Feed com empresa preenchida, só site, vazia (yml) |
| `VertexPromptStoreNameDDTTest` | Nome da empresa no prompt padrão; padrão sem empresa; pré-prompt intacto |
| `ValidMediaUrlCompanySiteDDTTest` | Site e subdomínios, host do armazenamento, domínios parecidos recusados |
| `CompanySettingsPage.test.tsx` | Tela Empresa no painel |
| `AiConfigPageStoreName.test.tsx` | Prompts padrão do painel com o nome da empresa |
| `CompanyLogoUpload.test.tsx` | Tipos e tamanho aceitos, envio, erro mantém o logo, remover |

## Pendências conhecidas

- **User-Agent da Melhor Envio** continua fixo com nome e e-mail. A documentação oficial
  (https://docs.melhorenvio.com.br/reference/introducao-api-melhor-envio) **exige** nome da aplicação
  e e-mail de contato no cabeçalho; decisão de usar o e-mail da empresa ou manter o atual está com o
  usuário.
- Textos editoriais da loja (Sobre, Ética, FAQ, descrições de SEO de algumas páginas) ainda citam o
  nome da loja como conteúdo de texto.
