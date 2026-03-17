### Regras de Negócio

# Arquitetura do Sistema
O projeto é composto por 3 projetos principais:
- Backend (API REST com Spring Boot)
- Frontend (E-commerce com React)
- Dashboard Admin (Painel de Gestão com React)

# Variáveis de Ambiente e Credenciais
- O Banco de Dados deverá armazenar de forma segura as credenciais de serviços dinâmicos: 
  - Pagamento (Mercado Pago, Pagar.me, etc.)
  - Envio (Correios, J3Flex, etc.)
  - E-mail (SMTP, SendGrid, etc.)
  - Rastreamento (Google Analytics GA4, Google Ads GADS)
- No arquivo `.env` ficarão apenas as demais credenciais e variáveis de infraestrutura estáticas.

# Padrões de Projeto e Arquitetura
- O projeto deve seguir a Arquitetura Limpa (Clean Architecture) para garantir o desacoplamento entre as regras de negócio e os frameworks.
- O projeto nunca ira ultilizar fallback para adivinha retornos de api, sempre ira mapear e validar os retornos de api. atraves de typagem solida.

# Ambientes de Implantação
- O projeto terá apenas 2 ambientes: 
  - Teste (Test)
  - Produção (Prod)

# Metodologias e Estratégias de Teste
O projeto terá cobertura de testes automatizados abrangendo diferentes camadas:

- **Metodologia Base:** - **TDD (Test-Driven Development):** Orientará o desenvolvimento da lógica de negócios e dos casos de uso, garantindo que o código já nasça testado e focado nos requisitos.
sempre ira fazer teste cobrindo varios case de uso, e prevenção de erros.

- **Testes de Frontend (Garantia de Design, Layout e Experiência):**
  - **Testes de Regressão Visual (Visual Regression Testing):** Automatizam a captura de screenshots de componentes e páginas, comparando-os com uma versão base para impedir qualquer alteração não intencional de CSS, layout ou quebra de design. *Playwright*.
  - **Testes de Snapshot e Componente:** Validação da árvore de renderização (HTML gerado) e interações dos componentes React para evitar mudanças acidentais. *Jest + React Testing Library*.
  - **Testes E2E (End-to-End):** Validação dos fluxos críticos do usuário final no E-commerce (ex: jornada de compra) e no Dashboard. *Playwright*.

- **Testes de Backend / API (Garantia de Segurança e Integração):**
  - **SAST (Static Application Security Testing):** Análise estática contínua do código e das bibliotecas para identificar vulnerabilidades conhecidas, senhas expostas no código ou dependências desatualizadas no Spring Boot. *OWASP Dependency-Check*.
  - **DAST (Dynamic Application Security Testing):** Testes de penetração automatizados executados contra a API rodando no ambiente de "Teste" para identificar brechas como injeção de SQL, falhas de autenticação e Cross-Site Scripting (XSS). *OWASP ZAP*.
  - **Testes de Contrato (Contract Testing):** Garantem que a estrutura do JSON trocado entre o Frontend e o Backend permaneça compatível, evitando que uma atualização na API quebre silenciosamente o E-commerce.

# Regras de Integridade de Catálogo (Produtos e Variantes)
- **Variante Pai (Main):** Todo produto deve possuir exatamente uma variante marcada como principal (`isMain`). Se nenhuma for definida, o sistema elegerá a primeira ativa.
- **Sucessão Automática:** Se a variante pai for removida, a próxima variante ativa assume automaticamente os dados base (preço, imagem, etc).
- **Campos Obrigatórios (Input):**
    - **Produto:** Categoria (`category_id`).
    - **Variante:** Nome (`name`) e Preço (`price`).
    - **Variante Principal:** Peso e Dimensões (para cálculo de frete).
- **Geração Automática (Opcionais no Input):**
    - **IDs (UUIDs):** O Frontend NUNCA deve gerar IDs (UUIDs) para novas entidades. A responsabilidade de geração de IDs é exclusiva do Backend para garantir a integridade da sessão de persistência (JPA/Hibernate) e evitar erros de "Detached Entity". IDs temporários (ex: `temp-`) usados pelo frontend para controle de UI devem ser descartados no mapeamento do Backend.
    - **SKU:** Se enviado vazio, o backend gera automaticamente um código único baseado no nome e timestamp. No caso de atualização, se enviado vazio, o SKU original é preservado.
    - **GTIN/EAN:** Se enviado vazio, o backend gera um EAN interno válido.
- **Restrição de Mídias:** Vídeos são permitidos na galeria, mas nunca podem ser definidos como imagem de capa (`imageUrl`) do produto ou da variante.