package com.saudi.authserver.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.oauth2.server.authorization.token.*;
import org.springframework.security.web.SecurityFilterChain;

import javax.sql.DataSource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.math.BigInteger;
import java.security.*;
import java.security.cert.Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.Arrays;
import java.util.Date;
import java.util.UUID;

/**
 * Full configuration for Spring Authorization Server, providing JWT signing keys,
 * token generator, registered client repository, and authorization service.
 */
@Slf4j
@Configuration
public class AuthorizationServerConfig {

    private final AuthServerProperties properties;
    private final PasswordEncoder passwordEncoder;

    public AuthorizationServerConfig(AuthServerProperties properties, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    public JWKSource<SecurityContext> jwkSource() {
        KeyPair keyPair = rsaKeyPair();
        RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic();
        RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate();

        RSAKey rsaKey = new RSAKey.Builder(publicKey)
                .privateKey(privateKey)
                .keyID(UUID.randomUUID().toString())
                .build();

        return new ImmutableJWKSet<>(new JWKSet(rsaKey));
    }

    @Bean
    public KeyPair rsaKeyPair() {
        try {
            Security.addProvider(new BouncyCastleProvider());
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            String path = properties.getKeystore().getPath();
            String password = properties.getKeystore().getPassword();
            String alias = properties.getKeystore().getAlias();

            File file = new File(path);
            if (!file.exists()) {
                log.info("Creating keystore at {}", file.getAbsolutePath());
                file.getParentFile().mkdirs();

                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(2048);
                KeyPair pair = generator.generateKeyPair();

                keyStore.load(null, password.toCharArray());
                keyStore.setKeyEntry(alias, pair.getPrivate(), password.toCharArray(),
                        new Certificate[]{generateCertificate(pair)});
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    keyStore.store(fos, password.toCharArray());
                }
                return pair;
            }

            try (FileInputStream fis = new FileInputStream(file)) {
                keyStore.load(fis, password.toCharArray());
            }
            return new KeyPair(keyStore.getCertificate(alias).getPublicKey(),
                    (PrivateKey) keyStore.getKey(alias, password.toCharArray()));

        } catch (Exception e) {
            log.error("Failed to load RSA key pair", e);
            throw new IllegalStateException("Could not initialize RSA keys", e);
        }
    }

    private Certificate generateCertificate(KeyPair keyPair) throws Exception {
        X509v3CertificateBuilder certBuilder = new X509v3CertificateBuilder(
                new X500Name("CN=localhost"),
                BigInteger.valueOf(System.currentTimeMillis()),
                new Date(),
                new Date(System.currentTimeMillis() + 365L * 24 * 60 * 60 * 1000),
                new X500Name("CN=localhost"),
                SubjectPublicKeyInfo.getInstance(keyPair.getPublic().getEncoded())
        );
        X509CertificateHolder holder = certBuilder.build(
                new JcaContentSignerBuilder("SHA256WithRSA").setProvider("BC").build(keyPair.getPrivate()));
        return new JcaX509CertificateConverter().setProvider("BC").getCertificate(holder);
    }

    @Bean
    public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    @Bean
    public OAuth2TokenGenerator<?> tokenGenerator(JwtEncoder jwtEncoder) {
        JwtGenerator jwtGenerator = new JwtGenerator(jwtEncoder);
        jwtGenerator.setJwtCustomizer(ctx -> {
            if ("access_token".equals(ctx.getTokenType().getValue())) {
                ctx.getClaims().claim("roles",
                        ctx.getPrincipal().getAuthorities().stream().map(Object::toString).toList());
            }
        });
        return new DelegatingOAuth2TokenGenerator(
                jwtGenerator,
                new OAuth2RefreshTokenGenerator()
        );
    }

    @Bean
    public OAuth2AuthorizationService authorizationService(
            DataSource dataSource,
            RegisteredClientRepository clients) {
        return new JdbcOAuth2AuthorizationService(new JdbcTemplate(dataSource), clients);
    }

    @Bean
    public RegisteredClientRepository registeredClientRepository(
            DataSource dataSource) {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        JdbcRegisteredClientRepository repo = new JdbcRegisteredClientRepository(jdbc);

        if (repo.findByClientId(properties.getClient().getClientId()) == null) {
            RegisteredClient client = RegisteredClient.withId(UUID.randomUUID().toString())
                    .clientId(properties.getClient().getClientId())
                    .clientSecret(passwordEncoder.encode(properties.getClient().getClientSecret()))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.PASSWORD)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri(properties.getClient().getRedirectUri())
                    .scopes(scopes -> scopes.addAll(Arrays.asList(properties.getClient().getScopes())))
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                            .accessTokenTimeToLive(Duration.ofMinutes(properties.getToken().getAccessTokenTtlMinutes()))
                            .reuseRefreshTokens(true)
                            .refreshTokenTimeToLive(Duration.ofHours(properties.getToken().getRefreshTokenTtlHours()))
                            .build())
                    .build();
            repo.save(client);
            log.info("Registered default client: {}", properties.getClient().getClientId());
        }
        return repo;
    }

    @Bean
    public SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http) throws Exception {
        OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http);
        http.csrf(csrf -> csrf.disable());
        return http.build();
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings() {
        return AuthorizationServerSettings.builder()
                .issuer(properties.getIssuerUrl())
                .build();
    }
}
