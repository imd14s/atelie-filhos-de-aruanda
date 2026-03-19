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
- **Independência de Capa por Variante:** Cada variante de um produto pode possuir sua própria imagem de capa (`isCover`). O sistema garante a unicidade da capa apenas dentro do escopo da variante (`variant_id`).

# Diretrizes de Frontend e Experiência do Usuário (Loja)
- **Aparência Premium:** O frontend deve seguir uma estética de alto padrão, utilizando a paleta oficial (Azul Profundo, Dourado Suave, Branco Off-white) e fontes modernas (Playfair Display, Lato).
- **Título de Produto Dinâmico:** Na página de detalhes (`ProductPage`), o título principal (`<h1>`) deve refletir exatamente a variante selecionada. Nunca deve haver redundância no título (ex: evitar "Produto A (Produto A)").
- **Dinamismo Total de Preços:** Elementos de preço original (`line-through`) e selos de desconto (`% OFF`) SÓ devem ser renderizados se a informação existir e for aplicável para a variante/produto selecionado. Se o preço original for igual ao preço de venda, ambos os elementos decorativos devem ser omitidos do DOM.
- **Sincronização de Estado:** Ao trocar uma variante, o sistema deve atualizar instantaneamente:
    - Preço (incluindo preço original e desconto).
    - Estoque (exibindo "Esgotado" se necessário).
    - Galeria de Imagens (focando na imagem da variante se disponível).
- **Camadas de UI (Z-Index):** As notificações (toasts) possuem prioridade máxima de visibilidade e devem utilizar `z-index: 10000` para garantir que fiquem acima de qualquer modal, drawer ou overlay de sistema (que operam entre 2000 e 9999).
- **Semantização:** Utilizar HTML5 semântico rigoroso para garantir acessibilidade e SEO.
- **Tolerância Zero para 'any':** Todo o código TypeScript deve ser rigorosamente tipado, proibindo o uso de `any` ou supressões de erro de tipo.

# Regras de Marketing e Descontos (Cupons)
- **Desconto Máximo Absoluto (Teto de 50%):** Sob nenhuma hipótese o sistema permitirá a criação de um cupom ou a aplicação de um desconto cuja soma ultrapasse 50% do valor total do pedido ou do item. Para cupons percentuais (`PERCENTAGE`), o valor nunca pode exceder `50.00`. Para cupons fixos (`FIXED`), o desconto concedido nunca poderá reduzir o valor do carrinho em mais de 50%.