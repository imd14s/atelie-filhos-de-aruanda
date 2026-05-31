# 1 - corrigir erro de ordem de pedido sem juros [-]

no projeto store quando o cliente faz uma compra a ordem é criada sem aplicação de juros feito pelo mercado pago.
ex: compra no valor de 60 com frete de 8,89 sub total 68,89, com juros do parcelamento fica 84,12 de 12 x  de 7,01, a odem é criada com valor total  de 68,89 de 12x de 5,74.

a ordem é criada sem aplicação do juros do mercado pago.

log_backend: atelie_backend  | 2026-05-29 18:15:01.085 [http-nio-8000-exec-13] DEBUG c.a.e.a.c.PublicConfigController - Fetching public Mercado Pago configuration
atelie_backend  | 2026-05-29 18:15:01.085 [http-nio-8000-exec-17] DEBUG c.a.e.a.c.PublicConfigController - Fetching public analytics trackings
atelie_backend  | 2026-05-29 18:15:01.085 [http-nio-8000-exec-13] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache miss para MERCADO_PAGO:PRODUCTION. Buscando no banco...
atelie_backend  | 2026-05-29 18:15:01.113 [http-nio-8000-exec-15] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:01.171 [http-nio-8000-exec-13] INFO  c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Config encontrada para MERCADO_PAGO (Versão: 1).
atelie_backend  | 2026-05-29 18:15:01.304 [http-nio-8000-exec-19] DEBUG c.a.e.a.c.PublicConfigController - Fetching public Mercado Pago configuration
atelie_backend  | 2026-05-29 18:15:01.339 [http-nio-8000-exec-19] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MERCADO_PAGO:PRODUCTION. JSON length: 701
atelie_backend  | 2026-05-29 18:15:01.363 [http-nio-8000-exec-1] DEBUG c.a.e.a.c.product.ProductController - Listing products with filters: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:15:01.365 [http-nio-8000-exec-1] DEBUG c.a.e.a.s.c.product.ProductService - Searching and filtering products: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:15:01.405 [http-nio-8000-exec-4] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:01.484 [http-nio-8000-exec-5] DEBUG c.a.e.a.c.product.ProductController - Listing products with filters: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:15:01.484 [http-nio-8000-exec-5] DEBUG c.a.e.a.s.c.product.ProductService - Searching and filtering products: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:15:01.512 [http-nio-8000-exec-9] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:15:01.512 [http-nio-8000-exec-8] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:15:01.512 [http-nio-8000-exec-7] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:15:01.512 [http-nio-8000-exec-10] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:15:01.517 [http-nio-8000-exec-8] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:15:01Z, a difference of 67476515 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:15:01.517 [http-nio-8000-exec-9] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:15:01Z, a difference of 67476515 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:15:01.518 [http-nio-8000-exec-7] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:15:01Z, a difference of 67476515 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:15:01.519 [http-nio-8000-exec-10] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:15:01Z, a difference of 67476515 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:15:01.558 [http-nio-8000-exec-10] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 2e41e708-c20f-4cd5-8b0f-66032de3ecfd.jpeg
atelie_backend  | 2026-05-29 18:15:01.558 [http-nio-8000-exec-9] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 8667789e-24b6-490d-b155-6c2e39d76ddb.jpeg
atelie_backend  | 2026-05-29 18:15:01.558 [http-nio-8000-exec-7] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 254a4963-fd4c-45ae-b593-a373f1153278.jpeg
atelie_backend  | 2026-05-29 18:15:01.558 [http-nio-8000-exec-8] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 920083e1-aa05-400c-8326-344b5bba49b6.png
atelie_backend  | 2026-05-29 18:15:04.994 [http-nio-8000-exec-18] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:05.040 [http-nio-8000-exec-13] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:05.116 [http-nio-8000-exec-12] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:05.138 [http-nio-8000-exec-19] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:05.165 [http-nio-8000-exec-6] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:05.293 [http-nio-8000-exec-15] INFO  c.a.e.a.s.c.ShippingController - Calculando frete para CEP: 05874000, subtotal: 60
atelie_backend  | 2026-05-29 18:15:05.293 [http-nio-8000-exec-4] INFO  c.a.e.a.s.c.ShippingController - Calculando frete para CEP: 05874000, subtotal: 60
atelie_backend  | 2026-05-29 18:15:05.301 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:15:05.301 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:15:05.302 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: J3_FLEX
atelie_backend  | 2026-05-29 18:15:05.302 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: J3_FLEX
atelie_backend  | 2026-05-29 18:15:05.303 [http-nio-8000-exec-15] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache miss para J3_FLEX:PRODUCTION. Buscando no banco...
atelie_backend  | 2026-05-29 18:15:05.303 [http-nio-8000-exec-4] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache miss para J3_FLEX:PRODUCTION. Buscando no banco...
atelie_backend  | 2026-05-29 18:15:05.311 [http-nio-8000-exec-15] INFO  c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Config encontrada para J3_FLEX (Versão: 1).
atelie_backend  | 2026-05-29 18:15:05.311 [http-nio-8000-exec-4] INFO  c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Config encontrada para J3_FLEX (Versão: 1).
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver J3_FLEX: Sucesso. Elegível: false
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver J3_FLEX: Sucesso. Elegível: false
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-4] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache miss para MELHOR_ENVIO:PRODUCTION. Buscando no banco...
atelie_backend  | 2026-05-29 18:15:05.314 [http-nio-8000-exec-15] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache miss para MELHOR_ENVIO:PRODUCTION. Buscando no banco...
atelie_backend  | 2026-05-29 18:15:05.322 [http-nio-8000-exec-15] INFO  c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Config encontrada para MELHOR_ENVIO (Versão: 1).
atelie_backend  | 2026-05-29 18:15:05.322 [http-nio-8000-exec-4] INFO  c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Config encontrada para MELHOR_ENVIO (Versão: 1).
atelie_backend  | 2026-05-29 18:15:05.331 [http-nio-8000-exec-4] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:15:05.331 [http-nio-8000-exec-15] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:15:05.346 [http-nio-8000-exec-15] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Item: Chapel, Peso (g): 60.00, Dimensões (cm): 20.00x20.00x20.00, Qtd: 1, Volume Acumulado: 8000.000000
atelie_backend  | 2026-05-29 18:15:05.347 [http-nio-8000-exec-15] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Cubagem concluída. Peso Total (kg): 0.100, Lado da Caixa estimado (cm): 20.00
atelie_backend  | 2026-05-29 18:15:05.347 [http-nio-8000-exec-15] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Payload preparado para API: {package={width=20.00, length=20.00, weight=0.100, height=20.00}, from={postal_code=03613130}, to={postal_code=05874000}}
atelie_backend  | 2026-05-29 18:15:05.347 [http-nio-8000-exec-4] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Item: Chapel, Peso (g): 60.00, Dimensões (cm): 20.00x20.00x20.00, Qtd: 1, Volume Acumulado: 8000.000000
atelie_backend  | 2026-05-29 18:15:05.347 [http-nio-8000-exec-4] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Cubagem concluída. Peso Total (kg): 0.100, Lado da Caixa estimado (cm): 20.00
atelie_backend  | 2026-05-29 18:15:05.347 [http-nio-8000-exec-4] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Payload preparado para API: {package={width=20.00, length=20.00, weight=0.100, height=20.00}, from={postal_code=03613130}, to={postal_code=05874000}}
atelie_backend  | 2026-05-29 18:15:05.875 [http-nio-8000-exec-15] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Respostas recebidas (15): [PAC, SEDEX, .Package, .Com, éFácil, Expresso, e-commerce, Mini Envios, Rodoviário, .Package Centralizado, Express, Coleta, Standard, Loggi Ponto, Standard]
atelie_backend  | 2026-05-29 18:15:05.876 [http-nio-8000-exec-4] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Respostas recebidas (15): [PAC, SEDEX, .Package, .Com, éFácil, Expresso, e-commerce, Mini Envios, Rodoviário, .Package Centralizado, Express, Coleta, Standard, Loggi Ponto, Standard]
atelie_backend  | 2026-05-29 18:15:05.877 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver MELHOR_ENVIO: Sucesso. Elegível: true
atelie_backend  | 2026-05-29 18:15:05.877 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver MELHOR_ENVIO: Sucesso. Elegível: true
atelie_backend  | 2026-05-29 18:15:05.877 [http-nio-8000-exec-4] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Driver MELHOR_ENVIO retornou 9 opções de frete.
atelie_backend  | 2026-05-29 18:15:05.877 [http-nio-8000-exec-15] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Driver MELHOR_ENVIO retornou 9 opções de frete.
atelie_backend  | 2026-05-29 18:15:05.879 [http-nio-8000-exec-4] INFO  c.a.e.a.s.c.ShippingController - Cálculo de frete concluído em 586ms
atelie_backend  | 2026-05-29 18:15:05.879 [http-nio-8000-exec-15] INFO  c.a.e.a.s.c.ShippingController - Cálculo de frete concluído em 586ms
atelie_backend  | 2026-05-29 18:15:05.931 [http-nio-8000-exec-19] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:06.162 [http-nio-8000-exec-1] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:06.368 [http-nio-8000-exec-1] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:11.145 [http-nio-8000-exec-17] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:11.354 [http-nio-8000-exec-17] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:11.594 [http-nio-8000-exec-18] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:11.800 [http-nio-8000-exec-18] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:14.172 [http-nio-8000-exec-13] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:14.370 [http-nio-8000-exec-13] INFO  c.a.e.a.p.CustomerCardController - Deleting card 9764634395 for customer: dev@example.com
atelie_backend  | 2026-05-29 18:15:14.370 [http-nio-8000-exec-13] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:15.917 [http-nio-8000-exec-2] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:15:15.921 [http-nio-8000-exec-2] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:15:15Z, a difference of 67490920 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:15:15.925 [http-nio-8000-exec-2] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 920083e1-aa05-400c-8326-344b5bba49b6.png
atelie_backend  | 2026-05-29 18:15:17.164 [http-nio-8000-exec-15] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:17.199 [http-nio-8000-exec-19] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:17.255 [http-nio-8000-exec-10] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:17.266 [http-nio-8000-exec-11] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:17.293 [http-nio-8000-exec-8] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:15:17.307 [http-nio-8000-exec-18] INFO  c.a.e.a.s.c.ShippingController - Calculando frete para CEP: 05874000, subtotal: 60
atelie_backend  | 2026-05-29 18:15:17.308 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:15:17.308 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: J3_FLEX
atelie_backend  | 2026-05-29 18:15:17.308 [http-nio-8000-exec-18] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para J3_FLEX:PRODUCTION. JSON length: 59
atelie_backend  | 2026-05-29 18:15:17.309 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver J3_FLEX: Sucesso. Elegível: false
atelie_backend  | 2026-05-29 18:15:17.309 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:15:17.309 [http-nio-8000-exec-18] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MELHOR_ENVIO:PRODUCTION. JSON length: 173
atelie_backend  | 2026-05-29 18:15:17.317 [http-nio-8000-exec-18] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:15:17.327 [http-nio-8000-exec-18] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Item: Chapel, Peso (g): 60.00, Dimensões (cm): 20.00x20.00x20.00, Qtd: 1, Volume Acumulado: 8000.000000
atelie_backend  | 2026-05-29 18:15:17.327 [http-nio-8000-exec-18] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Cubagem concluída. Peso Total (kg): 0.100, Lado da Caixa estimado (cm): 20.00
atelie_backend  | 2026-05-29 18:15:17.327 [http-nio-8000-exec-18] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Payload preparado para API: {package={width=20.00, length=20.00, weight=0.100, height=20.00}, from={postal_code=03613130}, to={postal_code=05874000}}
atelie_backend  | 2026-05-29 18:15:17.332 [http-nio-8000-exec-14] INFO  c.a.e.a.s.c.ShippingController - Calculando frete para CEP: 05874000, subtotal: 60
atelie_backend  | 2026-05-29 18:15:17.333 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:15:17.333 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: J3_FLEX
atelie_backend  | 2026-05-29 18:15:17.333 [http-nio-8000-exec-14] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para J3_FLEX:PRODUCTION. JSON length: 59
atelie_backend  | 2026-05-29 18:15:17.334 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver J3_FLEX: Sucesso. Elegível: false
atelie_backend  | 2026-05-29 18:15:17.334 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:15:17.334 [http-nio-8000-exec-14] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MELHOR_ENVIO:PRODUCTION. JSON length: 173
atelie_backend  | 2026-05-29 18:15:17.342 [http-nio-8000-exec-14] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:15:17.356 [http-nio-8000-exec-14] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Item: Chapel, Peso (g): 60.00, Dimensões (cm): 20.00x20.00x20.00, Qtd: 1, Volume Acumulado: 8000.000000
atelie_backend  | 2026-05-29 18:15:17.357 [http-nio-8000-exec-14] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Cubagem concluída. Peso Total (kg): 0.100, Lado da Caixa estimado (cm): 20.00
atelie_backend  | 2026-05-29 18:15:17.357 [http-nio-8000-exec-14] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Payload preparado para API: {package={width=20.00, length=20.00, weight=0.100, height=20.00}, from={postal_code=03613130}, to={postal_code=05874000}}
atelie_backend  | 2026-05-29 18:15:17.466 [http-nio-8000-exec-11] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:17.715 [http-nio-8000-exec-13] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:15:17.745 [http-nio-8000-exec-18] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Respostas recebidas (15): [PAC, SEDEX, .Package, .Com, éFácil, Expresso, e-commerce, Mini Envios, Rodoviário, .Package Centralizado, Express, Coleta, Standard, Loggi Ponto, Standard]
atelie_backend  | 2026-05-29 18:15:17.745 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver MELHOR_ENVIO: Sucesso. Elegível: true
atelie_backend  | 2026-05-29 18:15:17.745 [http-nio-8000-exec-18] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Driver MELHOR_ENVIO retornou 9 opções de frete.
atelie_backend  | 2026-05-29 18:15:17.745 [http-nio-8000-exec-18] INFO  c.a.e.a.s.c.ShippingController - Cálculo de frete concluído em 438ms
atelie_backend  | 2026-05-29 18:15:17.765 [http-nio-8000-exec-14] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Respostas recebidas (15): [PAC, SEDEX, .Package, .Com, éFácil, Expresso, e-commerce, Mini Envios, Rodoviário, .Package Centralizado, Express, Coleta, Standard, Loggi Ponto, Standard]
atelie_backend  | 2026-05-29 18:15:17.765 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver MELHOR_ENVIO: Sucesso. Elegível: true
atelie_backend  | 2026-05-29 18:15:17.766 [http-nio-8000-exec-14] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Driver MELHOR_ENVIO retornou 9 opções de frete.
atelie_backend  | 2026-05-29 18:15:17.766 [http-nio-8000-exec-14] INFO  c.a.e.a.s.c.ShippingController - Cálculo de frete concluído em 433ms
atelie_backend  | 2026-05-29 18:15:17.930 [http-nio-8000-exec-13] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_db       | 2026-05-29 18:16:10.005 -03 [27] LOG:  checkpoint starting: time
atelie_db       | 2026-05-29 18:16:10.219 -03 [27] LOG:  checkpoint complete: wrote 3 buffers (0.0%); 0 WAL file(s) added, 0 removed, 0 recycled; write=0.202 s, sync=0.006 s, total=0.215 s; sync files=3, longest=0.006 s, average=0.002 s; distance=0 kB, estimate=4 kB; lsn=0/1D91E78, redo lsn=0/1D91E40
atelie_backend  | 2026-05-29 18:17:20.804 [http-nio-8000-exec-8] INFO  c.a.e.a.s.checkout.CheckoutService - Iniciando checkout para usuário: dev@example.com
atelie_backend  | 2026-05-29 18:17:20.849 [http-nio-8000-exec-8] WARN  o.h.s.r.j.i.DeferredResultSetAccess - HHH000444: Encountered request for locking however dialect reports that database prefers locking be done in a separate select (follow-on locking); results will be locked after initial query executes
atelie_backend  | 2026-05-29 18:17:20.866 [http-nio-8000-exec-8] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:17:20.866 [http-nio-8000-exec-8] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Pulando provedor J3_FLEX (forçado: MELHOR_ENVIO)
atelie_backend  | 2026-05-29 18:17:20.866 [http-nio-8000-exec-8] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:17:20.866 [http-nio-8000-exec-8] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MELHOR_ENVIO:PRODUCTION. JSON length: 173
atelie_backend  | 2026-05-29 18:17:20.877 [http-nio-8000-exec-8] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:17:20.877 [http-nio-8000-exec-8] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Cubagem concluída. Peso Total (kg): 0.100, Lado da Caixa estimado (cm): 16.00
atelie_backend  | 2026-05-29 18:17:20.877 [http-nio-8000-exec-8] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Payload preparado para API: {package={width=16.00, length=16.00, weight=0.100, height=16.00}, from={postal_code=03613130}, to={postal_code=05874000}}
atelie_backend  | 2026-05-29 18:17:21.305 [http-nio-8000-exec-8] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Respostas recebidas (15): [PAC, SEDEX, .Package, .Com, éFácil, Expresso, e-commerce, Mini Envios, Rodoviário, .Package Centralizado, Express, Coleta, Standard, Loggi Ponto, Standard]
atelie_backend  | 2026-05-29 18:17:21.305 [http-nio-8000-exec-8] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver MELHOR_ENVIO: Sucesso. Elegível: true
atelie_backend  | 2026-05-29 18:17:21.305 [http-nio-8000-exec-8] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Driver MELHOR_ENVIO retornou 9 opções de frete.
atelie_backend  | 2026-05-29 18:17:21.334 [http-nio-8000-exec-8] INFO  c.a.e.a.s.n.StaffNotificationService - Processando notificação de staff para evento: ORDER_PLACED
atelie_backend  | 2026-05-29 18:17:21.354 [http-nio-8000-exec-8] DEBUG c.a.e.a.s.n.StaffNotificationService - Enviando alerta de staff para: admin@atelie.com
atelie_backend  | 2026-05-29 18:17:21.356 [http-nio-8000-exec-8] INFO  c.a.e.a.s.m.CommunicationService - Processando automação STAFF_ORDER_PLACED para admin@atelie.com com prioridade MEDIUM
atelie_backend  | 2026-05-29 18:17:21.365 [http-nio-8000-exec-8] INFO  c.a.e.a.s.m.CommunicationService - Caindo no fallback (padrão) para o tipo de automação: STAFF_ORDER_PLACED
atelie_backend  | 2026-05-29 18:17:21.374 [http-nio-8000-exec-8] WARN  c.a.e.a.s.m.CommunicationService - E-mail com assunto 'Alerta de Equipe: Novo Pedido Realizado' já existe para admin@atelie.com. Ignorando duplicata.
atelie_backend  | 2026-05-29 18:17:21.384 [http-nio-8000-exec-8] INFO  c.a.e.a.s.user.UserProfileService - [PROFILE-SYNC] Verificando dados faltantes para usuario: fabfe82e-83b5-4bf0-ac63-205c79deef46. Doc: 44471147803, Type: CPF, Phone: 11953482232
atelie_backend  | 2026-05-29 18:17:21.384 [http-nio-8000-exec-8] INFO  c.a.e.a.s.user.UserProfileService - [PROFILE-SYNC] Nenhuma atualização necessária para usuario: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:17:21.385 [http-nio-8000-exec-8] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:17:21.901 [http-nio-8000-exec-8] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MERCADO_PAGO:PRODUCTION. JSON length: 701
atelie_backend  | 2026-05-29 18:17:21.902 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-DRIVER] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:17:21.903 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-INSTALLMENTS] Consultando parcelas para valor: 68.89
atelie_backend  | 2026-05-29 18:17:22.280 [http-nio-8000-exec-8] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MERCADO_PAGO:PRODUCTION. JSON length: 701
atelie_backend  | 2026-05-29 18:17:22.281 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-DRIVER] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:17:22.281 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-PAYMENT] Iniciando processamento de pagamento em modo: PROD
atelie_backend  | 2026-05-29 18:17:22.282 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-PAYMENT] Processando cartão - Token: Sim, CardID: Não, PaymentMethodId: elo
atelie_backend  | 2026-05-29 18:17:22.282 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - >>>> [MP-DEBUG] ENVIANDO PAYLOAD PARA MERCADO PAGO:
atelie_backend  | 2026-05-29 18:17:22.282 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - >>>> [MP-DEBUG] URL: https://api.mercadopago.com/v1/payments
atelie_backend  | 2026-05-29 18:17:22.283 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - >>>> [MP-DEBUG] PAYLOAD: {statement_descriptor=MundoDeAruanda, issuer_id=687, payment_method_id=elo, additional_info={items=[{quantity=1, category_id=others, description=null, id=1dc63d83-618c-4296-86bf-7382fca3e5ff, title=Chapel, unit_price=60.0}], payer={phone={number=953482232, area_code=11}, last_name=Dias, first_name=Everson}, shipments={receiver_address={street_number=***, city_name=null, state_name=SP, zip_code=05874-***, street_name=***}}}, binary_mode=true, installments=12, transaction_amount=68.89, external_reference=e8a6511c-a69a-40cd-8fbc-9d6830fd9e08, description=Pedido #e8a6511c-a69a-40cd-8fbc-9d6830fd9e08, payer={identification={type=CPF, number=***}, address={street_number=***, neighborhood=null, city=null, zip_code=05874-***, street_name=***, federal_unit=SP}, phone={number=*******32, area_code=11}, last_name=Dias, id=2386079965-MmdvD6nS4Squ1d, type=customer, first_name=Everson, email=eve***m}, token=***}
atelie_backend  | 2026-05-29 18:17:22.284 [http-nio-8000-exec-8] INFO  c.a.e.i.s.p.MercadoPagoPaymentDriver - >>>> [MP-DEBUG] DEVICE_ID: null
atelie_backend  | 2026-05-29 18:17:22.285 [http-nio-8000-exec-8] WARN  c.a.e.i.s.p.MercadoPagoPaymentDriver - [MP-PAYMENT] DeviceId AUSENTE - Isso pode causar erro 500 create_ti
atelie_backend  | 2026-05-29 18:17:26.007 [http-nio-8000-exec-8] INFO  c.a.e.a.s.checkout.CheckoutService - saveCard solicitado para customer 2386079965-MmdvD6nS4Squ1d mas MP não retornou card.id — saved_cards não atualizada.
atelie_backend  | 2026-05-29 18:17:26.179 [http-nio-8000-exec-18] INFO  c.a.e.a.service.cart.CartService - Limpando carrinho do usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:17:26.255 [http-nio-8000-exec-14] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:17:26.289 [http-nio-8000-exec-20] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:17:26.357 [http-nio-8000-exec-4] INFO  c.a.e.a.service.cart.CartService - Buscando carrinho para o usuário: fabfe82e-83b5-4bf0-ac63-205c79deef46
atelie_backend  | 2026-05-29 18:17:26.366 [http-nio-8000-exec-1] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] INFO  c.a.e.a.s.c.ShippingController - Calculando frete para CEP: 05874000, subtotal: 0
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Provedores de frete habilitados encontrados: [J3_FLEX, MELHOR_ENVIO]
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: J3_FLEX
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para J3_FLEX:PRODUCTION. JSON length: 59
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Resultado do driver J3_FLEX: Sucesso. Elegível: false
atelie_backend  | 2026-05-29 18:17:26.389 [http-nio-8000-exec-19] INFO  c.a.e.a.s.shipping.ShippingService - [DEBUG] Executando cotação no driver: MELHOR_ENVIO
atelie_backend  | 2026-05-29 18:17:26.390 [http-nio-8000-exec-19] DEBUG c.a.e.i.s.JpaServiceProviderConfigGateway - [DEBUG] Cache hit para MELHOR_ENVIO:PRODUCTION. JSON length: 173
atelie_backend  | 2026-05-29 18:17:26.397 [http-nio-8000-exec-19] INFO  c.a.e.i.s.shipping.MelhorEnvioDriver - [DEBUG] Melhor Envio - Transportadoras permitidas (config): [PAC, SEDEX, Jadlog .Package, Latam Cargo, Azul Cargo, Jadlog .Com, Loggi]
atelie_backend  | 2026-05-29 18:17:26.397 [http-nio-8000-exec-19] WARN  c.a.e.a.s.shipping.ShippingService - [DEBUG] FALHA na cotação do driver MELHOR_ENVIO: Carrinho vazio
atelie_backend  | 2026-05-29 18:17:26.397 [http-nio-8000-exec-19] INFO  c.a.e.a.s.c.ShippingController - Cálculo de frete concluído em 8ms
atelie_backend  | 2026-05-29 18:17:26.562 [http-nio-8000-exec-1] INFO  c.a.e.a.s.p.MercadoPagoCustomerClient - [MP-CONFIG] Usando credenciais de PROD. Token: APP_USR-71...
atelie_backend  | 2026-05-29 18:17:29.026 [http-nio-8000-exec-10] DEBUG c.a.e.a.c.product.ProductController - Listing products with filters: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:17:29.027 [http-nio-8000-exec-10] DEBUG c.a.e.a.s.c.product.ProductService - Searching and filtering products: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:17:29.079 [http-nio-8000-exec-17] DEBUG c.a.e.a.c.product.ProductController - Listing products with filters: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:17:29.080 [http-nio-8000-exec-17] DEBUG c.a.e.a.s.c.product.ProductService - Searching and filtering products: query=null, categoryId=null, stockFilter=null
atelie_backend  | 2026-05-29 18:17:29.091 [http-nio-8000-exec-8] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:29.092 [http-nio-8000-exec-11] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:29.092 [http-nio-8000-exec-18] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:29.093 [http-nio-8000-exec-8] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:29Z, a difference of 67624093 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:29.094 [http-nio-8000-exec-11] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:29Z, a difference of 67624094 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:29.095 [http-nio-8000-exec-18] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:29Z, a difference of 67624094 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:29.095 [http-nio-8000-exec-11] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 8667789e-24b6-490d-b155-6c2e39d76ddb.jpeg
atelie_backend  | 2026-05-29 18:17:29.095 [http-nio-8000-exec-8] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 254a4963-fd4c-45ae-b593-a373f1153278.jpeg
atelie_backend  | 2026-05-29 18:17:29.096 [http-nio-8000-exec-18] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 2e41e708-c20f-4cd5-8b0f-66032de3ecfd.jpeg
atelie_backend  | 2026-05-29 18:17:45.157 [http-nio-8000-exec-14] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:45Z, a difference of 67640157 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:45.184 [http-nio-8000-exec-2] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:45Z, a difference of 67640184 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:45.854 [http-nio-8000-exec-20] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:45Z, a difference of 67640853 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:45.867 [http-nio-8000-exec-3] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:45Z, a difference of 67640866 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:49.098 [http-nio-8000-exec-6] WARN  c.a.e.i.s.JwtAuthenticationFilter - Invalid JWT: JWT expired at 2026-05-29T02:30:25Z. Current time: 2026-05-29T21:17:49Z, a difference of 67644098 milliseconds.  Allowed clock skew: 0 milliseconds.
atelie_backend  | 2026-05-29 18:17:49.723 [http-nio-8000-exec-9] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.725 [http-nio-8000-exec-10] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.726 [http-nio-8000-exec-8] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.726 [http-nio-8000-exec-18] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.728 [http-nio-8000-exec-13] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.731 [http-nio-8000-exec-11] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.743 [http-nio-8000-exec-9] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 920083e1-aa05-400c-8326-344b5bba49b6.png
atelie_backend  | 2026-05-29 18:17:49.748 [http-nio-8000-exec-10] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 8667789e-24b6-490d-b155-6c2e39d76ddb.jpeg
atelie_backend  | 2026-05-29 18:17:49.749 [http-nio-8000-exec-11] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 8824ee2f-7675-44d4-9af5-4b79bf6ceacc.jpeg
atelie_backend  | 2026-05-29 18:17:49.758 [http-nio-8000-exec-8] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 2e41e708-c20f-4cd5-8b0f-66032de3ecfd.jpeg
atelie_backend  | 2026-05-29 18:17:49.758 [http-nio-8000-exec-18] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: a6023eed-d83d-441e-b370-bf149f9e07c9.jpeg
atelie_backend  | 2026-05-29 18:17:49.758 [http-nio-8000-exec-13] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 3ac41169-6558-4331-b914-82bc8d80e55b.png
atelie_backend  | 2026-05-29 18:17:49.785 [http-nio-8000-exec-14] WARN  c.a.e.i.s.JwtAuthenticationFilter - Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.
atelie_backend  | 2026-05-29 18:17:49.802 [http-nio-8000-exec-14] DEBUG c.a.e.a.c.c.LocalMediaController - Serving local media file: 254a4963-fd4c-45ae-b593-a373f1153278.jpeg
atelie_db       | 2026-05-29 18:21:10.287 -03 [27] LOG:  checkpoint starting: time
atelie_db       | 2026-05-29 18:21:12.908 -03 [27] LOG:  checkpoint complete: wrote 27 buffers (0.2%); 0 WAL file(s) added, 0 removed, 0 recycled; write=2.610 s, sync=0.004 s, total=2.621 s; sync files=25, longest=0.003 s, average=0.001 s; distance=41 kB, estimate=41 kB; lsn=0/1D9C5D8, redo lsn=0/1D9C5A0



