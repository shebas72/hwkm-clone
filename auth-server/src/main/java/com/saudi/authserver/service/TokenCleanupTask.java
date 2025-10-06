package com.saudi.authserver.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class TokenCleanupTask {
    private final JdbcTemplate jdbcTemplate;

    public TokenCleanupTask(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = new JdbcTemplate(jdbcTemplate.getDataSource());
    }

    @Scheduled(fixedRate = 3600000) // Run hourly
    public void cleanupExpiredTokens() {
        jdbcTemplate.update("DELETE FROM oauth2_authorization WHERE access_token_expires_at < ?", new java.sql.Timestamp(System.currentTimeMillis()));
    }
}
