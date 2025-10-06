package com.saudi.authserver.config;

import lombok.Getter;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Authentication token for password grant type, holding user and client details.
 */
public class OAuth2PasswordAuthenticationToken extends org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken {

    @Getter
    private final String username;
    private final String password;
    @Getter
    private final OAuth2AccessToken accessToken;
    @Getter
    private final OAuth2RefreshToken refreshToken;
    @Getter
    private final Set<String> scopes;

    // Constructor for initial authentication request
    public OAuth2PasswordAuthenticationToken(String username, String password,
                                             String clientId, Set<String> scopes) {
        super(null, ClientAuthenticationMethod.CLIENT_SECRET_BASIC, null, null);
        this.username = username;
        this.password = password;
        this.accessToken = null;
        this.refreshToken = null;
        this.scopes = Collections.unmodifiableSet(scopes != null ? scopes : Collections.emptySet());
        setDetails(Map.of("client_id", clientId)); // Store clientId for provider
    }

    // Constructor for authenticated response
    public OAuth2PasswordAuthenticationToken(Authentication userPrincipal,
                                             RegisteredClient registeredClient,
                                             OAuth2AccessToken accessToken,
                                             OAuth2RefreshToken refreshToken,
                                             Set<String> scopes) {
        super(registeredClient.getClientId(), ClientAuthenticationMethod.CLIENT_SECRET_BASIC, userPrincipal, null);
        this.username = userPrincipal.getName();
        this.password = null;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.scopes = Collections.unmodifiableSet(scopes != null ? scopes : Collections.emptySet());
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return password;
    }

    @Override
    public Object getPrincipal() {
        return username;
    }
}