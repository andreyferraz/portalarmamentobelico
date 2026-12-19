package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;

@SpringBootTest
class DatabaseConfigTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("database-config-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private AcessoPaginaRepository acessoPaginaRepository;

    @Test
    void deveConfigurarForeignKeysWalBusyTimeoutESynchronousNormal() {
        Integer foreignKeys = jdbcTemplate.queryForObject("PRAGMA foreign_keys", Integer.class);
        String journalMode = jdbcTemplate.queryForObject("PRAGMA journal_mode", String.class);
        Integer busyTimeout = jdbcTemplate.queryForObject("PRAGMA busy_timeout", Integer.class);
        Integer synchronous = jdbcTemplate.queryForObject("PRAGMA synchronous", Integer.class);

        assertThat(foreignKeys).isEqualTo(1);
        assertThat(journalMode).isEqualToIgnoringCase("wal");
        assertThat(busyTimeout).isGreaterThanOrEqualTo(5000);
        assertThat(synchronous).isEqualTo(1);
    }

    @Test
    void deveSuportarEscritasConcorrentesSemErroDatabaseLocked() throws Exception {
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");

        int threads = 8;
        int iteracoesPorThread = 15;
        LocalDate data = LocalDate.of(2026, 12, 19);
        Instant agora = Instant.parse("2026-12-19T01:30:00Z");

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch iniciarJuntas = new CountDownLatch(1);
        List<Future<?>> futuros = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                futuros.add(pool.submit(() -> {
                    iniciarJuntas.await();
                    for (int j = 0; j < iteracoesPorThread; j++) {
                        acessoPaginaRepository.incrementarAcesso(data, PaginaMonitorada.INICIO, agora);
                    }
                    return null;
                }));
            }

            iniciarJuntas.countDown();

            for (Future<?> futuro : futuros) {
                futuro.get();
            }
        } finally {
            pool.shutdownNow();
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT quantidade FROM acesso_pagina_diario WHERE data_acesso = ? AND pagina_chave = ?",
                Long.class,
                data.toString(),
                PaginaMonitorada.INICIO.getChave());

        assertThat(total).isEqualTo((long) threads * iteracoesPorThread);
    }

    @Test
    void deveUsarLazyConnectionDataSourceProxyERotearTransacaoReadOnlyParaPoolSomenteLeitura() {
        assertThat(dataSource).isInstanceOf(LazyConnectionDataSourceProxy.class);

        TransactionTemplate readOnlyTx = new TransactionTemplate(transactionManager);
        readOnlyTx.setReadOnly(true);

        Integer queryOnly = readOnlyTx.execute(status -> jdbcTemplate.queryForObject("PRAGMA query_only", Integer.class));
        assertThat(queryOnly).isEqualTo(1);

        assertThatThrownBy(() -> readOnlyTx.execute(status -> {
            jdbcTemplate.update(
                    "INSERT INTO acesso_pagina_diario (data_acesso, pagina_chave, quantidade, atualizado_em) VALUES (?, ?, 1, ?)",
                    "2026-12-20",
                    PaginaMonitorada.INICIO.getChave(),
                    Instant.parse("2026-12-20T00:00:00Z").toString());
            return null;
        })).isInstanceOf(DataAccessException.class);
    }

    @Test
    void deveSuportarTransacoesConcorrentesComLeituraAntesDeEscritaSemSqliteBusy() throws Exception {
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");

        int threads = 8;
        int iteracoesPorThread = 10;
        LocalDate data = LocalDate.of(2026, 12, 21);
        Instant agora = Instant.parse("2026-12-21T02:00:00Z");

        TransactionTemplate writeTx = new TransactionTemplate(transactionManager);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch iniciarJuntas = new CountDownLatch(1);
        List<Future<?>> futuros = new ArrayList<>();

        try {
            for (int i = 0; i < threads; i++) {
                futuros.add(pool.submit(() -> {
                    iniciarJuntas.await();
                    for (int j = 0; j < iteracoesPorThread; j++) {
                        writeTx.executeWithoutResult(status -> {
                            jdbcTemplate.queryForObject(
                                    "SELECT COALESCE(SUM(quantidade), 0) FROM acesso_pagina_diario WHERE data_acesso = ? AND pagina_chave = ?",
                                    Long.class,
                                    data.toString(),
                                    PaginaMonitorada.INICIO.getChave());
                            acessoPaginaRepository.incrementarAcesso(data, PaginaMonitorada.INICIO, agora);
                        });
                    }
                    return null;
                }));
            }

            iniciarJuntas.countDown();

            for (Future<?> futuro : futuros) {
                futuro.get();
            }
        } finally {
            pool.shutdownNow();
        }

        Long total = jdbcTemplate.queryForObject(
                "SELECT quantidade FROM acesso_pagina_diario WHERE data_acesso = ? AND pagina_chave = ?",
                Long.class,
                data.toString(),
                PaginaMonitorada.INICIO.getChave());

        assertThat(total).isEqualTo((long) threads * iteracoesPorThread);
    }

}
