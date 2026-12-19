package com.armamentobelico.portalarmamentobelico.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.annotation.PreDestroy;

@Configuration
public class DatabaseConfig {

    private static final int SQLITE_BUSY_TIMEOUT_MS = 5_000;
    private static final int SQLITE_WRITE_POOL_SIZE = 1;
    private static final int SQLITE_READ_POOL_SIZE = 4;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private HikariDataSource writeDataSource;
    private HikariDataSource readDataSource;

    @Bean
    public DataSource dataSource() {
        writeDataSource = criarPoolSqlite("sqlite-write-pool", SQLITE_WRITE_POOL_SIZE,
                SQLiteConfig.TransactionMode.IMMEDIATE, false);
        readDataSource = criarPoolSqlite("sqlite-read-pool", SQLITE_READ_POOL_SIZE,
                SQLiteConfig.TransactionMode.DEFERRED, true);

        LazyConnectionDataSourceProxy proxy = new LazyConnectionDataSourceProxy(writeDataSource);
        proxy.setReadOnlyDataSource(readDataSource);
        proxy.setDefaultAutoCommit(true);
        return proxy;
    }

    private HikariDataSource criarPoolSqlite(String poolName, int maxPoolSize,
            SQLiteConfig.TransactionMode transactionMode, boolean queryOnly) {
        SQLiteConfig sqliteConfig = new SQLiteConfig();
        sqliteConfig.enforceForeignKeys(true);
        sqliteConfig.setJournalMode(SQLiteConfig.JournalMode.WAL);
        sqliteConfig.setBusyTimeout(SQLITE_BUSY_TIMEOUT_MS);
        sqliteConfig.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);
        sqliteConfig.setTransactionMode(transactionMode);

        SQLiteDataSource rawDataSource = new SQLiteDataSource(sqliteConfig);
        rawDataSource.setUrl(datasourceUrl);

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setPoolName(poolName);
        hikariConfig.setDataSource(rawDataSource);
        hikariConfig.setMaximumPoolSize(maxPoolSize);
        hikariConfig.setConnectionTimeout(SQLITE_BUSY_TIMEOUT_MS);
        if (queryOnly) {
            hikariConfig.setConnectionInitSql("PRAGMA query_only = ON");
        }
        return new HikariDataSource(hikariConfig);
    }

    @PreDestroy
    public void fecharPools() {
        if (readDataSource != null && !readDataSource.isClosed()) {
            readDataSource.close();
        }
        if (writeDataSource != null && !writeDataSource.isClosed()) {
            writeDataSource.close();
        }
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
