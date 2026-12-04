package com.aircargo.uldservice.infrastructure.config;

import com.aircargo.common.idempotency.JdbcIdempotencyService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class IdempotencyConfig {

    @Bean
    public JdbcIdempotencyService idempotencyService(JdbcTemplate jdbcTemplate) {
        return new JdbcIdempotencyService(jdbcTemplate, "uld.idempotency_record");
    }
}
