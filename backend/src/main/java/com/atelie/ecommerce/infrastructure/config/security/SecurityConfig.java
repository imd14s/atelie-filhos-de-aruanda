package com.atelie.ecommerce.infrastructure.config.security;

import com.atelie.ecommerce.infrastructure.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletResponse;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final Environment env;

    public SecurityConfig(JwtAuthenticationFilter jwtFilter, Environment env) {
        this.jwtFilter = jwtFilter;
        this.env = env;
    }

    /**
     * Metodologia: Spring Security 6 + Stateless JWT
     *
     * - CORS: configurável por ENV (prod-friendly)
     * - CSRF: desligado (API REST stateless)
     * - Session: STATELESS (JWT)
     * - AuthZ: Least privilege (público só o que precisa)
     * - Filter: JWT antes do UsernamePasswordAuthenticationFilter
     * - Errors: 401/403 padronizados para frontend/integrações
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // CORS (API consumida por front separado)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // CSRF não faz sentido em API stateless (não usa cookie de sessão)
                .csrf(csrf -> csrf.disable())

                // Sem sessão no servidor
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Tratamento REST de erro de auth
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(restAuthenticationEntryPoint())
                        .accessDeniedHandler(restAccessDeniedHandler()))

                // Regras de autorização (Least Privilege)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/blog/**").permitAll()

                        // Documentação (Swagger/OpenAPI)
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()

		// Links públicos e Blog (devem vir SEMPRE antes de regras que exigem autenticação)
		.requestMatchers(HttpMethod.GET, "/api/blog/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/catalog/reviews/product/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/reviews/product/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/config/public/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/media/public/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/local-media/**").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/health").permitAll()

                        // Documentos: validação pública de CPF/CNPJ
                        .requestMatchers("/api/documents/**").permitAll()

                        // Auth: o login e retorno do google devem ser públicos
                        .requestMatchers("/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/verify").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/verification-codes/resend").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/sessions/google").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/google").permitAll()
                        .requestMatchers("/api/auth/password-reset/**").permitAll()
                        
                        // Webhooks (devem ser públicos para receber notificações de provedores)
                        .requestMatchers("/api/webhooks/**").permitAll()
                        
                        // Proteções específicas
                        .requestMatchers("/api/auth/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/subscription-plans/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/subscription-plans/*/calculate").permitAll()

                        // Carrinho: exige ROLE_CUSTOMER
                        .requestMatchers("/api/cart/**").hasAnyAuthority("ROLE_CUSTOMER", "ROLE_ADMIN", "ROLE_EMPLOYEE")
                        
                        // Checkout: exige ROLE_CUSTOMER
                        .requestMatchers("/api/checkout/**").hasAnyAuthority("ROLE_CUSTOMER", "ROLE_ADMIN", "ROLE_EMPLOYEE")
                        .requestMatchers("/api/shipping/quotes").permitAll()
                        .requestMatchers("/api/shipping/**").hasAnyAuthority("ROLE_CUSTOMER", "ROLE_ADMIN", "ROLE_EMPLOYEE")
                        .requestMatchers(HttpMethod.POST, "/api/newsletter/subscriptions").authenticated()
                        .requestMatchers("/api/newsletter/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/contact").permitAll()

                        // Recursos do Usuário (exigem ROLE_CUSTOMER)
                        .requestMatchers("/api/questions/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/catalog/reviews/product/**").permitAll()
                        .requestMatchers("/api/catalog/reviews/**").authenticated()
                        .requestMatchers("/api/catalog/coupons/**").authenticated()
                        .requestMatchers("/api/favorites/**").hasAnyAuthority("ROLE_CUSTOMER", "ROLE_ADMIN", "ROLE_EMPLOYEE")
                        .requestMatchers("/api/history/**").hasAnyAuthority("ROLE_CUSTOMER", "ROLE_ADMIN", "ROLE_EMPLOYEE")
                        .requestMatchers("/api/product-subscriptions/**").authenticated() // Granular RBAC em cada método via @PreAuthorize

		// Marketing e Analytics (Refatorados na Fase 6 - Batch 1)
		.requestMatchers(HttpMethod.POST, "/api/analytics/events").permitAll()
		.requestMatchers(HttpMethod.GET, "/api/analytics/**").hasAnyRole("ADMIN", "EMPLOYEE")
		.requestMatchers("/api/marketing/**").authenticated()
		.requestMatchers("/api/analytics-settings/**").authenticated()
		.requestMatchers("/api/abandoned-carts/**").authenticated()
		
		// Affiliate Program
		.requestMatchers(HttpMethod.POST, "/api/affiliate/apply").authenticated()
		.requestMatchers("/api/affiliate/**").authenticated() // Granular RBAC via @PreAuthorize ('AFFILIATE')

                        // Admin: exige ADMIN ou EMPLOYEE
                        .requestMatchers("/api/admin/**").hasAnyAuthority("ROLE_ADMIN", "ROLE_EMPLOYEE")
                        .requestMatchers("/api/dashboard/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/subscription-plans/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/subscription-plans/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/subscription-plans/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/subscription-plans/**").hasRole("ADMIN")
                        .requestMatchers("/api/inventory/**").hasRole("ADMIN")

                        // Demais rotas: autenticado
                        .anyRequest().authenticated())

                // Boas práticas básicas de headers
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .contentTypeOptions(Customizer.withDefaults())
                        .xssProtection(xss -> xss.disable())
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'self'; script-src 'self' https://sdk.mercadopago.com; "
                            + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; "
                            + "font-src 'self' https://fonts.gstatic.com; "
                            + "img-src 'self' data: https: blob:; "
                            + "connect-src 'self' https://api.mercadopago.com https://sdk.mercadopago.com; "
                            + "frame-src https://www.mercadopago.com.br"
                        )))

                // JWT filter (antes do filtro padrão de login)
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Metodologia: Externalized Config (12-factor)
     *
     * Variáveis suportadas:
     * - CORS_ALLOWED_ORIGINS: lista separada por vírgula (ex:
     * https://site.com,https://admin.site.com)
     * - CORS_ALLOWED_ORIGIN_PATTERNS: patterns (ex: https://*.site.com)
     *
     * Observação importante:
     * - Se allowCredentials=true, você NÃO pode usar "*" em allowedOrigins.
     * - Para múltiplos subdomínios, prefira allowedOriginPatterns.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        String originsRaw = env.getProperty("CORS_ALLOWED_ORIGINS", "");
        String patternsRaw = env.getProperty("CORS_ALLOWED_ORIGIN_PATTERNS", "");

        List<String> allowedOrigins = splitCsv(originsRaw);
        List<String> allowedOriginPatterns = splitCsv(patternsRaw);

        CorsConfiguration config = new CorsConfiguration();

        if (!allowedOriginPatterns.isEmpty()) {
            config.setAllowedOriginPatterns(allowedOriginPatterns);
        } else if (!allowedOrigins.isEmpty()) {
            config.setAllowedOrigins(allowedOrigins);
        } else {
            // Fallback seguro para desenvolvimento local se ENV não estiver definida
            config.setAllowedOrigins(List.of(
                "http://localhost:3000", 
                "http://localhost:5173",
                "http://127.0.0.1:3000",
                "http://127.0.0.1:5173"
            ));
        }

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));

        // Se o front envia Authorization: Bearer, é bom expor alguns headers
        config.setExposedHeaders(List.of("Authorization", "Location"));

        // Se você usa cookies no futuro, ok; se não usa, pode setar false.
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return source;
    }

    /**
     * 401 (não autenticado) em formato simples.
     * Pode evoluir para JSON padronizado do seu ExceptionHandler global.
     */
    @Bean
    public AuthenticationEntryPoint restAuthenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Não Autenticado\",\"status\":401,\"detail\":\"Autenticação necessária para acessar este recurso\",\"instance\":\"" + request.getRequestURI() + "\"}");
        };
    }

    /**
     * 403 (autenticado sem permissão) em formato simples.
     */
    @Bean
    public AccessDeniedHandler restAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Acesso Negado\",\"status\":403,\"detail\":\"Você não tem permissão para acessar este recurso\",\"instance\":\"" + request.getRequestURI() + "\"}");
        };
    }

    private static List<String> splitCsv(String raw) {
        if (raw == null || raw.isBlank())
            return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }
}
