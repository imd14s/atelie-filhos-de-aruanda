---
name: lgpd-compliance-ecommerce
description: Use esta skill sempre que o usuário solicitar a criação, alteração ou auditoria de fluxos que envolvam coleta, armazenamento, compartilhamento, retenção ou exclusão de dados pessoais de clientes do e-commerce (cadastro, checkout, newsletter, cookies, marketing, integrações com gateways de pagamento, transportadoras, analytics e qualquer endpoint que manipule PII). Inclui adequação à Lei nº 13.709/2018 (LGPD) e à Lei nº 15.352/2026 (reforço da ANPD).
---

# Objetivo
Garantir que todo tratamento de dados pessoais no e-commerce respeite os princípios da LGPD (finalidade, adequação, necessidade, livre acesso, qualidade, transparência, segurança, prevenção, não discriminação e responsabilização). Evitar exposição da empresa a multas de até 2% do faturamento (teto de R$ 50 milhões por infração) e proteger os titulares de dados (clientes, leads, assinantes da newsletter, criadores afiliados).

# Instruções de Execução (Siga em ordem estrita)

1. **Identificação da Base Legal (Art. 7º e 11):**
   - Antes de criar ou alterar qualquer fluxo que colete dado pessoal, DECLARE explicitamente no PR/commit qual a base legal: `consentimento`, `execução de contrato`, `obrigação legal/regulatória`, `legítimo interesse`, `proteção ao crédito` ou `cumprimento de obrigação fiscal`.
   - Dados de pagamento e endereço de entrega seguem `execução de contrato`. Newsletter e marketing comportamental EXIGEM `consentimento` granular e revogável. Dados fiscais (CPF/CNPJ na nota) seguem `obrigação legal`.
   - Dados sensíveis (origem racial, saúde, dados biométricos) NUNCA devem ser coletados pelo e-commerce sem necessidade comprovada — se aparecer no escopo, ALERTE o usuário e recuse a implementação sem revisão jurídica.

2. **Minimização e Finalidade (Princípio da Necessidade):**
   - Ao criar/alterar `*Request.java`, formulários do `store/` ou tabelas em `domain/customer/`, `domain/order/`, `domain/marketing/`, colete apenas o estritamente necessário para a finalidade declarada. Campos opcionais (data de nascimento, gênero, telefone secundário) só são justificáveis se há finalidade documentada.
   - É proibido logar dados pessoais brutos em logs de aplicação. Use mascaramento (CPF `***.***.***-XX`, e-mail `j***@dominio.com`, cartão `**** **** **** 1234`). Audite chamadas a `log.info`/`log.debug` no `AuthService`, `NewsletterService`, `ProductService` e similares.

3. **Consentimento Granular e Revogável (Art. 8º e 18):**
   - Formulários de cadastro, checkout e newsletter (`AuthModal.tsx`, `CheckoutPage.tsx`, `Footer.tsx`, `NewsletterController`) devem apresentar checkboxes SEPARADOS para: aceite dos Termos, aceite da Política de Privacidade, aceite de comunicações de marketing e aceite de cookies não-essenciais. Nenhum pode vir pré-marcado.
   - Persista a prova de consentimento (timestamp, IP, versão do texto aceito, identificador do formulário) em tabela imutável de auditoria — reaproveite o pacote `domain/audit/` se já existir, caso contrário proponha a entidade `ConsentLog` antes de implementar.
   - Toda página/endpoint que pede consentimento DEVE oferecer, com paridade de UX, o caminho de revogação (ex.: `ProfilePage.tsx` → "Gerenciar consentimentos").

4. **Direitos do Titular (Art. 18 — implementação obrigatória):**
   - O cliente deve conseguir, a partir da área logada (`ProfilePage.tsx` ou similar), exercer: (a) confirmação de tratamento, (b) acesso aos dados, (c) correção, (d) anonimização/exclusão/bloqueio quando aplicável, (e) portabilidade (exportação em formato estruturado — JSON ou CSV), (f) informação sobre compartilhamento com terceiros (gateways, transportadoras, analytics), (g) revogação de consentimento.
   - Ao implementar exclusão, distinga `hard delete` de `anonimização`: pedidos fechados, NF-e emitidas e registros fiscais NÃO podem ser apagados (obrigação legal — guarda mínima de 5 anos), mas devem ter o titular desvinculado (substituir nome/CPF/e-mail por hash determinístico ou sentinela `[anonimizado]`).
   - Toda solicitação do titular deve ter SLA de resposta de até 15 dias e ficar registrada para auditoria.