# 2 - corrigir salvar cartão ao realizar uma compra []

no projeto store quando um cliente faz uma compra e marca opção de salvar cartão o cartão não esta ficando salva no perfil do usuario.

## erros possiveis
riação de token errado.
filtro para não consulta cartão de outras lojas feita de maneira errada.
tabela que contem token inexistente.
confitro com codigo legado.



# 3 - erro modal categoria []

no projeto store o modal de categorias esta selecionando todas as categorias não esta servindo de filtro, erro visual pois todas ficam selecionadas, e filtra por todas as categorias.
caso tenha dificuldade de encontra o erro busque exemplos de um funcionamento correto na branch aruanda_versão_v0.2.

console_erro: FilterSidebar.tsx:45 Warning: Each child in a list should have a unique "key" prop.

Check the render method of `FilterSidebar`. See https://reactjs.org/link/warning-keys for more information.
    at li
    at FilterSidebar (http://localhost:5173/src/components/FilterSidebar.tsx:4:3)
    at div
    at ShopPage (http://localhost:5173/src/pages/ShopPage.tsx:14:43)
    at RenderedRoute (http://localhost:5173/node_modules/.vite/deps/react-router-dom.js?v=eb90e927:6397:26)
    at Routes (http://localhost:5173/node_modules/.vite/deps/react-router-dom.js?v=eb90e927:7258:3)
    at Suspense
    at main
    at div
    at AppContent (http://localhost:5173/src/App.tsx?t=1780086969126:103:83)
    at UIProvider (http://localhost:5173/src/context/UIContext.tsx?t=1780084432020:7:30)
    at FavoritesProvider (http://localhost:5173/src/context/FavoritesContext.tsx?t=1780084432020:6:37)
    at PaymentProvider (http://localhost:5173/src/context/PaymentContext.tsx?t=1780084432020:67:35)
    at Router (http://localhost:5173/node_modules/.vite/deps/react-router-dom.js?v=eb90e927:7188:13)
    at BrowserRouter (http://localhost:5173/node_modules/.vite/deps/react-router-dom.js?v=eb90e927:10402:3)
    at App (http://localhost:5173/src/App.tsx?t=1780086969126:532:3)
    at ToastProvider (http://localhost:5173/src/context/ToastContext.tsx:6:33)
    at _HelmetProvider (http://localhost:5173/node_modules/.vite/deps/react-helmet-async.js?v=eb90e927:624:5)
    at AppTree
    at GoogleOAuthProvider (http://localhost:5173/node_modules/.vite/deps/@react-oauth_google.js?v=eb90e927:44:32)


# 4 - corrigir erro de webhooks [-]

erro ao fazer test de webhook
mensagem de erro no painel do mercado livre:
O teste deste URL falhou, mas você pode tentar novamente.
Solicitação:

{

  action: "payment.updated",

  api_version: "v1",

  data: {"id":"123456"},

  date_created: "2021-11-01T02:02:02Z",

  id: "123456",

  live_mode: false,

  type: "payment",

  user_id: 53072959

}

Resposta:

400 - Error

Descrição:

Não é possível processar a requisição devido a um erro.
Recomendamos que você verifique se seu servidor aceita o formato de requisição enviado pelo Mercado Pago.

realizar test curl https://api.srv1710396.hstgr.cloud/api/webhooks/mercadopago
e realizar test curl local antes http://localhost:8000/api/webhooks/mercadopago

# 5 - modificar o local do parcelamento []

no projeto store o seletor de parcelamento esta sendo exibido abaixo do formulario de pagamento, ele deve fica entre valor total e campo de adicionar o cupon, o valor total deve ser atualizado com valor total do parcelamento.

# remover consoles log, logs de debug, nos 3 projetos.