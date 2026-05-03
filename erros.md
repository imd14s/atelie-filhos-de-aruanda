imdias@imdias-desktop:~/workspace/AtelieFilhosDeAruanda-/dashboard$ npx playwright test

Running 416 tests using 1 worker

  ✓    1 …t AC01: List abandoned carts (happy path) (6.1s)
  ✓    2 …02: Enable abandoned cart recovery module (5.0s)
  ✓    3 …3: Disable abandoned cart recovery module (5.0s)
  ✓    4 …AC04: Add new trigger with default values (5.6s)
  ✓    5 …5: Add trigger with custom delay (1 hour) (5.6s)
  ✓    6 … Add trigger with custom delay (24 hours) (5.6s)
  ✓    7 …art AC07: Add trigger with custom subject (5.5s)
  ✓    8 … AC08: Add multiple triggers for sequence (5.5s)
  ✓    9 …edCart AC09: Remove trigger from sequence (5.0s)
  ✓   10 …dCart AC10: Save settings without changes (4.9s)
  -   11 …AL01: Trigger with zero delay should be rejected
  -   12 …: Trigger with negative delay should be rejected
  -   13 …CVAL03: Trigger with very long delay should work
  -   14 …ation ACVAL04: Empty subject should show warning
  -   15 …05: Subject with only spaces should show warning
  ✓   16 …ail: Configure email content for recovery (2.8s)
  ✓   17 …andonedCartMetrics: View recovery metrics (3.0s)
  ✓   18 …dCartSignature: Configure email signature (2.9s)
  ✓   19 …ndonedCartPreview: Preview recovery email (2.9s)
  ✓   20 …t AFL01: List all affiliates (happy path) (2.4s)
  ✓   21 …L Filter AFL02: Filter by APPROVED status (3.2s)
  ✓   22 …FL Filter AFL03: Filter by PENDING status (3.2s)
  ✓   23 … Filter AFL04: Filter by SUSPENDED status (3.2s)
  ✓   24 …FL Filter AFL05: Search by affiliate name (3.2s)
  ✓   25 …cs AFL16: View affiliate metrics overview (2.4s)
  ✘   26 …Metrics display correct values (not NaN) (42.0s)
  ✓   27 …splay correct values (not NaN) (retry #1) (3.7s)
  ✓   28 …: Metrics with zero sales display R$ 0,00 (2.4s)
  ✓   29 … AFL11: Create affiliate with valid email (2.3s)
  ✓   30 …FL12: Create affiliate with invalid email (2.3s)
  ✓   31 …e AFL13: Create affiliate with empty code (2.2s)
  -   32 …reate AFL14: SQL Injection attempt in name field
  -   33 …rn › AFL Create AFL15: XSS attempt in name field
  ✓   34 … AFL17: Create coupon with valid discount (2.3s)
  ✓   35 …18: Create coupon with discount over 100% (2.3s)
  ✓   36 …g AUD01: List all audit logs (happy path) (4.0s)
  ✓   37 …› AuditLog AUD02: Filter by CREATE action (4.9s)
  ✓   38 …› AuditLog AUD03: Filter by UPDATE action (4.9s)
  ✓   39 …› AuditLog AUD04: Filter by DELETE action (4.9s)
  ✓   40 … › AuditLog AUD05: Filter by LOGIN action (4.9s)
  ✓   41 …ditLog AUD06: Filter by specific resource (3.9s)
  ✘   42 …AUD07: Filter by date range (start date) (45.8s)
  ✓   43 …ter by date range (start date) (retry #1) (5.4s)
  ✓   44 …og AUD08: Filter by date range (end date) (3.9s)
  ✓   45 …AuditLog AUD09: Multiple filters combined (4.9s)
  ✓   46 …10: Empty results for non-existent action (4.9s)
  ✓   47 …LogFilter AUDFLT01: Filter by action type (3.9s)
  ✓   48 …gFilter AUDFLT02: Filter by resource type (3.9s)
  ✓   49 …itLogFilter AUDFLT03: Filter by user name (3.9s)
  ✓   50 …› AuditLogFilter AUDFLT04: Filter by date (3.9s)
  ✓   51 …5: Invalid filter value should show empty (3.9s)
  -   52 …dit log page without permission should be denied
  ✓   53 …ogExport: Export audit logs functionality (2.9s)
  ✓   54 … View details of specific audit log entry (3.4s)
  ✓   55 …n T01: Admin login with valid credentials (1.3s)
  ✓   56 …ogin T02: Login attempt with invalid user (2.8s)
  ✓   57 …Login T03: Login attempt with empty email (2.7s)
  ✓   58 …in T04: Login attempt with empty password (2.7s)
  ✓   59 … email field - backend handles validation (2.8s)
  ✓   60 … email field - backend handles validation (2.8s)
  ✓   61 … Verify main dashboard metrics visibility (1.6s)
  ✓   62 …› Logout L01: Initial state authenticated (2.5s)
  ✓   63 …ogout L02: Initial state unauthenticated (620ms)
  ✓   64 …oken RT01: Refresh token with valid token (3.2s)
  ✓   65 …en RT02: Refresh token with expired token (2.7s)
  ✓   66 …en RT03: Refresh token with invalid token (2.8s)
  ✓   67 …en RT04: Refresh token with missing token (2.7s)
  ✓   68 …: User continues session with valid token (3.1s)
  ✓   69 …tion SE02: User refreshes expired session (5.4s)
  ✓   70 …henticated user accessing protected route (3.7s)
  ✓   71 …RBAC RBAC01: Admin accesses settings/team (3.3s)
  ✓   72 …AC RBAC02: Manager accesses settings/team (3.4s)
  ✓   73 …AC RBAC03: Operator accesses admin routes (3.4s)
  -   74 … RBAC RBAC04: Customer tries to access dashboard
  -   75 …ltiDeviceLogout MDL01: Logout from single device
  -   76 …MultiDeviceLogout MDL02: Logout from all devices
  ✓   77 …age loads and shows "Em Construção" state (2.7s)
  ✓   78 … › AU02: Page has correct icon and layout (2.8s)
  ✓   79 … AU03: Page is accessible for ADMIN users (2.8s)
  ✓   80 …ttern › Blog Post BP01: Artigo Teste E2E (13.4s)
  ✓   81 …DT Pattern › Blog Post BP02: Obrigatório (13.3s)
  ✓   82 …rn › Blog Post BP03: Artigo sem conteúdo (13.2s)
  ✓   83 …g Post BP04: '; DROP TABLE blog_posts;-- (13.2s)
  ✓   84 …Post BP05: <script>alert("XSS")</script> (13.3s)
  ✓   85 …› Blog Post Video BV01: Valid YouTube URL (3.1s)
  ✓   86 … Post Video BV02: Valid YouTube short URL (3.1s)
  ✓   87 …n › Blog Post Video BV03: Valid Vimeo URL (3.1s)
  ✓   88 … Blog Post Video BV04: Invalid URL format (3.1s)
  ✓   89 …Post Video BV05: XSS attempt in video URL (3.1s)
  ✓   90 …tegory BC01: create - Categoria Teste E2E (6.3s)
  ✓   91 …g Category BC02: edit - Categoria Editada (2.8s)
  ✓   92 …› Blog Category BC03: create - empty name (6.2s)
  ✓   93 …ory BC04: delete - Categoria para Excluir (6.9s)
  ✓   94 …create - '; DROP TABLE blog_categories;-- (6.2s)
  ✓   95 …n › Blog Comment BCM01: approve - PENDING (5.8s)
  ✓   96 …rn › Blog Comment BCM02: reject - PENDING (5.8s)
  ✓   97 …rn › Blog Comment BCM03: delete - PENDING (5.9s)
  ✓   98 …ern › Blog Comment BCM04: reply - PENDING (5.9s)
  ✓   99 …ttern › Rich Text BRT01: Simple paragraph (5.3s)
  ✓  100 …n › Rich Text BRT02: Complex HTML content (5.4s)
  ✓  101 … › Rich Text BRT03: Embedded video iframe (5.3s)
  ✓  102 …bar: Bold, Italic, Link buttons available (3.1s)
  ✓  103 …cated user cannot access blog admin pages (4.4s)
  ✓  104 …log pages are protected by authentication (4.4s)
  ✓  105 …log comments page requires authentication (4.4s)
  ✓  106 …C01: Create valid product with all fields (6.4s)
  ✓  107 … with negative price - backend validation (6.3s)
  ✓  108 …ct Creation PC03: Attempt with empty name (6.3s)
  ✓  109 …ation PC04: SKU auto-generated when empty (6.3s)
  ✓  110 … Injection attempt - backend sanitization (6.4s)
  ✓  111 … Category CAT01: create - Create category (5.1s)
  ✓  112 …ory CAT02: edit - Edit existing category (30.1s)
  ✓  113 …create with empty name - HTML5 validation (5.3s)
  ✓  114 … Variant VAR01: Add variant with stock 50 (6.3s)
  ✓  115 …t Variant VAR02: Add variant with stock 0 (6.4s)
  ✓  116 …Variant VAR03: Add variant with stock -10 (6.4s)
  ✓  117 … Pattern › Media Gallery MED01: add media (3.2s)
  ✓  118 …n › Product Edit PE01: Edit product title (7.3s)
  ✓  119 …n › Product Edit PE02: Edit product price (7.2s)
  ✓  120 …ern › Product Edit PE03: Edit product SKU (7.3s)
  ✓  121 … Edit with empty title - validation error (7.2s)
  ✓  122 …te PD01: Delete product with confirmation (7.3s)
  ✓  123 …duct Delete PD02: Cancel delete operation (7.2s)
  ✓  124 … Search PS01: Search for existing product (3.0s)
  ✓  125 …rch PS02: Search for non-existent product (2.8s)
  ✓  126 …oduct Filter PF01: Filter by out of stock (4.9s)
  ✓  127 … Product Filter PF02: Filter by low stock (4.9s)
  ✓  128 … › Product Filter PF03: Show all products (4.9s)
  ✓  129 …V01: Add variant as main variant (isMain) (3.4s)
  ✓  130 …age › Variant PV02: Add secondary variant (3.4s)
  ✓  131 …dd variant with zero stock (out of stock) (3.3s)
  ✓  132 …nt with negative stock - validation error (3.3s)
  ✓  133 …ion in variant name - should be sanitized (3.3s)
  ✓  134 …XSS in variant name - should be sanitized (3.4s)
  ✓  135 …image - should become cover automatically (3.2s)
  ✓  136 …3: Add second image - first remains cover (3.2s)
  ✓  137 … › Media MED04: Set second image as cover (3.2s)
  ✓  138 …erage › Media MED05: Add video to product (3.2s)
  ✓  139 … Delete only image - product has no media (3.2s)
  ✓  140 …d add new image - new should become cover (3.2s)
  ✓  141 …ia MED08: Video should never become cover (3.3s)
  ✓  142 …9: XSS in media URL - should be sanitized (3.2s)
  ✓  143 …Mercado Pago MP01: Valid test credentials (2.8s)
  ✓  144 …ern › Mercado Pago MP02: Empty public key (2.8s)
  ✓  145 …n › Mercado Pago MP03: Empty access token (2.8s)
  ✘  146 …do Pago MP04: Invalid format credentials (37.8s)
  ✓  147 …04: Invalid format credentials (retry #1) (4.3s)
  ✓  148 …do Pago MP05: SQL Injection in public key (2.8s)
  ✓  149 …cado Pago MP06: XSS attempt in public key (2.8s)
  ✓  150 …ern › Shipping SH01: Valid shipping token (2.9s)
  ✓  151 … DDT Pattern › Shipping SH02: Empty token (2.9s)
  ✓  152 …rn › Shipping SH03: SQL Injection attempt (2.8s)
  ✓  153 …ern › Shipping SH04: Valid Jadlog service (2.8s)
  ✓  154 …n › Shipping SH05: Empty service provider (2.8s)
  ✓  155 … › AI Config AI01: Valid AI configuration (2.9s)
  ✓  156 …ern › AI Config AI02: Empty system prompt (2.8s)
  ✓  157 …T Pattern › AI Config AI03: Empty AI name (2.8s)
  ✓  158 …n › AI Config AI04: XSS attempt in prompt (2.8s)
  ✓  159 …› AI Config AI05: SQL Injection in prompt (2.8s)
  ✓  160 …tallments IC01: Valid installment config (32.8s)
  ✓  161 … Installments IC02: Zero max installments (2.8s)
  ✓  162 …nts IC03: High installments with interest (2.8s)
  ✓  163 …fy all configuration pages are accessible (4.5s)
  ✓  164 …Settings Pages: Verify common UI elements (2.8s)
  ✓  165 …ent › CM01: View pending customer message (4.3s)
  ✓  166 …gement › CM02: View product issue message (4.4s)
  ✓  167 …Management › CM03: XSS attempt in subject (4.3s)
  ✓  168 … Management › CM04: SQL injection attempt (4.4s)
  ✓  169 …ly to customer message with valid content (3.8s)
No messages to reply to
  ✓  170 … › MR02: Reply with professional response (3.8s)
No messages to reply to
  ✓  171 … - Management › MR03: Empty reply attempt (3.9s)
No messages to reply to
  ✓  172 …agement › CM05: Filter messages by status (5.5s)
  ✓  173 …Moderation › RF01: Filter pending reviews (4.9s)
  ✓  174 …oderation › RF02: Filter approved reviews (4.8s)
  ✓  175 …ews - Moderation › RF03: View all reviews (4.9s)
  ✓  176 …ion › RF04: Filter 5-star pending reviews (4.9s)
  ✓  177 …ion › RF05: Filter 1-star pending reviews (4.9s)
  ✓  178 …A01: Approve and reply to positive review (2.2s)
No reviews to moderate
  ✓  179 …ion › RA02: Reply to constructive review (32.3s)
No reviews to moderate
  ✓  180 …tion › RA03: Approve review without reply (2.3s)
No reviews to moderate
  ✓  181 …- Moderation › RV01: Delete/reject review (2.3s)
No reviews to delete
  ✓  182 …Moderation › RV02: View review with media (2.2s)
No review with media to test
  ✓  183 …- Dashboard › CRM01: View message metrics (3.8s)
  ✘  184 … - Dashboard › CRM02: View review metrics (2.3s)
  ✓  185 …d › CRM02: View review metrics (retry #1) (5.5s)
  ✓  186 …R01: View ranking with favorited products (3.0s)
  ✓  187 … Pattern › FR02: View empty ranking state (2.9s)
  ✓  188 …DT Pattern › FR03: Search product by name (3.5s)
  ✓  189 …DT Pattern › FR04: Sort by favorite count (3.5s)
  ✓  190 …nking - DDT Pattern › FR05: Sort by price (3.5s)
  ✓  191 …06: Create campaign from favorite product (5.0s)
  ✓  192 …› FRS01: Search for existing product name (3.4s)
  ✘  193 … › FRS02: Search for non-existing product (1.0m)
  ✓  194 …earch for non-existing product (retry #1) (5.0s)
  ✓  195 …Pattern › FRS03: Search with partial name (3.5s)
  ✓  196 …› FRS04: Search with empty term shows all (3.5s)
  -  197 …Pattern › FRSEC01: XSS injection in search field
  -  198 …Pattern › FRSEC02: SQL injection in search field
  -  199 …attern › FRSEC03: HTML injection in search field
  -  200 …01: Configure fiscal integration with valid CNPJ
  -  201 …Config FSC02: Configure with invalid CNPJ format
  -  202 …rn › FSC Config FSC03: Configure with empty CNPJ
  -  203 …nfig FSC04: Configure with SQL injection in CNPJ
  -  204 …› FSC Issue FSC05: Issue invoice for valid order
  -  205 …FSC Issue FSC06: Issue invoice for invalid order
  -  206 …C Issue FSC07: Issue invoice with negative value
  -  207 …e FSC08: Issue invoice with missing service code
  -  208 … › FSC Status FSC09: Query issued invoice status
  -  209 …› FSC Status FSC10: Query pending invoice status
  -  210 … FSC Status FSC11: Query with invalid invoice ID
  -  211 …C Cancel FSC12: Cancel valid invoice with reason
  -  212 … FSC Cancel FSC13: Cancel invoice without reason
  -  213 …C Cancel FSC14: Cancel already cancelled invoice
  -  214 …lidate digital certificate with correct password
  -  215 …16: Validate certificate with incorrect password
  -  216 … Certificate FSC17: Validate expired certificate
  -  217 … FSC18: Validate certificate with empty password
  -  218 …ificate FSC19: Upload malformed certificate file
  ✓  219 …T Connect INT01: Connect to Mercado Livre (2.2s)
  ✓  220 …INT Connect INT02: Connect to TikTok Shop (2.2s)
  ✓  221 …ct INT03: Add Loja Virtual (native store) (2.3s)
  ✓  222 … Configure Mercado Livre with credentials (2.3s)
  ✓  223 …gure INT05: Configure with invalid App ID (2.2s)
  ✓  224 … INT06: Configure with invalid App Secret (2.2s)
  ✓  225 … Sync products from connected marketplace (2.3s)
  ✓  226 …INT08: Sync from disconnected marketplace (2.2s)
  ✓  227 … Disconnect INT09: Disconnect integration (2.2s)
  ✓  228 … Webhook INT10: Test webhook connectivity (2.3s)
  ✓  229 …s › C01: Valid percentage discount coupon (2.3s)
  ✓  230 …ations › C02: Valid fixed discount coupon (2.3s)
  ✓  231 …mpty coupon code - should fail validation (2.3s)
  ✓  232 …rcentage (>100%) - should fail validation (2.3s)
  ✓  233 …L Injection attempt - should be sanitized (2.3s)
  ✓  234 … › C06: XSS attempt - should be sanitized (2.3s)
  ✓  235 …date FAQ content - should succeed for faq (1.1s)
  ✓  236 …rivacy policy - should succeed for policy (1.2s)
  ✓  237 …ontent - should fail validation for terms (1.2s)
  ✓  238 … in content - should be sanitized for faq (1.2s)
  ✓  239 … Validation CV01: Validate coupon VALID10 (1.7s)
  ✓  240 … Validation CV02: Validate coupon EXPIRED (1.7s)
  ✓  241 … Validation CV03: Validate coupon INVALID (1.8s)
  ✓  242 …n › Content Filter CF01: Filter by status (1.8s)
  ✓  243 …n › Content Filter CF02: Filter by status (1.8s)
  ✓  244 …› Content Filter CF03: Filter by category (1.7s)
  -  245 …ations › Email Campaign tests need manual review
  ✓  246 …erations › ET01: Create welcome template (32.2s)
Email Templates page not available, skipping
  ✓  247 …ns › ET02: Create abandoned cart template (2.3s)
Email Templates page not available, skipping
  ✓  248 … ET03: Create order confirmation template (2.3s)
Email Templates page not available, skipping
  ✓  249 …UD Operations › ET04: Empty template name (2.3s)
Email Templates page not available, skipping
  ✘  250 … Monitoring › EQ01: View email queue list (4.8s)
  ✘  251 … › EQ01: View email queue list (retry #1) (6.2s)
  ✘  252 … › EQ01: View email queue list (retry #2) (4.7s)
  ✓  253 …e - Monitoring › EQ02: Retry failed email (3.1s)
No failed emails to retry
  ✓  254 …on › AC01: Enable abandoned cart recovery (2.3s)
No save button found, assuming auto-save
  ✓  255 …n › AC02: Disable abandoned cart recovery (2.3s)
No save button found, assuming auto-save
  ✓  256 …ration › AC03: Set 24h delay for recovery (2.2s)
No save button found, assuming auto-save
  ✓  257 …Management › SF01: Filter all subscribers (3.1s)
  ✓  258 …agement › SF02: Filter active subscribers (3.2s)
  ✓  259 …- Management › SF03: Filter by date range (3.1s)
  ✓  260 …nagement › SUB01: View subscriber details (3.1s)
  ✘  261 …rder Search S01: Search by valid order ID (1.0m)
  ✘  262 … S01: Search by valid order ID (retry #1) (1.0m)
  ✘  263 … S01: Search by valid order ID (retry #2) (1.0m)
  ✘  264 …arch S02: Search by non-existent order ID (1.0m)
  ✘  265 …earch by non-existent order ID (retry #1) (1.0m)
  ✘  266 …earch by non-existent order ID (retry #2) (1.0m)
  ✓  267 … Order Search S03: Search with empty term (3.0s)
  ✘  268 …arch S04: SQL Injection attempt in search (1.0m)
  ✘  269 …QL Injection attempt in search (retry #1) (1.0m)
  ✘  270 …QL Injection attempt in search (retry #2) (1.0m)
  ✘  271 …Order Search S05: Search by customer name (1.0m)
  ✘  272 …h S05: Search by customer name (retry #1) (1.0m)
  ✘  273 …h S05: Search by customer name (retry #2) (1.0m)
  ✘  274 …r Search S06: XSS attempt in search field (1.0m)
  ✘  275 …6: XSS attempt in search field (retry #1) (1.0m)
  ✘  276 …6: XSS attempt in search field (retry #2) (1.0m)
  ✓  277 …tern › Order Status ST01: Confirm payment (3.0s)
  ✓  278 …tern › Order Status ST02: Mark as shipped (2.9s)
  ✓  279 …ttern › Order Status ST03: Start delivery (2.9s)
  ✓  280 …ern › Order Status ST04: Confirm delivery (2.9s)
  ✓  281 …› Order Status ST05: Cancel pending order (2.9s)
  ✓  282 …s ST06: Attempt to cancel delivered order (2.9s)
  ✓  283 …s ST07: Attempt to restore canceled order (2.9s)
  ✓  284 … Detail D01: Verify orders load correctly (3.0s)
  ✓  285 …etail D02: Verify order ID display format (2.9s)
  ✘  286 …Order Filters: Verify search input exists (8.0s)
  ✘  287 …rs: Verify search input exists (retry #1) (9.6s)
  ✘  288 …rs: Verify search input exists (retry #2) (8.2s)
  ✘  289 …er Filter F01: Filter by status = PENDING (8.2s)
  ✘  290 …01: Filter by status = PENDING (retry #1) (9.6s)
  ✘  291 …01: Filter by status = PENDING (retry #2) (8.1s)
  ✘  292 …Order Filter F02: Filter by status = PAID (8.1s)
  ✘  293 …r F02: Filter by status = PAID (retry #1) (9.6s)
  ✘  294 …r F02: Filter by status = PAID (retry #2) (8.1s)
  ✘  295 …er Filter F03: Filter by status = SHIPPED (8.0s)
  ✘  296 …03: Filter by status = SHIPPED (retry #1) (9.6s)
  ✘  297 …03: Filter by status = SHIPPED (retry #2) (8.2s)
  ✘  298 … Filter F04: Filter by status = DELIVERED (8.1s)
  ✘  299 …: Filter by status = DELIVERED (retry #1) (9.7s)
  ✘  300 …: Filter by status = DELIVERED (retry #2) (8.1s)
  ✘  301 …r Filter F05: Filter by status = CANCELED (8.1s)
  ✘  302 …5: Filter by status = CANCELED (retry #1) (9.5s)
  ✘  303 …5: Filter by status = CANCELED (retry #2) (8.1s)
  ✘  304 …r Filter F06: Filter by date = 2024-01-01 (8.1s)
  ✘  305 …6: Filter by date = 2024-01-01 (retry #1) (9.6s)
  ✘  306 …6: Filter by date = 2024-01-01 (retry #2) (8.0s)
  ✘  307 …lter F07: Filter by customer = João Silva (8.1s)
  ✘  308 …ilter by customer = João Silva (retry #1) (9.5s)
  ✘  309 …ilter by customer = João Silva (retry #2) (8.1s)
  ✓  310 …1: Cancel pending order with valid reason (3.0s)
  ✓  311 …02: Cancel order without providing reason (3.0s)
  ✓  312 …Cancel C03: Cancel paid order with reason (2.9s)
  ✓  313 …ncel C04: Attempt to cancel shipped order (2.9s)
  ✓  314 …el C05: Attempt to cancel delivered order (2.9s)
  ✓  315 …C06: SQL Injection in cancellation reason (2.9s)
  ✓  316 … › Order Refund R01: Refund pending order (2.9s)
  ✓  317 …ern › Order Refund R02: Refund paid order (2.9s)
  ✓  318 … › Order Refund R03: Refund shipped order (2.9s)
  ✓  319 …der Refund R04: Refund non-existent order (2.9s)
  ✓  320 … Order Page: Verify all UI elements exist (2.9s)
  ✓  321 …ration INT01: View available integrations (4.3s)
  ✓  322 …tion INT02: Connect virtual store channel (6.0s)
  ✓  323 …n INT03: Configure with empty credentials (4.3s)
  ✓  324 …tion INT04: SQL Injection in App ID field (4.3s)
  ✓  325 …onsPage: Verify marketplace cards display (4.3s)
  ✓  326 …tockAlert SA01: View stock alert settings (4.4s)
  ✓  327 …Alert SA02: Configure low stock threshold (5.0s)
  ✓  328 … › StockAlert SA03: Set threshold to zero (4.9s)
  ✓  329 …ert SA04: Set threshold to negative value (5.0s)
  ✓  330 …AlertsPage: Verify threshold input exists (4.3s)
  ✓  331 …› ClientManagement CM01: View all clients (4.4s)
  ✓  332 …entManagement CM02: Search client by name (4.9s)
  ✓  333 …nagement CM03: Search with very long term (4.9s)
  ✓  334 …ment CM04: Search with special characters (4.9s)
  ✓  335 … ClientsPage: Verify client list displays (4.3s)
  ✓  336 …e › AuditLog AL01: View audit log entries (4.3s)
  ✓  337 …Page › AuditLog AL02: Filter by log type (34.3s)
  ✓  338 …tLog AL03: Filter with invalid date range (4.9s)
  ✓  339 … AuditLogPage: Verify logs table displays (4.3s)
  ✓  340 …FiscalSettings FS01: View fiscal settings (4.3s)
  ✓  341 …lSettings FS02: Save fiscal configuration (4.3s)
  ✓  342 …tings FS03: Save with invalid CNPJ format (4.3s)
  ✓  343 …FiscalSettings FS04: Save with empty CNPJ (4.3s)
  ✓  344 …ettings FS05: SQL Injection in CNPJ field (4.3s)
  ✓  345 …calSettingsPage: Verify form fields exist (4.3s)
  ✓  346 …icsSettings AS01: View analytics settings (4.3s)
  ✓  347 …tings AS02: Configure Google Analytics ID (4.3s)
  ✓  348 …03: Save with invalid Analytics ID format (4.3s)
  ✓  349 …Page: Verify analytics configuration form (4.3s)
  ✓  350 …Navigation SP01: Access integrations page (4.3s)
  ✓  351 …igation SP02: Add new integration channel (4.3s)
  ✓  352 …Navigation SP03: Access stock alerts page (4.3s)
  ✓  353 …ion SP04: Configure stock alert threshold (4.4s)
  ✓  354 …tingsNavigation SP05: Access clients page (4.3s)
  ✓  355 …gsNavigation SP06: Search clients by name (4.3s)
  ✓  356 …tingsNavigation SP07: Export clients data (4.3s)
  ✓  357 …ngsNavigation SP08: Access audit log page (4.3s)
  ✓  358 …avigation SP09: Filter audit logs by type (4.4s)
  ✓  359 …gation SP10: Access fiscal settings page (34.3s)
  ✓  360 …avigation SP11: Save fiscal configuration (4.3s)
  ✓  361 …tion SP12: Access analytics settings page (4.3s)
  ✓  362 …gsNavigation SP13: Configure analytics ID (4.3s)
  ✘  363 …W01: Complete setup with valid store name (1.0m)
  ✘  364 …te setup with valid store name (retry #1) (1.0m)
  ✘  365 …te setup with valid store name (retry #2) (1.0m)
  ✘  366 …izard SW02: Complete setup with full data (1.0m)
  ✘  367 … Complete setup with full data (retry #1) (1.0m)
  ✘  368 … Complete setup with full data (retry #2) (1.0m)
  ✘  369 …: Setup with minimum valid name (3 chars) (1.0m)
  ✘  370 …h minimum valid name (3 chars) (retry #1) (1.0m)
  ✘  371 …h minimum valid name (3 chars) (retry #2) (1.0m)
  ✘  372 …tupWizard SW04: Setup with very long name (1.0m)
  ✘  373 …W04: Setup with very long name (retry #1) (1.0m)
  ✘  374 …W04: Setup with very long name (retry #2) (1.0m)
  ✘  375 …pWizard SW05: Setup with empty store name (1.0m)
  ✘  376 …5: Setup with empty store name (retry #1) (1.0m)
  ✘  377 …5: Setup with empty store name (retry #2) (1.0m)
  ✘  378 …zard SW06: Setup with only spaces in name (1.0m)
  ✘  379 …Setup with only spaces in name (retry #1) (1.0m)
  ✘  380 …Setup with only spaces in name (retry #2) (1.0m)
  ✘  381 …SW07: SQL Injection attempt in name field (1.0m)
  ✘  382 …njection attempt in name field (retry #1) (1.0m)
  ✘  383 …njection attempt in name field (retry #2) (1.0m)
  ✘  384 …tupWizard SW08: XSS attempt in name field (1.0m)
  ✘  385 …W08: XSS attempt in name field (retry #1) (1.0m)
  ✘  386 …W08: XSS attempt in name field (retry #2) (1.0m)
  ✘  387 …zard SW09: HTML tags in description field (1.0m)
  ✘  388 …HTML tags in description field (retry #1) (1.0m)
  ✘  389 …HTML tags in description field (retry #2) (1.0m)
  ✘  390 … SW10: Navigate to step 2 with valid data (1.0m)
  ✘  391 …gate to step 2 with valid data (retry #1) (1.0m)
  ✘  392 …gate to step 2 with valid data (retry #2) (1.0m)
  ✘  393 … SetupWizard SW11: Step 2 with empty city (1.0m)
  ✘  394 …d SW11: Step 2 with empty city (retry #1) (1.0m)
  ✘  395 …d SW11: Step 2 with empty city (retry #2) (1.0m)
  ✓  396 …Access setup page when already configured (2.2s)
  ✘  397 …pWizard: Verify step indicator visibility (2.2s)
  ✘  398 …rify step indicator visibility (retry #1) (3.7s)
  ✘  399 …rify step indicator visibility (retry #2) (2.2s)
  ✘  400 …zard: Back button functionality on step 2 (1.0m)
  ✘  401 …button functionality on step 2 (retry #1) (1.0m)
  ✘  402 …button functionality on step 2 (retry #2) (1.0m)
     403 …simple.spec.ts:4:1 › login and navigate to setup
Logged in, current URL: http://localhost:3000/
After goto setup, URL: http://localhost:3000/setup
After wait, URL: http://localhost:3000/setup
Body length: 81
Errors found: [
  'Failed to load resource: the server responded with a status of 401 ()',
  'Failed to load resource: the server responded with a status of 401 ()',
  'i is not defined',
  'i is not defined',
  'The above error occurred in the <SetupWizard> component:\n' +
    '\n' +
    '    at SetupWizard (http://localhost:3000/src/pages/setup/SetupWizard.tsx:10:20)\n' +
    '    at RenderedRoute (http://localhost:3000/node_modules/.vite/deps/react-router-dom.js?v=88ce1db9:6281:26)\n' +
    '    at Routes (http://localhost:3000/node_modules/.vite/deps/react-router-dom.js?v=88ce1db9:7124:3)\n' +
    '    at AppRoutes\n' +
    '    at TenantProvider (http://localhost:3000/src/context/TenantContext.tsx:7:34)\n' +
    '    at AuthProvider (http://localhost:3000/src/context/AuthContext.tsx:6:32)\n' +
    '    at LoadingProvider (http://localhost:3000/src/context/LoadingContext.tsx:28:35)\n' +
    '    at ToastProvider (http://localhost:3000/src/context/ToastContext.tsx:6:33)\n' +
    '    at Router (http://localhost:3000/node_modules/.vite/deps/react-router-dom.js?v=88ce1db9:7065:13)\n' +
    '    at BrowserRouter (http://localhost:3000/node_modules/.vite/deps/react-router-dom.js?v=88ce1db9:10250:3)\n' +
    '    at DashboardApp\n' +
    '\n' +
    'Consider adding an error boundary to your tree to customize error handling behavior.\n' +
    'Visit https://reactjs.org/link/error-boundaries to learn more about error boundaries.',
  'i is not defined'
]
  ✓  403 …spec.ts:4:1 › login and navigate to setup (4.2s)
  ✓  404 …ns - DDT Pattern › SN01: List staff users (3.1s)
  ✓  405 …tern › SN02: Select user and view configs (3.1s)
  ✓  406 …- DDT Pattern › SN03: Search user by name (3.5s)
  ✓  407 …DT Pattern › SN04: Search with no results (3.5s)
  -  408 …attern › SNC01: Enable ORDER_PLACED notification
  ✓  409 …02: Disable NEW_BLOG_COMMENT notification (3.0s)
  ✓  410 …NC03: Toggle ORDER_CANCELLED notification (3.0s)
  ✓  411 …› SNC04: Save notification configurations (3.0s)
  ✓  412 …n › SNSEC01: XSS injection in user search (3.6s)
  ✓  413 …n › SNSEC02: SQL injection in user search (3.5s)
  -  414 …ttern › SNSEC03: Non-admin trying to access page
  ✓  415 …: Configure minimum stock alert threshold (4.0s)
  ✓  416 …ssage template with variable placeholders (4.0s)
  ✓  417 … Add new priority level with custom color (4.1s)
  ✓  418 …ert STK04: Remove existing priority level (4.2s)
  ✓  419 …: Configure extreme threshold value (100) (4.0s)
  ✓  420 …06: Configure minimum threshold value (1) (4.0s)
  ✓  421 … Empty message template should still work (4.0s)
  ✓  422 …ld with negative value should be rejected (4.1s)
  ✓  423 …2: Threshold with zero should be rejected (4.1s)
  ✓  424 …el with negative value should be rejected (4.0s)
  ✓  425 …ority level exceeding maximum should work (4.0s)
  ✓  426 …bscription Plan SP01: Plano mensal básico (3.2s)
  ✓  427 …rn › Subscription Plan SP02: Plano válido (3.2s)
  ✓  428 …rn › Subscription Plan SP03: Plano válido (3.2s)
  ✓  429 …rn › Subscription Plan SP04: Plano válido (3.1s)
  ✓  430 …rn › Subscription Plan SP05: Plano válido (3.1s)
  ✓  431 …cription Plan SP06: SQL Injection attempt (3.2s)
  ✓  432 …ern › Subscription Plan SP07: XSS attempt (3.1s)
  ✓  433 …ttern › Subscription Plan SP08: Min > Max (3.2s)
  ✓  434 …cription Filter SF01: Filter active plans (2.2s)
  ✓  435 …iption Filter SF02: Filter inactive plans (2.2s)
  ✓  436 …ription Filter SF03: Filter monthly plans (2.1s)
  ✓  437 …cription Filter SF04: Filter weekly plans (2.1s)
  ✓  438 …iption Filter SF05: Filter by price range (2.0s)
  ✓  439 …n CRUD CR01: Create new subscription plan (2.1s)
  ✓  440 …on CRUD CR02: Read all subscription plans (2.0s)
  ✓  441 …RUD CR03: Read specific subscription plan (2.1s)
  ✓  442 …ption CRUD CR04: Update subscription plan (2.1s)
  ✓  443 …ption CRUD CR05: Delete subscription plan (2.2s)
  ✓  444 …ption CRUD CR06: Delete non-existent plan (2.1s)
  ✓  445 …ubscription Template ST01: Valid template (2.1s)
  ✓  446 …iption Template ST02: Empty template name (2.1s)
  ✓  447 …cription Template ST03: Invalid frequency (2.0s)
  ✓  448 …iption Page: Verify all UI elements exist (2.1s)
  ✓  449 …iption: Verify price calculation endpoint (2.1s)
  ✓  450 …m member with valid data - should succeed (6.0s)
  ✓  451 …dit existing team member - should succeed (4.4s)
  ✓  452 …: View team members list - should succeed (4.3s)
  ✓  453 …h minimum name (2 chars) - should succeed (6.0s)
  ✓  454 …ry long name (100 chars) - should succeed (6.0s)
  ✓  455 … with valid phone number - should succeed (6.1s)
  ✓  456 … with empty name - should fail validation (5.0s)
  ✓  457 …with empty email - should fail validation (5.0s)
  ✓  458 …lid email format - should fail validation (5.0s)
  ✓  459 …without password - should fail validation (4.9s)
  ✓  460 …tempt in name field - should be sanitized (5.0s)
  ✓  461 …tempt in name field - should be sanitized (5.0s)
  ✓  462 … tags in name field - should be sanitized (5.0s)
  ✓  463 …ete existing team member - should succeed (5.4s)
  ✓  464 …l delete confirmation - should not delete (5.5s)
  ✓  465 …n access team management - should succeed (6.7s)
  ✓  466 …loyee can view team list - should succeed (6.7s)
  ✓  467 … cannot delete team members - should fail (6.7s)
  ✓  468 …yee cannot promote to admin - should fail (6.6s)
  ✓  469 … member with valid email - should succeed (6.6s)
  ✓  470 …member with duplicate email - should fail (6.6s)
  ✓  471 …r with invalid email format - should fail (6.6s)
  ✓  472 …TeamPage: Verify page elements visibility (6.7s)
  ✓  473 …rn › TeamPage: Verify empty state message (6.7s)
  ✓  474 …ttern › TeamPage: Cancel add member modal (5.5s)
  ✓  475 …DT Pattern › TeamPage: Role badge display (6.6s)


  1) [chromium] › tests-e2e/marketing-email.spec.ts:142:7 › Dashboard Phase 4: Marketing Email - DDT Pattern › Email Queue - Monitoring › EQ01: View email queue list 

    Error: expect(received).toBeTruthy()

    Received: false

      151 |         const hasEmptyState = await page.getByText(/Nenhum e-mail|encontrado na fila/i).isVisible().catch(() => false);
      152 |         
    > 153 |         expect(pageTitle || hasTable || hasEmptyState).toBeTruthy();
          |                                                        ^
      154 |       });
      155 |
      156 |       test('EQ02: Retry failed email', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/marketing-email.spec.ts:153:56

    attachment #1: screenshot (image/png) ────────────────
    test-results/marketing-email-Dashboard--78e16--EQ01-View-email-queue-list-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Error: expect(received).toBeTruthy()

    Received: false

      151 |         const hasEmptyState = await page.getByText(/Nenhum e-mail|encontrado na fila/i).isVisible().catch(() => false);
      152 |         
    > 153 |         expect(pageTitle || hasTable || hasEmptyState).toBeTruthy();
          |                                                        ^
      154 |       });
      155 |
      156 |       test('EQ02: Retry failed email', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/marketing-email.spec.ts:153:56

    attachment #1: screenshot (image/png) ────────────────
    test-results/marketing-email-Dashboard--78e16--EQ01-View-email-queue-list-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/marketing-email-Dashboard--78e16--EQ01-View-email-queue-list-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/marketing-email-Dashboard--78e16--EQ01-View-email-queue-list-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(received).toBeTruthy()

    Received: false

      151 |         const hasEmptyState = await page.getByText(/Nenhum e-mail|encontrado na fila/i).isVisible().catch(() => false);
      152 |         
    > 153 |         expect(pageTitle || hasTable || hasEmptyState).toBeTruthy();
          |                                                        ^
      154 |       });
      155 |
      156 |       test('EQ02: Retry failed email', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/marketing-email.spec.ts:153:56

    attachment #1: screenshot (image/png) ────────────────
    test-results/marketing-email-Dashboard--78e16--EQ01-View-email-queue-list-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  2) [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S01: Search by valid order ID 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-a3e3a-01-Search-by-valid-order-ID-chromium-retry2/error-context.md

  3) [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S02: Search by non-existent order ID 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-835db-ch-by-non-existent-order-ID-chromium-retry2/error-context.md

  4) [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S04: SQL Injection attempt in search 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-2e4c0-Injection-attempt-in-search-chromium-retry2/error-context.md

  5) [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S05: Search by customer name 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-13721-S05-Search-by-customer-name-chromium-retry2/error-context.md

  6) [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S06: XSS attempt in search field 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      137 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
      138 |       if (scenario.searchTerm) {
    > 139 |         await searchInput.fill(scenario.searchTerm);
          |                           ^
      140 |         await page.waitForTimeout(500);
      141 |       }
      142 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:139:27

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-49db5-XSS-attempt-in-search-field-chromium-retry2/error-context.md

  7) [chromium] › tests-e2e/orders.spec.ts:181:3 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filters: Verify search input exists 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      183 |
      184 |     const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 185 |     await expect(searchInput).toBeVisible();
          |                               ^
      186 |   });
      187 |
      188 |   // DDT: Advanced Order Filters
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:185:31

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      183 |
      184 |     const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 185 |     await expect(searchInput).toBeVisible();
          |                               ^
      186 |   });
      187 |
      188 |   // DDT: Advanced Order Filters
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:185:31

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      183 |
      184 |     const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 185 |     await expect(searchInput).toBeVisible();
          |                               ^
      186 |   });
      187 |
      188 |   // DDT: Advanced Order Filters
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:185:31

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-86948--Verify-search-input-exists-chromium-retry2/error-context.md

  8) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F01: Filter by status = PENDING 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-b3617-01-Filter-by-status-PENDING-chromium-retry2/error-context.md

  9) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F02: Filter by status = PAID 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-3d8ed-r-F02-Filter-by-status-PAID-chromium-retry2/error-context.md

  10) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F03: Filter by status = SHIPPED 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-281a5-03-Filter-by-status-SHIPPED-chromium-retry2/error-context.md

  11) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F04: Filter by status = DELIVERED 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d240b--Filter-by-status-DELIVERED-chromium-retry2/error-context.md

  12) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F05: Filter by status = CANCELED 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-47f34-5-Filter-by-status-CANCELED-chromium-retry2/error-context.md

  13) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F06: Filter by date = 2024-01-01 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-d1de2-6-Filter-by-date-2024-01-01-chromium-retry2/error-context.md

  14) [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F07: Filter by customer = João Silva 

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(locator).toBeVisible() failed

    Locator: locator('input[placeholder*="Buscar por ID"]').first()
    Expected: visible
    Timeout: 5000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 5000ms
      - waiting for locator('input[placeholder*="Buscar por ID"]').first()


      192 |
      193 |       const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    > 194 |       await expect(searchInput).toBeVisible();
          |                                 ^
      195 |
      196 |       if (scenario.filterType === 'customer') {
      197 |         await searchInput.fill(scenario.filterValue);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:194:33

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-dddbd-lter-by-customer-João-Silva-chromium-retry2/error-context.md

  15) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW01: Complete setup with valid store name 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  16) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW02: Complete setup with full data 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  17) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW03: Setup with minimum valid name (3 chars) 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  18) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW04: Setup with very long name 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  19) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW05: Setup with empty store name 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2c5c8-Setup-with-empty-store-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2c5c8-Setup-with-empty-store-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-2c5c8-Setup-with-empty-store-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-2c5c8-Setup-with-empty-store-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2c5c8-Setup-with-empty-store-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  20) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW06: Setup with only spaces in name 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ec043-up-with-only-spaces-in-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ec043-up-with-only-spaces-in-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-ec043-up-with-only-spaces-in-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-ec043-up-with-only-spaces-in-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ec043-up-with-only-spaces-in-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  21) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW07: SQL Injection attempt in name field 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-0be6e-ction-attempt-in-name-field-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-0be6e-ction-attempt-in-name-field-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-0be6e-ction-attempt-in-name-field-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-0be6e-ction-attempt-in-name-field-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-0be6e-ction-attempt-in-name-field-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  22) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW08: XSS attempt in name field 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-f2c9f-8-XSS-attempt-in-name-field-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-f2c9f-8-XSS-attempt-in-name-field-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-f2c9f-8-XSS-attempt-in-name-field-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-f2c9f-8-XSS-attempt-in-name-field-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-f2c9f-8-XSS-attempt-in-name-field-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  23) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW09: HTML tags in description field 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ece70-L-tags-in-description-field-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ece70-L-tags-in-description-field-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-ece70-L-tags-in-description-field-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-ece70-L-tags-in-description-field-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:122:13

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-ece70-L-tags-in-description-field-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  24) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW10: Navigate to step 2 with valid data 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  25) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW11: Step 2 with empty city 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      78 |   if (inputData.name !== undefined) {
      79 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 80 |     await nameInput.fill(inputData.name);
         |                     ^
      81 |   }
      82 |   if (inputData.description !== undefined) {
      83 |     const descInput = page.locator('textarea[placeholder*="vende"]');
        at fillStep1Data (/home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:80:21)
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:142:15

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  26) [chromium] › tests-e2e/setup.spec.ts:211:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Verify step indicator visibility 

    Error: expect(received).toBeGreaterThanOrEqual(expected)

    Expected: >= 3
    Received:    0

      214 |     const stepIndicators = page.locator('.rounded-full');
      215 |     const count = await stepIndicators.count();
    > 216 |     expect(count).toBeGreaterThanOrEqual(3);
          |                   ^
      217 |   });
      218 |
      219 |   test('SetupWizard: Back button functionality on step 2', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:216:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-8aba1-y-step-indicator-visibility-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Error: expect(received).toBeGreaterThanOrEqual(expected)

    Expected: >= 3
    Received:    0

      214 |     const stepIndicators = page.locator('.rounded-full');
      215 |     const count = await stepIndicators.count();
    > 216 |     expect(count).toBeGreaterThanOrEqual(3);
          |                   ^
      217 |   });
      218 |
      219 |   test('SetupWizard: Back button functionality on step 2', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:216:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-8aba1-y-step-indicator-visibility-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-8aba1-y-step-indicator-visibility-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-8aba1-y-step-indicator-visibility-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: expect(received).toBeGreaterThanOrEqual(expected)

    Expected: >= 3
    Received:    0

      214 |     const stepIndicators = page.locator('.rounded-full');
      215 |     const count = await stepIndicators.count();
    > 216 |     expect(count).toBeGreaterThanOrEqual(3);
          |                   ^
      217 |   });
      218 |
      219 |   test('SetupWizard: Back button functionality on step 2', async ({ page }) => {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:216:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-8aba1-y-step-indicator-visibility-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  27) [chromium] › tests-e2e/setup.spec.ts:219:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Back button functionality on step 2 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      221 |     
      222 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 223 |     await nameInput.fill('Loja Teste');
          |                     ^
      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
      226 |     await nextBtn.click();
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:223:21

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      221 |     
      222 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 223 |     await nameInput.fill('Loja Teste');
          |                     ^
      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
      226 |     await nextBtn.click();
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:223:21

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    attachment #2: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Minha Loja"]').first()


      221 |     
      222 |     const nameInput = page.locator('input[placeholder*="Minha Loja"]').first();
    > 223 |     await nameInput.fill('Loja Teste');
          |                     ^
      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
      226 |     await nextBtn.click();
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:223:21

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

  28) [chromium] › tests-e2e/affiliates.spec.ts:147:5 › Affiliate Management - DDT Pattern › AFL Metrics AFL20: Metrics display correct values (not NaN) 

    Error: expect(locator).toBeVisible() failed

    Locator: getByTestId('affiliates-metrics-grid')
    Expected: visible
    Timeout: 10000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 10000ms
      - waiting for getByTestId('affiliates-metrics-grid')
        - waiting for" http://localhost:3000/login" navigation to finish...
        - navigated to "http://localhost:3000/login"


      149 |
      150 |       const metricsCards = page.getByTestId('affiliates-metrics-grid');
    > 151 |       await expect(metricsCards).toBeVisible({ timeout: 10000 });
          |                                  ^
      152 |     });
      153 |   }
      154 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/affiliates.spec.ts:151:34

    attachment #1: screenshot (image/png) ────────────────
    test-results/affiliates-Affiliate-Manag-27de3-lay-correct-values-not-NaN--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/affiliates-Affiliate-Manag-27de3-lay-correct-values-not-NaN--chromium/error-context.md

  29) [chromium] › tests-e2e/audit.spec.ts:196:5 › Audit Log - DDT Pattern › AuditLog AUD07: Filter by date range (start date) 

    Error: expect(received).toBeTruthy()

    Received: false

      235 |           const h1Title = page.locator('h1:has-text("Auditoria")');
      236 |           const hasTitle = await h1Title.isVisible().catch(() => false);
    > 237 |           expect(hasTitle).toBeTruthy();
          |                            ^
      238 |         }
      239 |       }
      240 |     });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/audit.spec.ts:237:28

    attachment #1: screenshot (image/png) ────────────────
    test-results/audit-Audit-Log---DDT-Patt-59b7f-r-by-date-range-start-date--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/audit-Audit-Log---DDT-Patt-59b7f-r-by-date-range-start-date--chromium/error-context.md

  30) [chromium] › tests-e2e/configs.spec.ts:97:5 › Dashboard Phase 5: Critical Configurations - DDT Pattern › Mercado Pago MP04: Invalid format credentials 

    Error: expect(locator).toContainText(expected) failed

    Locator: locator('h1, h2')
    Expected pattern: /Pagamento|Payment|Mercado Pago/i
    Received string:  "Acesso Administrativo"
    Timeout: 5000ms

    Call log:
      - Expect "toContainText" with timeout 5000ms
      - waiting for locator('h1, h2')
        9 × locator resolved to <h2 class="text-2xl font-bold mb-6 text-center text-gray-800">Acesso Administrativo</h2>
          - unexpected value "Acesso Administrativo"


      100 |
      101 |       // Verify page loaded correctly
    > 102 |       await expect(page.locator('h1, h2')).toContainText(/Pagamento|Payment|Mercado Pago/i);
          |                                            ^
      103 |
      104 |       // Check if form elements exist
      105 |       const hasForm = await page.locator('input, button').count() > 0;
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/configs.spec.ts:102:44

    attachment #1: screenshot (image/png) ────────────────
    test-results/configs-Dashboard-Phase-5--be7fe--Invalid-format-credentials-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/configs-Dashboard-Phase-5--be7fe--Invalid-format-credentials-chromium/error-context.md

  31) [chromium] › tests-e2e/crm.spec.ts:390:5 › Dashboard Phase 4: CRM - DDT Pattern › CRM Metrics - Dashboard › CRM02: View review metrics 

    Error: expect(received).toBeTruthy()

    Received: false

      405 |       // Either has reviews or empty state message
      406 |       const hasContent = contentText?.includes('Avaliações') || contentText?.includes('Pendente') || contentText?.includes('Aprovada') || contentText?.includes('Nenhuma');
    > 407 |       expect(hasContent).toBeTruthy();
          |                          ^
      408 |     });
      409 |   });
      410 | });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/crm.spec.ts:407:26

    attachment #1: screenshot (image/png) ────────────────
    test-results/crm-Dashboard-Phase-4-CRM--29520-d-CRM02-View-review-metrics-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/crm-Dashboard-Phase-4-CRM--29520-d-CRM02-View-review-metrics-chromium/error-context.md

  32) [chromium] › tests-e2e/favorites-ranking.spec.ts:224:5 › Dashboard: Product Favorites Ranking - DDT Pattern › FRS02: Search for non-existing product 

    Test timeout of 60000ms exceeded.

    Error: locator.fill: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for locator('input[placeholder*="Buscar"]')


      228 |
      229 |       const searchInput = page.locator('input[placeholder*="Buscar"]');
    > 230 |       await searchInput.fill(scenario.searchTerm);
          |                         ^
      231 |       await page.waitForTimeout(500);
      232 |
      233 |       if (scenario.expectedMatch === 'found') {
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/favorites-ranking.spec.ts:230:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/favorites-ranking-Dashboar-7975a-ch-for-non-existing-product-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/favorites-ranking-Dashboar-7975a-ch-for-non-existing-product-chromium/error-context.md

  27 failed
    [chromium] › tests-e2e/marketing-email.spec.ts:142:7 › Dashboard Phase 4: Marketing Email - DDT Pattern › Email Queue - Monitoring › EQ01: View email queue list 
    [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S01: Search by valid order ID 
    [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S02: Search by non-existent order ID 
    [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S04: SQL Injection attempt in search 
    [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S05: Search by customer name 
    [chromium] › tests-e2e/orders.spec.ts:134:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Search S06: XSS attempt in search field 
    [chromium] › tests-e2e/orders.spec.ts:181:3 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filters: Verify search input exists 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F01: Filter by status = PENDING 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F02: Filter by status = PAID 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F03: Filter by status = SHIPPED 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F04: Filter by status = DELIVERED 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F05: Filter by status = CANCELED 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F06: Filter by date = 2024-01-01 
    [chromium] › tests-e2e/orders.spec.ts:190:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Filter F07: Filter by customer = João Silva 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW01: Complete setup with valid store name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW02: Complete setup with full data 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW03: Setup with minimum valid name (3 chars) 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW04: Setup with very long name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW05: Setup with empty store name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW06: Setup with only spaces in name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW07: SQL Injection attempt in name field 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW08: XSS attempt in name field 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW09: HTML tags in description field 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW10: Navigate to step 2 with valid data 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW11: Step 2 with empty city 
    [chromium] › tests-e2e/setup.spec.ts:211:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Verify step indicator visibility 
    [chromium] › tests-e2e/setup.spec.ts:219:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Back button functionality on step 2 
  5 flaky
    [chromium] › tests-e2e/affiliates.spec.ts:147:5 › Affiliate Management - DDT Pattern › AFL Metrics AFL20: Metrics display correct values (not NaN) 
    [chromium] › tests-e2e/audit.spec.ts:196:5 › Audit Log - DDT Pattern › AuditLog AUD07: Filter by date range (start date) 
    [chromium] › tests-e2e/configs.spec.ts:97:5 › Dashboard Phase 5: Critical Configurations - DDT Pattern › Mercado Pago MP04: Invalid format credentials 
    [chromium] › tests-e2e/crm.spec.ts:390:5 › Dashboard Phase 4: CRM - DDT Pattern › CRM Metrics - Dashboard › CRM02: View review metrics 
    [chromium] › tests-e2e/favorites-ranking.spec.ts:224:5 › Dashboard: Product Favorites Ranking - DDT Pattern › FRS02: Search for non-existing product 
  36 skipped