5. **Cookies e Rastreamento (Guia Orientativo ANPD):**
   - Implemente banner de cookies com três botões equivalentes em destaque: `Aceitar todos`, `Rejeitar não essenciais`, `Gerenciar preferências`. NÃO use dark patterns (botão de aceitar maior/colorido e o de rejeitar escondido).
   - Cookies categorizados em: `estritamente necessários` (não exigem consentimento), `funcionais`, `analíticos`, `marketing/publicidade`. Scripts de Google Analytics, Meta Pixel, Google Shopping Feed remarketing, Hotjar etc. SÓ podem disparar APÓS consentimento explícito da categoria correspondente.
   - O banner deve linkar a Política de Cookies e a Política de Privacidade. Persista a escolha do usuário (cookie próprio, sem PII) por até 12 meses e re-solicite ao expirar ou ao mudar a versão da política.

6. **Segurança Técnica e Administrativa (Art. 46-49):**
   - Dados pessoais em trânsito: HTTPS obrigatório (HSTS habilitado). Dados em repouso: senhas em bcrypt/argon2 (nunca MD5/SHA1 puros); CPFs e tokens de pagamento idealmente criptografados em coluna ou tokenizados pelo gateway (MercadoPago não retorna PAN — não armazene PAN local).
   - Controle de acesso por papel (`AdminController` e rotas administrativas) deve seguir o princípio do menor privilégio. Toda leitura/escrita em dados pessoais por staff deve gerar registro de auditoria com `quem`, `quando`, `o quê`, `por quê`.
   - Integrações externas (MercadoPago, MelhorEnvio, MandaBem, J3Flex, SMTP de newsletter) são `operadores` de dados — exigem contrato/cláusula de tratamento. Documente em `docs/` o fluxo de dados de cada uma e os campos enviados.

7. **Resposta a Incidentes (Resolução CD/ANPD nº 15/2024):**
   - Implemente trilha de auditoria suficiente para detectar acesso anômalo (queries em massa, exports não usuais, falhas repetidas de login). Centralize logs de eventos sensíveis.
   - Em caso de vazamento confirmado que envolva risco ou dano relevante (dados financeiros, autenticação, dados em larga escala): a empresa tem **3 dias úteis** para comunicar a ANPD via canal oficial e DEVE comunicar os titulares afetados sem demora injustificada. Garanta que existe um runbook em `docs/` apontando responsáveis (DPO, jurídico, tech lead, comunicação).
   - Ao corrigir vulnerabilidade que possa ter exposto dados, abra issue privada e NÃO inclua detalhes do payload nos commits/PRs públicos.

8. **Encarregado pelo Tratamento (DPO):**
   - O contato do Encarregado deve estar publicamente acessível — verifique se há link no `Footer.tsx`, na Política de Privacidade e em uma página dedicada (ex.: `/encarregado` ou seção da `AboutPage`). Se não houver, sinalize a necessidade antes de seguir.
   - Endpoints públicos para o titular exercer direitos (ex.: `POST /api/v1/me/data-requests`) devem ser monitorados pelo DPO.

9. **Retenção e Eliminação (Art. 15-16):**
   - Cada categoria de dado precisa de prazo de retenção declarado: carrinho abandonado (até 6 meses), histórico de navegação/analytics (até 12 meses), dados de pedido (5 anos por obrigação fiscal), dados de marketing (enquanto durar o consentimento).
   - Crie/mantenha jobs de expurgo (scheduled tasks) que aplicam esses prazos automaticamente. Ao criar nova entidade de domínio com PII, ADICIONE a regra de retenção no mesmo PR.

10. **Compartilhamento com Terceiros e Transferência Internacional (Art. 33):**
    - Qualquer SDK/serviço estrangeiro novo (analytics, anti-fraude, e-mail transacional, CDN) DEVE ser auditado: hospedagem nos EUA/UE exige cláusulas-padrão, certificação ou consentimento específico do titular. Documente o destino dos dados.
    - Antes de adicionar uma nova dependência que envia PII para fora do Brasil, ALERTE o usuário e peça confirmação explícita.

11. **Crianças e Adolescentes (Art. 14):**
    - Se o e-commerce vier a ter público infantil/adolescente (produtos específicos, programa "criador mirim", etc.), o tratamento exige consentimento específico e em destaque por pelo menos um dos pais ou responsável legal. Na dúvida, recuse o fluxo até validação jurídica.

12. **Documentação Obrigatória (RIPD e ROPA):**
    - Mantenha em `docs/` (ou pasta dedicada à privacidade) um Registro de Operações de Tratamento de Dados (ROPA/Art. 37) descrevendo: finalidade, base legal, categorias de titulares, categorias de dados, destinatários, prazo de retenção, medidas de segurança.
    - Para fluxos de alto risco (perfilamento, decisões automatizadas, marketing comportamental em larga escala) elabore Relatório de Impacto à Proteção de Dados (RIPD/Art. 38) antes do go-live.
