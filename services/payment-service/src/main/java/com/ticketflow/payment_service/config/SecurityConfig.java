package com.ticketflow.payment_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.*;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info"
                        ).permitAll()

                        // Webhook callbacks are authenticated via HMAC-SHA256 signature inside the controller/service
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments/webhooks/**",
                                "/api/v1/payments/webhooks/**"
                        ).permitAll()

                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).hasRole("ADMIN")

                        // Clients can initiate, view their own, simulate (demo only), and cancel payments
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments",
                                "/api/v1/payments",
                                "/api/payments/*/simulate",
                                "/api/v1/payments/*/simulate",
                                "/api/payments/*/cancel",
                                "/api/v1/payments/*/cancel"
                        ).hasAnyRole("USER", "CUSTOMER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/payments/me",
                                "/api/v1/payments/me",
                                "/api/payments/booking/**",
                                "/api/v1/payments/booking/**",
                                "/api/payments/*",
                                "/api/v1/payments/*"
                        ).hasAnyRole("USER", "CUSTOMER", "ADMIN")

                        // Administrative operations: full listing, attempts history, refunds
                        .requestMatchers(
                                "/api/payments",
                                "/api/payments/**",
                                "/api/v1/payments",
                                "/api/v1/payments/**"
                        ).hasRole("ADMIN")

                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakAndCustomRolesConverter());
        return converter;
    }

    /**
     * Extracts roles from both Keycloak standard `realm_access.roles` and flat `roles` claim.
     */
    static class KeycloakAndCustomRolesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
        @Override
        public Collection<GrantedAuthority> convert(Jwt jwt) {
            Set<String> roles = new LinkedHashSet<>();

            Object flatRoles = jwt.getClaim("roles");
            if (flatRoles instanceof Collection<?> col) {
                for (Object r : col) {
                    if (r != null) roles.add(r.toString());
                }
            }

            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> map) {
                Object realmRoles = map.get("roles");
                if (realmRoles instanceof Collection<?> col) {
                    for (Object r : col) {
                        if (r != null) roles.add(r.toString());
                    }
                }
            }

            List<GrantedAuthority> authorities = new ArrayList<>();
            for (String role : roles) {
                String normalized = role.startsWith("ROLE_") ? role : "ROLE_" + role.toUpperCase(Locale.ROOT);
                authorities.add(new SimpleGrantedAuthority(normalized));
            }
            return authorities;
        }
    }

    /**
     * Custom JwtDecoder supporting separate JWK Set URI (for Docker internal networking),
     * optional extra accepted issuers, and optional audience/azp enforcement.
     */
    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:http://localhost:8190/realms/ticketflow}") String issuerUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:}") String jwkSetUri,
            @Value("${payment.security.accepted-issuers:}") String acceptedIssuers,
            @Value("${payment.security.audience:}") String expectedAudience) {

        NimbusJwtDecoder decoder = (jwkSetUri != null && !jwkSetUri.isBlank())
                ? NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build()
                : JwtDecoders.fromIssuerLocation(issuerUri);

        Set<String> validIssuers = new LinkedHashSet<>();
        if (issuerUri != null && !issuerUri.isBlank()) {
            validIssuers.add(issuerUri.trim());
        }
        if (acceptedIssuers != null && !acceptedIssuers.isBlank()) {
            for (String iss : acceptedIssuers.split(",")) {
                if (!iss.isBlank()) {
                    validIssuers.add(iss.trim());
                }
            }
        }

        OAuth2TokenValidator<Jwt> defaultValidator = JwtValidators.createDefault();
        OAuth2TokenValidator<Jwt> issuerValidator = jwt -> {
            String tokenIssuer = jwt.getIssuer() != null ? jwt.getIssuer().toString() : null;
            if (tokenIssuer != null && validIssuers.contains(tokenIssuer)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Unexpected token issuer", null));
        };

        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(defaultValidator);
        validators.add(issuerValidator);

        if (expectedAudience != null && !expectedAudience.isBlank()) {
            OAuth2TokenValidator<Jwt> audienceValidator = jwt -> {
                List<String> audiences = jwt.getAudience();
                if (audiences != null && audiences.contains(expectedAudience)) {
                    return OAuth2TokenValidatorResult.success();
                }
                // Also accept Keycloak azp (authorized party) for public SPA clients
                String azp = jwt.getClaimAsString("azp");
                if (expectedAudience.equals(azp)) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Required audience is missing", null));
            };
            validators.add(audienceValidator);
        }

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }
}
