package com.example.nisstyriapluspes.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.sql.Statement;

@Component
@Order(10)
@ConditionalOnProperty(
        name = "app.seed.enabled",
        havingValue = "true"
)
public class SampleDataInitializer implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(SampleDataInitializer.class);

    private static final String SAMPLE_DATA_PATH = "db/sample-data.sql";

    private final JdbcTemplate jdbcTemplate;

    public SampleDataInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        ClassPathResource resource = new ClassPathResource(SAMPLE_DATA_PATH);
        if (!resource.exists()) {
            log.warn("Sample data script {} not found, skipping.", SAMPLE_DATA_PATH);
            return;
        }

        String sql = resource.getContentAsString(StandardCharsets.UTF_8);
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }
            return null;
        });

        log.info("Rich fictional sample data synchronized from {}.", SAMPLE_DATA_PATH);
    }
}
