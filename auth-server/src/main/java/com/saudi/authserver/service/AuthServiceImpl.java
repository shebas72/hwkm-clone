package com.saudi.authserver.service;

import com.saudi.authserver.exception.BadRequestException;
import com.saudi.authserver.exception.UnauthorizedException;
import com.saudi.authserver.exception.ValidationException;
import com.saudi.authserver.model.AuthResponse;
import com.saudi.authserver.model.LoginRequest;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.context.AuthorizationServerContext;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.DefaultOAuth2TokenContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final RegisteredClientRepository registeredClientRepository;
    private final OAuth2AuthorizationService authorizationService;
    private final OAuth2TokenGenerator<? extends OAuth2Token> tokenGenerator;
    private final AuthorizationServerSettings authorizationServerSettings;

    @Override
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        String username = request.getUsername();
        String password = request.getPassword();
        if (username == null || password == null) {
            throw new ValidationException("Username and password are required");
        }

        Authentication userAuth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
        );

        RegisteredClient client = registeredClientRepository.findByClientId("hawkama-client");
        if (client == null) throw new BadRequestException("Client not registered");

        AuthorizationServerContext ctx = new AuthorizationServerContext() {
            @Override
            public String getIssuer() {
                return authorizationServerSettings.getIssuer();
            }

            @Override
            public AuthorizationServerSettings getAuthorizationServerSettings() {
                return authorizationServerSettings;
            }
        };

        // Access token
        DefaultOAuth2TokenContext accessContext = DefaultOAuth2TokenContext.builder()
                .registeredClient(client)
                .principal(userAuth)
                .tokenType(OAuth2TokenType.ACCESS_TOKEN)
                .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                .authorizedScopes(client.getScopes())
                .authorizationServerContext(ctx)
                .build();

        OAuth2Token generated = tokenGenerator.generate(accessContext);
        OAuth2AccessToken accessToken;
        if (generated instanceof Jwt jwt) {
            accessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                    jwt.getTokenValue(), jwt.getIssuedAt(), jwt.getExpiresAt(), client.getScopes());
        } else if (generated instanceof OAuth2AccessToken token) {
            accessToken = token;
        } else {
            throw new BadRequestException("Unable to generate access token");
        }

        // Refresh token
        OAuth2RefreshToken refreshToken = null;
        if (client.getAuthorizationGrantTypes().contains(AuthorizationGrantType.REFRESH_TOKEN)) {
            DefaultOAuth2TokenContext refreshContext = DefaultOAuth2TokenContext.builder()
                    .registeredClient(client)
                    .principal(userAuth)
                    .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                    .tokenType(OAuth2TokenType.REFRESH_TOKEN)
                    .authorizationGrant(userAuth)
                    .build();
            refreshToken = (OAuth2RefreshToken) tokenGenerator.generate(refreshContext);
        }

        // Persist
        OAuth2Authorization authorization = OAuth2Authorization.withRegisteredClient(client)
                .principalName(username)
                .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                .token(accessToken)
                .refreshToken(refreshToken)
                .build();

        authorizationService.save(authorization);
        setCookies(response, accessToken, refreshToken);

        return new AuthResponse(
                accessToken.getTokenValue(),
                refreshToken != null ? refreshToken.getTokenValue() : null,
                accessToken.getExpiresAt(),
                accessToken.getTokenType().getValue()
        );
    }

    @Override
    public Map<String, Object> logout(String cookieAccessToken, String authorizationHeader,
                                    Authentication authentication, HttpServletResponse response) {

        String accessToken = null;
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            accessToken = authorizationHeader.replace("Bearer ", "");
        } else if (cookieAccessToken != null) {
            accessToken = cookieAccessToken;
        }

        if (accessToken == null) throw new BadRequestException("Missing access token");

        OAuth2Authorization authorization = authorizationService.findByToken(accessToken, OAuth2TokenType.ACCESS_TOKEN);
        if (authorization == null) throw new BadRequestException("Invalid access token");

        String principalName = authentication.getName();
        if (!principalName.equals(authorization.getPrincipalName())) {
            throw new UnauthorizedException("Token does not belong to the authenticated user");
        }

        authorizationService.remove(authorization);
        clearCookies(response);
        Map<String, Object> resp = new HashMap<>();
        resp.put("access_status", "logout");
        return resp;
    }

    private void setCookies(HttpServletResponse response, OAuth2AccessToken accessToken, OAuth2RefreshToken refreshToken) {
        Cookie accessTokenCookie = new Cookie("access_token", accessToken.getTokenValue());
        accessTokenCookie.setHttpOnly(true);
        accessTokenCookie.setSecure(true);
        accessTokenCookie.setPath("/");
        accessTokenCookie.setMaxAge((int) Duration.between(Instant.now(), accessToken.getExpiresAt()).getSeconds());
        accessTokenCookie.setAttribute("SameSite", "Strict");
        response.addCookie(accessTokenCookie);

        if (refreshToken != null) {
            Cookie refreshTokenCookie = new Cookie("refresh_token", refreshToken.getTokenValue());
            refreshTokenCookie.setHttpOnly(true);
            refreshTokenCookie.setSecure(true);
            refreshTokenCookie.setPath("/");
            refreshTokenCookie.setMaxAge(3600);
            refreshTokenCookie.setAttribute("SameSite", "Strict");
            response.addCookie(refreshTokenCookie);
        }
    }

    private void clearCookies(HttpServletResponse response) {
        Cookie accessTokenCookie = new Cookie("access_token", null);
        accessTokenCookie.setMaxAge(0);
        accessTokenCookie.setPath("/");
        response.addCookie(accessTokenCookie);

        Cookie refreshTokenCookie = new Cookie("refresh_token", null);
        refreshTokenCookie.setMaxAge(0);
        refreshTokenCookie.setPath("/");
        response.addCookie(refreshTokenCookie);
    }
}
