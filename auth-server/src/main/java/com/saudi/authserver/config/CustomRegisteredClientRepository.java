package com.saudi.authserver.config;

import com.saudi.authserver.model.RegisteredClientEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Custom JDBC repository for managing RegisteredClient entities in oauth_clients table.
 */
public class CustomRegisteredClientRepository implements RegisteredClientRepository {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final AuthServerProperties properties;

    public CustomRegisteredClientRepository(DataSource dataSource, PasswordEncoder passwordEncoder,
                                            AuthServerProperties properties) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void save(RegisteredClient registeredClient) {
        jdbcTemplate.update("""
                INSERT INTO oauth_clients
                (id, client_id, client_secret, client_id_issued_at, authentication_methods,
                 grant_types, redirect_uris, scopes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                registeredClient.getId(),
                registeredClient.getClientId(),
                passwordEncoder.encode(registeredClient.getClientSecret()),
                registeredClient.getClientIdIssuedAt() != null ?
                        Timestamp.from(registeredClient.getClientIdIssuedAt()) : null,
                registeredClient.getClientAuthenticationMethods().stream()
                        .map(ClientAuthenticationMethod::getValue).collect(Collectors.joining(",")),
                registeredClient.getAuthorizationGrantTypes().stream()
                        .map(AuthorizationGrantType::getValue).collect(Collectors.joining(",")),
                StringUtils.collectionToCommaDelimitedString(registeredClient.getRedirectUris()),
                StringUtils.collectionToCommaDelimitedString(registeredClient.getScopes())
        );
    }

    @Override
    public RegisteredClient findById(String id) {
        List<RegisteredClientEntity> results = jdbcTemplate.query(
                "SELECT * FROM oauth_clients WHERE id = ?",
                (rs, row) -> mapEntity(rs),
                id
        );
        return results.isEmpty() ? null : toRegisteredClient(results.get(0));
    }

    @Override
    public RegisteredClient findByClientId(String clientId) {
        List<RegisteredClientEntity> results = jdbcTemplate.query(
                "SELECT * FROM oauth_clients WHERE client_id = ?",
                (rs, row) -> mapEntity(rs),
                clientId
        );
        return results.isEmpty() ? null : toRegisteredClient(results.get(0));
    }

    private RegisteredClientEntity mapEntity(java.sql.ResultSet rs) throws java.sql.SQLException {
        RegisteredClientEntity e = new RegisteredClientEntity();
        e.setId(rs.getString("id"));
        e.setClientId(rs.getString("client_id"));
        e.setClientSecret(rs.getString("client_secret"));
        e.setClientIdIssuedAt(rs.getTimestamp("client_id_issued_at") != null
                ? rs.getTimestamp("client_id_issued_at").toInstant() : null);
        e.setAuthenticationMethods(rs.getString("authentication_methods"));
        e.setGrantTypes(rs.getString("grant_types"));
        e.setRedirectUris(rs.getString("redirect_uris"));
        e.setScopes(rs.getString("scopes"));
        return e;
    }

    private RegisteredClient toRegisteredClient(RegisteredClientEntity e) {
        RegisteredClient.Builder builder = RegisteredClient.withId(e.getId())
                .clientId(e.getClientId())
                .clientSecret(e.getClientSecret())
                .clientIdIssuedAt(e.getClientIdIssuedAt());

        if (StringUtils.hasText(e.getAuthenticationMethods())) {
            Arrays.stream(e.getAuthenticationMethods().split(","))
                    .map(ClientAuthenticationMethod::new)
                    .forEach(builder::clientAuthenticationMethod);
        }

        if (StringUtils.hasText(e.getGrantTypes())) {
            Arrays.stream(e.getGrantTypes().split(","))
                    .map(AuthorizationGrantType::new)
                    .forEach(builder::authorizationGrantType);
        }

        if (StringUtils.hasText(e.getRedirectUris())) {
            builder.redirectUris(uris -> uris.addAll(Arrays.asList(e.getRedirectUris().split(","))));
        }

        if (StringUtils.hasText(e.getScopes())) {
            builder.scopes(scopes -> scopes.addAll(Arrays.asList(e.getScopes().split(","))));
        }

        return builder
                .clientSettings(ClientSettings.builder().requireAuthorizationConsent(false).build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                        .accessTokenTimeToLive(Duration.ofMinutes(properties.getToken().getAccessTokenTtlMinutes()))
                        .reuseRefreshTokens(true)
                        .refreshTokenTimeToLive(Duration.ofHours(properties.getToken().getRefreshTokenTtlHours()))
                        .build())
                .build();
    }
}
