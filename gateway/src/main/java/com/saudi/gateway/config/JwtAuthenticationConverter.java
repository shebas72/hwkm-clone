package com.saudi.gateway.config;

import com.saudi.common.security.KeycloakRoleConverter;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;

public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final KeycloakRoleConverter keycloakRoleConverter;

    public JwtAuthenticationConverter(KeycloakRoleConverter keycloakRoleConverter) {
        this.keycloakRoleConverter = keycloakRoleConverter;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = keycloakRoleConverter.convert(jwt);
        String principalClaim = jwt.getClaimAsString("preferred_username"); // Or "sub" for user ID
        return new UsernamePasswordAuthenticationToken(principalClaim, jwt, authorities);
    }
}