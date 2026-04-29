package com.atelie.ecommerce.infrastructure.security;

import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.security.UserPrincipal;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class TokenProvider {

	@Value("${app.security.jwt.secret}")
	private String secret;

	// ENV: JWT_EXPIRATION_MS (ex: 86400000)
	@Value("${app.security.jwt.expiration-ms}")
	private long expirationMs;

	// ENV: JWT_ROLES_CLAIM (default "roles")
	@Value("${app.security.jwt.roles-claim}")
	private String rolesClaim;

	private Key signingKey;

@PostConstruct
 	public void initializeTokenProvider() {
 		this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
 	}

 	public void initialize() {
 		initializeTokenProvider();
 	}

	public String generateToken(Authentication authentication) {
		UserDetails userPrincipal = (UserDetails) authentication.getPrincipal();

		List<String> roles = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

		var builder = Jwts.builder().setSubject(userPrincipal.getUsername()).setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + expirationMs)).claim(rolesClaim, roles);

    if (userPrincipal instanceof UserPrincipal principal) {
      builder.claim("uid", principal.getId());
      builder.claim("name", principal.getTitle());
      builder.claim("photoUrl", principal.getPhotoUrl());
      builder.claim("subscribedNewsletter", principal.isSubscribedNewsletter());
    }

		return builder.signWith(signingKey, SignatureAlgorithm.HS256).compact();
	}

	public String getUsernameFromToken(String token) {
		return getClaimFromToken(token, Claims::getSubject);
	}

	public List<String> getRolesFromToken(String token) {
		Claims claims = getAllClaims(token);
		Object rawRoles = claims.get(rolesClaim);

if (rawRoles == null)
      return List.of();

    if (rawRoles instanceof List<?>) {
      return ((List<?>) rawRoles).stream().map(String::valueOf).toList();
		}

		// fallback seguro (se vier string única)
		return List.of(String.valueOf(rawRoles));
	}

	public boolean validateTokenBasic(String token) {
		// parse valida assinatura; expiração validamos abaixo
		getAllClaims(token);
		return !isTokenExpired(token);
	}

	public boolean validateTokenWithUserDetails(String token, UserDetails userDetails) {
		final String username = getUsernameFromToken(token);
		return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
	}

	private Claims getAllClaims(String token) {
		return Jwts.parserBuilder().setSigningKey(signingKey).build().parseClaimsJws(token).getBody();
	}

	public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
		final Claims claims = getAllClaims(token);
		return claimsResolver.apply(claims);
	}

	private boolean isTokenExpired(String token) {
		final Date expiration = getClaimFromToken(token, Claims::getExpiration);
		return expiration.before(new Date());
	}
}
