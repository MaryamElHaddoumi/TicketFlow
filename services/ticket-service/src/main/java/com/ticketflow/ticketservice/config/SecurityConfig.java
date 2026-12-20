package com.ticketflow.ticketservice.config;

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
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${ticket.security.enabled:true}") boolean securityEnabled) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!securityEnabled) {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
            return http.build();
        }

        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/info"
                        ).permitAll()

                        // Non-PII ticket verification check
                        .requestMatchers(HttpMethod.GET,
                                "/api/tickets/code/*/verify",
                                "/api/v1/tickets/code/*/verify"
                        ).permitAll()

                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST,
                                "/api/tickets/*/use",
                                "/api/v1/tickets/*/use"
                        ).hasAnyRole("ADMIN", "ORGANIZER")

                        .requestMatchers(HttpMethod.GET,
                                "/api/tickets",
                                "/api/v1/tickets"
                        ).hasAnyRole("ADMIN", "ORGANIZER")

                        .requestMatchers(
                                "/api/tickets/**",
                                "/api/v1/tickets/**"
                        ).hasAnyRole("USER", "CUSTOMER", "ORGANIZER", "ADMIN")

                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakAndCustomRolesConverter());
        return converter;
    }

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

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:http://localhost:8190/realms/ticketflow}") String issuerUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:}") String jwkSetUri,
            @Value("${ticket.security.accepted-issuers:}") String acceptedIssuers,
            @Value("${ticket.security.audience:}") String expectedAudience) {

        NimbusJwtDecoder decoder = (jwkSetUri != null && !jwkSetUri.isBlank())
                ? NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build()
                : NimbusJwtDecoder.withJwkSetUri(issuerUri + "/protocol/openid-connect/certs").build();

        Set<String> validIssuers = new LinkedHashSet<>();
        if (issuerUri != null && !issuerUri.isBlank()) {
            validIssuers.add(issuerUri.trim());
        }
        if (acceptedIssuers != null && !acceptedIssuers.isBlank()) {
            for (String iss : acceptedIssuers.split(",")) {
                if (!iss.isBlank()) validIssuers.add(iss.trim());
            }
        }

        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(JwtValidators.createDefault());
        validators.add(jwt -> {
            String tokenIssuer = jwt.getIssuer() != null ? jwt.getIssuer().toString() : null;
            if (tokenIssuer != null && validIssuers.contains(tokenIssuer)) {
                return OAuth2TokenValidatorResult.success();
            }
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Unexpected token issuer", null));
        });

        if (expectedAudience != null && !expectedAudience.isBlank()) {
            validators.add(jwt -> {
                List<String> audiences = jwt.getAudience();
                if (audiences != null && audiences.contains(expectedAudience)) {
                    return OAuth2TokenValidatorResult.success();
                }
                if (expectedAudience.equals(jwt.getClaimAsString("azp"))) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Required audience is missing", null));
            });
        }

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }
}
