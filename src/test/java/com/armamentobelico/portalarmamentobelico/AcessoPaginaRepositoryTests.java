package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;

@SpringBootTest
class AcessoPaginaRepositoryTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("acesso-repo-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private AcessoPaginaRepository acessoPaginaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparTabela() {
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");
    }

    @Test
    void deveIncrementarESomarAcessosPorIntervaloETotal() {
        Instant agora = Instant.parse("2026-12-02T15:00:00Z");

        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 20), PaginaMonitorada.INICIO, agora);
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 20), PaginaMonitorada.INICIO, agora);
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 12, 1), PaginaMonitorada.INICIO, agora);

        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 12, 2), PaginaMonitorada.NOTICIAS, agora);
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 12, 2), PaginaMonitorada.NOTICIAS, agora);
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 12, 2), PaginaMonitorada.NOTICIAS, agora);

        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 10, 1), PaginaMonitorada.LEITURA_EDICOES, agora);

        Map<String, Long> ultimos7Dias = acessoPaginaRepository.somarAcessosPorIntervalo(
                LocalDate.of(2026, 11, 26),
                LocalDate.of(2026, 12, 2));

        assertThat(ultimos7Dias)
                .containsEntry(PaginaMonitorada.INICIO.getChave(), 1L)
                .containsEntry(PaginaMonitorada.NOTICIAS.getChave(), 3L)
                .doesNotContainKey(PaginaMonitorada.LEITURA_EDICOES.getChave());

        Map<String, Long> totais = acessoPaginaRepository.somarAcessosTotais();
        assertThat(totais)
                .containsEntry(PaginaMonitorada.INICIO.getChave(), 3L)
                .containsEntry(PaginaMonitorada.NOTICIAS.getChave(), 3L)
                .containsEntry(PaginaMonitorada.LEITURA_EDICOES.getChave(), 1L);
    }
}
