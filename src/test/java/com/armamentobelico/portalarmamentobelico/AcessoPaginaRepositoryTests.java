package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.MoedaEdicao;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;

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
    private EdicaoRepository edicaoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparTabela() {
        jdbcTemplate.update("DELETE FROM acesso_edicao_diario");
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");
        edicaoRepository.deleteAll();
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

    @Test
    void deveIncrementarESomarAcessosEdicoesSemDuplicarJoinPtEn() {
        Instant agora = Instant.parse("2026-12-02T15:00:00Z");

        salvarEdicao(57, IdiomaEdicao.PT, "Armamento Bélico #57", true, agora);
        salvarEdicao(57, IdiomaEdicao.EN, "Armamento Bélico #57 [ENG]", true, agora);
        salvarEdicao(56, IdiomaEdicao.EN, "Warfare Issue #56", true, agora);
        salvarEdicao(55, IdiomaEdicao.PT, "Rascunho Especial", false, agora);
        // Edição 50 removida do catálogo (sem registro na tabela edicao)

        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 1), 57, IdiomaEdicao.PT, agora);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 2), 57, IdiomaEdicao.PT, agora);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 2), 57, IdiomaEdicao.EN, agora);

        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 2), 56, IdiomaEdicao.EN, agora);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 2), 55, IdiomaEdicao.PT, agora);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 10, 1), 50, IdiomaEdicao.PT, agora);

        List<AcessoPaginaRepository.ContagemEdicaoBruta> ultimos7Dias =
                acessoPaginaRepository.somarAcessosEdicoesPorIntervalo(
                        LocalDate.of(2026, 11, 26),
                        LocalDate.of(2026, 12, 2));

        assertThat(ultimos7Dias).hasSize(3);
        assertThat(ultimos7Dias.get(0)).satisfies(ed57 -> {
            assertThat(ed57.numeroEdicao()).isEqualTo(57);
            assertThat(ed57.acessosPt()).isEqualTo(2L);
            assertThat(ed57.acessosEn()).isEqualTo(1L);
            assertThat(ed57.total()).isEqualTo(3L);
            assertThat(ed57.tituloPt()).isEqualTo("Armamento Bélico #57");
            assertThat(ed57.tituloEn()).isEqualTo("Armamento Bélico #57 [ENG]");
            assertThat(ed57.publicadaPt()).isTrue();
            assertThat(ed57.publicadaEn()).isTrue();
        });
        assertThat(ultimos7Dias.get(1)).satisfies(ed56 -> {
            assertThat(ed56.numeroEdicao()).isEqualTo(56);
            assertThat(ed56.acessosPt()).isZero();
            assertThat(ed56.acessosEn()).isEqualTo(1L);
            assertThat(ed56.total()).isEqualTo(1L);
            assertThat(ed56.tituloPt()).isNull();
            assertThat(ed56.tituloEn()).isEqualTo("Warfare Issue #56");
            assertThat(ed56.publicadaPt()).isFalse();
            assertThat(ed56.publicadaEn()).isTrue();
        });
        assertThat(ultimos7Dias.get(2)).satisfies(ed55 -> {
            assertThat(ed55.numeroEdicao()).isEqualTo(55);
            assertThat(ed55.publicadaPt()).isFalse();
            assertThat(ed55.publicadaEn()).isFalse();
        });

        List<AcessoPaginaRepository.ContagemEdicaoBruta> totais = acessoPaginaRepository.somarAcessosEdicoesTotais();
        assertThat(totais).hasSize(4);
        assertThat(totais.get(3)).satisfies(ed50 -> {
            assertThat(ed50.numeroEdicao()).isEqualTo(50);
            assertThat(ed50.tituloPt()).isNull();
            assertThat(ed50.tituloEn()).isNull();
            assertThat(ed50.publicadaPt()).isFalse();
            assertThat(ed50.publicadaEn()).isFalse();
            assertThat(ed50.total()).isEqualTo(1L);
        });
    }

    private void salvarEdicao(int numero, IdiomaEdicao idioma, String titulo, boolean publicado, Instant agora) {
        Edicao edicao = new Edicao();
        edicao.setId(UUID.randomUUID());
        edicao.setNumeroEdicao(numero);
        edicao.setIdioma(idioma);
        edicao.setTitulo(titulo);
        edicao.setMesLancamento("Dezembro");
        edicao.setAnoLancamento(2026);
        edicao.setAnoRevista("Ano 18");
        edicao.setPaginas(68);
        edicao.setPreco(new BigDecimal("45.00"));
        edicao.setMoeda(idioma == IdiomaEdicao.PT ? MoedaEdicao.BRL : MoedaEdicao.EUR);
        edicao.setStatusEstoque(StatusEstoque.AVAILABLE);
        edicao.setDescricao("Descrição.");
        edicao.setCapaPath("capa-" + numero + "-" + idioma.getSlug() + ".webp");
        edicao.setPublicado(publicado);
        edicao.setCriadoEm(agora);
        edicao.setAtualizadoEm(agora);
        edicao.setNew(true);
        edicaoRepository.save(edicao);
    }
}
