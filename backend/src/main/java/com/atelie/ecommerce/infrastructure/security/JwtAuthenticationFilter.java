package com.atelie.ecommerce.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenProvider tokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final Environment env;

    public JwtAuthenticationFilter(TokenProvider tokenProvider,
            CustomUserDetailsService userDetailsService,
            Environment env) {
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
        this.env = env;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {

        String token = null;

        // 1. Tentar ler do Cookie (HttpOnly)
        if (request.getCookies() != null) {
            String appId = request.getHeader("X-App-ID");
            jakarta.servlet.http.Cookie customerCookie = null;
            jakarta.servlet.http.Cookie adminCookie = null;
            jakarta.servlet.http.Cookie genericCookie = null;

            for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
                String name = cookie.getName();
                if ("auth_token_customer".equals(name)) customerCookie = cookie;
                else if ("auth_token_admin".equals(name)) adminCookie = cookie;
                else if ("auth_token".equals(name)) genericCookie = cookie;
            }

            // Seleção estrita baseada no App-ID para evitar Cross-App Cookie Leak
            if ("dashboard".equalsIgnoreCase(appId)) {
                token = adminCookie != null ? adminCookie.getValue() : null;
            } else if ("store".equalsIgnoreCase(appId)) {
                token = customerCookie != null ? customerCookie.getValue() : null;
            } else {
                // Fallback ou ausência de App-ID
                if (adminCookie != null && customerCookie != null) {
                    logger.warn("Ambiguous authentication: both customer and admin cookies present without X-App-ID header. Defaulting to Admin for safety.");
                    token = adminCookie.getValue();
                } else if (adminCookie != null) {
                    token = adminCookie.getValue();
                } else if (customerCookie != null) {
                    token = customerCookie.getValue();
                } else if (genericCookie != null) {
                    token = genericCookie.getValue();
                }
            }
        }

        // 2. Fallback para Header (Mobile / Terceiros)
        if (token == null || token.isBlank()) {
            String header = request.getHeader("Authorization");
            if (header != null && header.startsWith("Bearer ")) {
                token = header.substring(7);
            }
        }

        if (token == null || token.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        String username;
        try {
            username = tokenProvider.getUsernameFromToken(token);
        } catch (Exception e) {
            logger.warn("Invalid JWT: " + e.getMessage());
            chain.doFilter(request, response);
            return;
        }

        if (username == null || SecurityContextHolder.getContext().getAuthentication() != null) {
            chain.doFilter(request, response);
            return;
        }

        boolean useClaimRoles = Boolean.parseBoolean(env.getProperty("JWT_USE_CLAIM_ROLES", "true"));

        try {
            if (useClaimRoles) {
                List<String> roles = tokenProvider.getRolesFromToken(token);

                // Só aplica stateless se o token realmente tiver roles
                if (!roles.isEmpty() && tokenProvider.validateTokenBasic(token)) {
                    var authorities = roles.stream()
                            .map(SimpleGrantedAuthority::new)
                            .toList();

                    String uid = tokenProvider.getClaimFromToken(token, claims -> claims.get("uid", String.class));
                    String name = tokenProvider.getClaimFromToken(token, claims -> claims.get("name", String.class));
                    String photoUrl = tokenProvider.getClaimFromToken(token, claims -> claims.get("photoUrl", String.class));
                    Boolean subscribedNewsletter = tokenProvider.getClaimFromToken(token, claims -> claims.get("subscribedNewsletter", Boolean.class));
                    if (subscribedNewsletter == null) subscribedNewsletter = false;

                    if (uid != null && name != null) {
                        UserDetails principal = UserPrincipal.create(uid, name, username, photoUrl, authorities, subscribedNewsletter);
                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(principal,
                                null, authorities);

                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);

                        chain.doFilter(request, response);
                        return;
                    }
                    // Se UID ou Name faltarem no token, cai no fallback abaixo (loadUserByUsername)
                    // para garantir que sempre teremos um UserPrincipal com ID.
                }
            }

            // Fallback: modo carregamento via DB (garante UserPrincipal completo)
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            if (tokenProvider.validateTokenWithUserDetails(token, userDetails)) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(userDetails,
                        null, userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }

        } catch (Exception e) {
            logger.error("JWT validation failed", e);
        }

        chain.doFilter(request, response);
    }
}
