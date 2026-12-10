package com.example.condidat.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Atelier 2 : le microservice Candidat est un OAuth2 Resource Server.
 * Il valide les tokens JWT emis par Keycloak et applique les roles (user / admin)
 * via @PreAuthorize (voir CandidatController).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** Client Keycloak dont on lit les roles (resource_access.<client>.roles). */
    private static final String CLIENT_ID = "candidat-service";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Actuator et documentation OpenAPI restent accessibles
                        .requestMatchers("/actuator/**", "/v3/api-docs/**",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Toutes les autres requetes necessitent un token valide
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /**
     * Keycloak place les roles dans le JWT (realm_access.roles et/ou
     * resource_access.candidat-service.roles). Spring ne les lit pas par defaut :
     * on les transforme en authorities ROLE_user / ROLE_admin.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::extractAuthorities);
        return converter;
    }

    private static Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");

        Stream<String> realmRoles = rolesOf(realmAccess);
        Stream<String> clientRoles = resourceAccess == null
                ? Stream.empty()
                : rolesOf(castMap(resourceAccess.get(CLIENT_ID)));

        return Stream.concat(realmRoles, clientRoles)
                .distinct()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object value) {
        return value instanceof Map<?, ?> ? (Map<String, Object>) value : null;
    }

    @SuppressWarnings("unchecked")
    private static Stream<String> rolesOf(Map<String, Object> access) {
        if (access == null || !(access.get("roles") instanceof List<?> roles)) {
            return Stream.empty();
        }
        return ((List<Object>) roles).stream().map(String::valueOf);
    }
}
