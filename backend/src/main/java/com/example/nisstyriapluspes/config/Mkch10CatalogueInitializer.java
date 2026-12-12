package com.example.nisstyriapluspes.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
@ConditionalOnProperty(
        name = "app.catalogue.mkch10.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class Mkch10CatalogueInitializer implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(Mkch10CatalogueInitializer.class);

    private static final String CATALOGUE_PATH = "db/catalogues/mkch10.tsv";

    private static final String INSERT_SQL = """
            INSERT INTO diagnosis (
                code,
                name,
                chapter_code,
                chapter_name,
                parent_code,
                node_type,
                selectable
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (code) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public Mkch10CatalogueInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        ClassPathResource resource = new ClassPathResource(CATALOGUE_PATH);
        if (!resource.exists()) {
            log.warn("MKCH-10 catalogue resource {} was not found.", CATALOGUE_PATH);
            return;
        }

        List<CatalogueRow> rows = readCatalogueRows(resource);
        if (rows.isEmpty()) {
            return;
        }

        Long existingCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM diagnosis",
                Long.class
        );

        if (existingCount != null && existingCount >= rows.size()) {
            log.info(
                    "MKCH-10 catalogue already loaded ({} entries).",
                    existingCount
            );
            return;
        }

        jdbcTemplate.batchUpdate(
                INSERT_SQL,
                rows,
                1000,
                (ps, row) -> {
                    ps.setString(1, row.code());
                    ps.setString(2, row.name());
                    ps.setString(3, row.chapterCode());
                    ps.setString(4, row.chapterName());
                    ps.setString(5, row.parentCode());
                    ps.setString(6, row.nodeType());
                    ps.setBoolean(7, row.selectable());
                }
        );

        Long totalAfterImport = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM diagnosis",
                Long.class
        );
        log.info(
                "MKCH-10 catalogue synchronized ({} entries in database).",
                totalAfterImport
        );
    }

    private List<CatalogueRow> readCatalogueRows(ClassPathResource resource)
            throws IOException {

        List<CatalogueRow> rows = new ArrayList<>(20500);

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        resource.getInputStream(),
                        StandardCharsets.UTF_8
                )
        )) {
            String header = reader.readLine();
            if (header == null) {
                return rows;
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }

                String[] parts = line.split("\t", -1);
                if (parts.length < 7) {
                    continue;
                }

                String code = parts[0].trim();
                String name = parts[1].trim();
                String chapterCode = parts[2].trim();
                String chapterName = parts[3].trim();
                String parentCode = parts[4].trim().isEmpty()
                        ? null
                        : parts[4].trim();
                String nodeType = parts[5].trim();
                boolean selectable = Boolean.parseBoolean(parts[6].trim());

                if (!code.isEmpty() && !name.isEmpty()) {
                    rows.add(new CatalogueRow(
                            code,
                            name,
                            chapterCode,
                            chapterName,
                            parentCode,
                            nodeType,
                            selectable
                    ));
                }
            }
        }

        return rows;
    }

    private record CatalogueRow(
            String code,
            String name,
            String chapterCode,
            String chapterName,
            String parentCode,
            String nodeType,
            boolean selectable
    ) {
    }
}
