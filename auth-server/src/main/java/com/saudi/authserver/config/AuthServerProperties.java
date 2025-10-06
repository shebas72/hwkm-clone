package com.saudi.authserver.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@ConfigurationProperties(prefix = "authserver")
public class AuthServerProperties {
    private String issuerUrl;
    private Keystore keystore = new Keystore();
    private Client client = new Client();
    private Token token = new Token();

    @Data
    public static class Keystore {
        private String path;
        private String password;
        private String alias;
    }

    @Data
    public static class Client {
        private String clientId;
        private String clientSecret;
        private String redirectUri;
        private String[] scopes;
    }

    @Data
    public static class Token {
        private long accessTokenTtlMinutes;
        private long refreshTokenTtlHours;
    }
}