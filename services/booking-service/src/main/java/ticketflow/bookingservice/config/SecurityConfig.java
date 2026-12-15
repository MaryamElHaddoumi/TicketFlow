package ticketflow.bookingservice.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain api(HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .sessionManagement(s -> s.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/bookings")
                    .hasRole("CUSTOMER")
                .requestMatchers(HttpMethod.GET, "/api/bookings")
                    .hasRole("ADMIN")
                .anyRequest().hasAnyRole("CUSTOMER", "ADMIN"))

            .oauth2ResourceServer(o -> o.jwt(
                j -> j.jwtAuthenticationConverter(keycloakConverter())
            ));

        return http.build();
    }

    private JwtAuthenticationConverter keycloakConverter() {

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Map<String, Object> realm =
                jwt.getClaim("realm_access");

            if (realm == null ||
                !(realm.get("roles") instanceof Collection<?> roles)) {

                return List.<GrantedAuthority>of();
            }

            return roles.stream()
                .map(role -> (GrantedAuthority)
                    new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        });

        return converter;
    }
}