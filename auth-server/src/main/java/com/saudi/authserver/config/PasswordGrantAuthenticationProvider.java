package com.saudi.authserver.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.context.AuthorizationServerContextHolder;
import org.springframework.security.oauth2.server.authorization.token.DefaultOAuth2TokenContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.util.Assert;

import java.util.Map;
import java.util.Set;

/**
 * Custom AuthenticationProvider to handle the OAuth2 Password Grant type.
 * Authenticates user credentials and issues access/refresh tokens.
 */
@Slf4j
public class PasswordGrantAuthenticationProvider implements org.springframework.security.authentication.AuthenticationProvider {

    private final AuthenticationManager authenticationManager;
    private final OAuth2AuthorizationService authorizationService;
    private final OAuth2TokenGenerator<? extends OAuth2Token> tokenGenerator;
    private final RegisteredClientRepository registeredClientRepository;

    public PasswordGrantAuthenticationProvider(
            AuthenticationManager authenticationManager,
            OAuth2AuthorizationService authorizationService,
            OAuth2TokenGenerator<? extends OAuth2Token> tokenGenerator,
            RegisteredClientRepository registeredClientRepository) {
        this.authenticationManager = authenticationManager;
        this.authorizationService = authorizationService;
        this.tokenGenerator = tokenGenerator;
        this.registeredClientRepository = registeredClientRepository;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        OAuth2PasswordAuthenticationToken passwordAuth = (OAuth2PasswordAuthenticationToken) authentication;
        Map<String, Object> details = (Map<String, Object>) passwordAuth.getDetails();

        String clientId = (String) details.get("client_id");
        RegisteredClient client = registeredClientRepository.findByClientId(clientId);
        if (client == null) {
            throw new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_CLIENT);
        }

        if (!client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.PASSWORD)) {
            throw new OAuth2AuthenticationException(OAuth2ErrorCodes.UNAUTHORIZED_CLIENT);
        }

        Authentication userAuth;
        try {
            userAuth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(passwordAuth.getUsername(), passwordAuth.getCredentials())
            );
        } catch (AuthenticationException ex) {
            log.warn("User authentication failed for {}", passwordAuth.getUsername());
            throw new OAuth2AuthenticationException(new OAuth2Error(
                    OAuth2ErrorCodes.INVALID_GRANT, ex.getMessage(),null));
        }

        Set<String> allowedScopes = client.getScopes();
        Set<String> requestedScopes = passwordAuth.getScopes();
        if (!requestedScopes.isEmpty() && !allowedScopes.containsAll(requestedScopes)) {
            throw new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_SCOPE);
        }

        // Access token context
        OAuth2TokenContext accessContext = DefaultOAuth2TokenContext.builder()
                .registeredClient(client)
                .principal(userAuth)
                .authorizationServerContext(AuthorizationServerContextHolder.getContext())
                .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                .tokenType(OAuth2TokenType.ACCESS_TOKEN)
                .authorizedScopes(requestedScopes)
                .build();

        OAuth2AccessToken accessToken = (OAuth2AccessToken) tokenGenerator.generate(accessContext);
        if (accessToken == null) {
            throw new OAuth2AuthenticationException(new OAuth2Error(
                    OAuth2ErrorCodes.SERVER_ERROR, "Failed to generate access token",null));
        }

        // Refresh token (optional)
        OAuth2RefreshToken refreshToken = null;
        if (client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.REFRESH_TOKEN)) {
            OAuth2TokenContext refreshContext = DefaultOAuth2TokenContext.builder()
                    .registeredClient(client)
                    .principal(userAuth)
                    .authorizationServerContext(AuthorizationServerContextHolder.getContext())
                    .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                    .tokenType(OAuth2TokenType.REFRESH_TOKEN)
                    .authorizedScopes(requestedScopes)
                    .build();

            refreshToken = (OAuth2RefreshToken) tokenGenerator.generate(refreshContext);
        }

        // Save authorization for token revocation and introspection
        OAuth2Authorization authorization = OAuth2Authorization.withRegisteredClient(client)
                .principalName(userAuth.getName())
                .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                .authorizedScopes(requestedScopes)
                .token(accessToken)
                .refreshToken(refreshToken)
                .build();

        authorizationService.save(authorization);

        return new OAuth2PasswordAuthenticationToken(userAuth, client, accessToken, refreshToken, requestedScopes);
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return OAuth2PasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
