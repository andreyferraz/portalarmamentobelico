package com.armamentobelico.portalarmamentobelico.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

@Configuration
public class DatabaseConfig {

    private static final int SQLITE_BUSY_TIMEOUT_MS = 5_000;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Bean
    public DataSource dataSource() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setBusyTimeout(SQLITE_BUSY_TIMEOUT_MS);
        config.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);
        SQLiteDataSource ds = new SQLiteDataSource(config);
        ds.setUrl(datasourceUrl);
        return ds;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public ApplicationRunner sqliteSchemaMigrationRunner(JdbcTemplate jdbcTemplate) {
        return args -> garantirColunaLinkOuvir(jdbcTemplate);
    }

    public static void garantirColunaLinkOuvir(JdbcTemplate jdbcTemplate) {
        boolean colunaExiste = jdbcTemplate.queryForList("PRAGMA table_info(edicao_entrevista)")
                .stream()
                .anyMatch(row -> "link_ouvir".equalsIgnoreCase(String.valueOf(row.get("name"))));
        if (!colunaExiste) {
            jdbcTemplate.execute("ALTER TABLE edicao_entrevista ADD COLUMN link_ouvir TEXT");
        }
    }

}
