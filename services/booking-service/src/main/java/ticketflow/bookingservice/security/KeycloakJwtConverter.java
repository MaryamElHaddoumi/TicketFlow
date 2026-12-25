package ticketflow.bookingservice.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Convertit un JWT Keycloak en {@link JwtAuthenticationToken}.
 *
 * Keycloak place les rôles dans :
 *   - {@code realm_access.roles}  → rôles du realm
 *   - {@code resource_access.<client_id>.roles} → rôles du client
 *
 * Ce convertisseur extrait les rôles du realm et les préfixe ROLE_
 * pour être compatible avec Spring Security {@code hasRole()}.
 */
public class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String REALM_ACCESS = "realm_access";
    private static final String ROLES        = "roles";

    private final JwtGrantedAuthoritiesConverter defaultConverter =
            new JwtGrantedAuthoritiesConverter();

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> standardAuthorities =
                defaultConverter.convert(jwt);

        Collection<GrantedAuthority> realmRoles = extractRealmRoles(jwt);

        Collection<GrantedAuthority> combined = Stream
                .concat(
                        standardAuthorities != null ? standardAuthorities.stream() : Stream.empty(),
                        realmRoles.stream()
                )
                .collect(Collectors.toSet());

        return new JwtAuthenticationToken(jwt, combined, jwt.getSubject());
    }

    @SuppressWarnings("unchecked")
    private Collection<GrantedAuthority> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap(REALM_ACCESS);
        if (realmAccess == null || !realmAccess.containsKey(ROLES)) {
            return Collections.emptyList();
        }

        List<String> roles = (List<String>) realmAccess.get(ROLES);
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .collect(Collectors.toList());
    }
}
