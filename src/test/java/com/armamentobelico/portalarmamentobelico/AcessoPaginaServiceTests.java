package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO;
import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.MoedaEdicao;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.PeriodoAcesso;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.service.AcessoPaginaService;

@SpringBootTest
class AcessoPaginaServiceTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("acesso-service-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private AcessoPaginaRepository acessoPaginaRepository;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AcessoPaginaService serviceComRelogioFixo;

    private static final Instant INSTANTE_FIXO = Instant.parse("2026-12-02T15:00:00Z");

    @BeforeEach
    void preparar() {
        jdbcTemplate.update("DELETE FROM acesso_edicao_diario");
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");
        edicaoRepository.deleteAll();
        Clock relogioFixo = Clock.fixed(INSTANTE_FIXO, AcessoPaginaService.ZONA_PORTAL);
        serviceComRelogioFixo = new AcessoPaginaService(acessoPaginaRepository, relogioFixo);
    }

    @Test
    void deveMontarRankingCompletoCom11PaginasPercentuaisELarguraProporcional() {
        LocalDate hoje = LocalDate.of(2026, 12, 2);
        for (int i = 0; i < 5; i++) {
            acessoPaginaRepository.incrementarAcesso(hoje, PaginaMonitorada.LEITURA_NOTICIAS, INSTANTE_FIXO);
        }
        for (int i = 0; i < 3; i++) {
            acessoPaginaRepository.incrementarAcesso(hoje, PaginaMonitorada.INICIO, INSTANTE_FIXO);
        }
        for (int i = 0; i < 2; i++) {
            acessoPaginaRepository.incrementarAcesso(hoje, PaginaMonitorada.ALIADOS, INSTANTE_FIXO);
        }

        PainelAcessosDTO painel = serviceComRelogioFixo.consultarPainel("30d");

        assertThat(painel.periodoSelecionado()).isEqualTo(PeriodoAcesso.DIAS_30);
        assertThat(painel.totalAcessos()).isEqualTo(10L);
        assertThat(painel.paginasComAcesso()).isEqualTo(3);
        assertThat(painel.totalPaginasMonitoradas()).isEqualTo(11);
        assertThat(painel.ranking()).hasSize(11);

        assertThat(painel.paginaLider()).isNotNull();
        assertThat(painel.paginaLider().pagina()).isEqualTo(PaginaMonitorada.LEITURA_NOTICIAS);

        PainelAcessosDTO.ItemRankingAcessoDTO primeiro = painel.ranking().get(0);
        assertThat(primeiro.posicao()).isEqualTo(1);
        assertThat(primeiro.pagina()).isEqualTo(PaginaMonitorada.LEITURA_NOTICIAS);
        assertThat(primeiro.quantidade()).isEqualTo(5L);
        assertThat(primeiro.percentualFormatado()).isEqualTo("50,0%");
        assertThat(primeiro.larguraBarraSvg()).isEqualTo("100.00");

        PainelAcessosDTO.ItemRankingAcessoDTO segundo = painel.ranking().get(1);
        assertThat(segundo.pagina()).isEqualTo(PaginaMonitorada.INICIO);
        assertThat(segundo.quantidade()).isEqualTo(3L);
        assertThat(segundo.percentualFormatado()).isEqualTo("30,0%");
        assertThat(segundo.larguraBarraSvg()).isEqualTo("60.00");

        PainelAcessosDTO.ItemRankingAcessoDTO terceiro = painel.ranking().get(2);
        assertThat(terceiro.pagina()).isEqualTo(PaginaMonitorada.ALIADOS);
        assertThat(terceiro.quantidade()).isEqualTo(2L);
        assertThat(terceiro.percentualFormatado()).isEqualTo("20,0%");
        assertThat(terceiro.larguraBarraSvg()).isEqualTo("40.00");

        // As 8 páginas restantes devem aparecer com 0 acessos ao final do ranking
        assertThat(painel.ranking().subList(3, 11))
                .allSatisfy(item -> {
                    assertThat(item.quantidade()).isZero();
                    assertThat(item.percentualFormatado()).isEqualTo("0,0%");
                    assertThat(item.larguraBarraSvg()).isEqualTo("0");
                });
    }

    @Test
    void deveFiltrarPorPeriodos7d30d90dTotalEFallbackPara30d() {
        // Hoje (dentro de 7d)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 12, 2), PaginaMonitorada.INICIO, INSTANTE_FIXO);
        // 6 dias atrás (limite inclusivo de 7d)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 26), PaginaMonitorada.INICIO, INSTANTE_FIXO);
        // 7 dias atrás (fora de 7d, dentro de 30d)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 25), PaginaMonitorada.INICIO, INSTANTE_FIXO);
        // 29 dias atrás (limite inclusivo de 30d)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 3), PaginaMonitorada.INICIO, INSTANTE_FIXO);
        // 30 dias atrás (fora de 30d, dentro de 90d)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 11, 2), PaginaMonitorada.INICIO, INSTANTE_FIXO);
        // Antigo (fora de 90d, dentro de total)
        acessoPaginaRepository.incrementarAcesso(LocalDate.of(2026, 8, 1), PaginaMonitorada.INICIO, INSTANTE_FIXO);

        assertThat(serviceComRelogioFixo.consultarPainel("7d").totalAcessos()).isEqualTo(2L);
        assertThat(serviceComRelogioFixo.consultarPainel("30d").totalAcessos()).isEqualTo(4L);
        assertThat(serviceComRelogioFixo.consultarPainel("90d").totalAcessos()).isEqualTo(5L);
        assertThat(serviceComRelogioFixo.consultarPainel("total").totalAcessos()).isEqualTo(6L);

        PainelAcessosDTO fallback = serviceComRelogioFixo.consultarPainel("invalido");
        assertThat(fallback.periodoSelecionado()).isEqualTo(PeriodoAcesso.DIAS_30);
        assertThat(fallback.totalAcessos()).isEqualTo(4L);
    }

    @Test
    void deveDetectarBotsELinkPreviewersSemBloquearNavegadoresReais() {
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (compatible; Googlebot/2.1; +http://www.google.com/bot.html)")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (compatible; bingbot/2.0)")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("curl/8.7.1")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Wget/1.21.4")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("python-requests/2.32.3")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("WhatsApp/2.24.10 A")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("facebookexternalhit/1.1")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("TelegramBot (like TwitterBot)")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (compatible; Discordbot/2.0)")).isTrue();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 HeadlessChrome/129.0.0.0")).isTrue();

        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")).isFalse();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1")).isFalse();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("Mozilla/5.0 (X11; Linux x86_64; rv:132.0) Gecko/20100101 Firefox/132.0")).isFalse();
        assertThat(serviceComRelogioFixo.ehUserAgentBot(null)).isFalse();
        assertThat(serviceComRelogioFixo.ehUserAgentBot("")).isFalse();
    }

    @Test
    void deveMontarRankingEdicoesAgrupandoPtEnComTop10EDemaisEdicoes() {
        LocalDate hoje = LocalDate.of(2026, 12, 2);

        salvarEdicao(12, IdiomaEdicao.PT, "Armamento Bélico #12", true);
        salvarEdicao(12, IdiomaEdicao.EN, "Armamento Bélico #12 [ENG]", true);
        salvarEdicao(11, IdiomaEdicao.EN, "Dark Chronicles", true);
        salvarEdicao(10, IdiomaEdicao.PT, "Especial Culto", true);
        salvarEdicao(9, IdiomaEdicao.PT, "Rascunho Oculto", false);

        // #12: 3 PT + 1 EN = 4 acessos (líder)
        for (int i = 0; i < 3; i++) {
            serviceComRelogioFixo.registrarAcessoEdicao(12, IdiomaEdicao.PT);
        }
        serviceComRelogioFixo.registrarAcessoEdicao(12, IdiomaEdicao.EN);

        // #11: 2 EN = 2 acessos (empata com #10, vence por numeroEdicao maior)
        acessoPaginaRepository.incrementarAcessoEdicao(hoje, 11, IdiomaEdicao.EN, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(hoje, 11, IdiomaEdicao.EN, INSTANTE_FIXO);

        // #10: 2 PT = 2 acessos
        acessoPaginaRepository.incrementarAcessoEdicao(hoje, 10, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(hoje, 10, IdiomaEdicao.PT, INSTANTE_FIXO);

        // #9 até #1: 1 acesso cada (total de 12 edições visitadas -> 10 no top, 2 em demais)
        for (int n = 9; n >= 1; n--) {
            acessoPaginaRepository.incrementarAcessoEdicao(hoje, n, IdiomaEdicao.PT, INSTANTE_FIXO);
        }

        // Defesas: entradas inválidas não devem ser gravadas
        serviceComRelogioFixo.registrarAcessoEdicao(0, IdiomaEdicao.PT);
        serviceComRelogioFixo.registrarAcessoEdicao(-3, IdiomaEdicao.EN);
        serviceComRelogioFixo.registrarAcessoEdicao(99, null);

        PainelAcessosDTO painel = serviceComRelogioFixo.consultarPainel("30d");
        PainelAcessosDTO.RankingEdicoesDTO ranking = painel.edicoes();

        assertThat(ranking.totalAcessos()).isEqualTo(17L);
        assertThat(ranking.edicoesVisitadas()).isEqualTo(12);
        assertThat(ranking.rankingCompleto()).hasSize(12);
        assertThat(ranking.topEdicoes()).hasSize(10);
        assertThat(ranking.demaisEdicoes()).hasSize(2);
        assertThat(ranking.edicaoLider()).isNotNull();

        PainelAcessosDTO.ItemRankingEdicaoDTO primeiro = ranking.topEdicoes().get(0);
        assertThat(primeiro.posicao()).isEqualTo(1);
        assertThat(primeiro.numeroEdicao()).isEqualTo(12);
        assertThat(primeiro.rotuloExibicao()).isEqualTo("Armamento Bélico #12");
        assertThat(primeiro.urlPublica()).isEqualTo("/edicoes/pt/12");
        assertThat(primeiro.disponivelNoCatalogo()).isTrue();
        assertThat(primeiro.acessosPt()).isEqualTo(3L);
        assertThat(primeiro.acessosEn()).isEqualTo(1L);
        assertThat(primeiro.quantidade()).isEqualTo(4L);
        assertThat(primeiro.percentualFormatado()).isEqualTo("23,5%");
        assertThat(primeiro.larguraBarraSvg()).isEqualTo("100.00");

        PainelAcessosDTO.ItemRankingEdicaoDTO segundo = ranking.topEdicoes().get(1);
        assertThat(segundo.numeroEdicao()).isEqualTo(11);
        assertThat(segundo.rotuloExibicao()).isEqualTo("Edição #11 — Dark Chronicles");
        assertThat(segundo.urlPublica()).isEqualTo("/edicoes/en/11");
        assertThat(segundo.disponivelNoCatalogo()).isTrue();
        assertThat(segundo.larguraBarraSvg()).isEqualTo("50.00");

        PainelAcessosDTO.ItemRankingEdicaoDTO terceiro = ranking.topEdicoes().get(2);
        assertThat(terceiro.numeroEdicao()).isEqualTo(10);
        assertThat(terceiro.rotuloExibicao()).isEqualTo("Edição #10 — Especial Culto");
        assertThat(terceiro.urlPublica()).isEqualTo("/edicoes/pt/10");

        PainelAcessosDTO.ItemRankingEdicaoDTO quartoRascunho = ranking.topEdicoes().get(3);
        assertThat(quartoRascunho.numeroEdicao()).isEqualTo(9);
        assertThat(quartoRascunho.rotuloExibicao()).isEqualTo("Edição #9 — Rascunho Oculto");
        assertThat(quartoRascunho.urlPublica()).isNull();
        assertThat(quartoRascunho.disponivelNoCatalogo()).isFalse();

        PainelAcessosDTO.ItemRankingEdicaoDTO decimaPrimeira = ranking.demaisEdicoes().get(0);
        assertThat(decimaPrimeira.posicao()).isEqualTo(11);
        assertThat(decimaPrimeira.numeroEdicao()).isEqualTo(2);
        assertThat(decimaPrimeira.rotuloExibicao()).isEqualTo("Edição #2");
        assertThat(decimaPrimeira.urlPublica()).isNull();
        assertThat(decimaPrimeira.disponivelNoCatalogo()).isFalse();
    }

    @Test
    void deveFiltrarRankingEdicoesPorPeriodos7d30d90dTotal() {
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 12, 2), 1, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 11, 26), 1, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 11, 25), 1, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 11, 3), 1, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 11, 2), 1, IdiomaEdicao.PT, INSTANTE_FIXO);
        acessoPaginaRepository.incrementarAcessoEdicao(LocalDate.of(2026, 8, 1), 1, IdiomaEdicao.EN, INSTANTE_FIXO);

        assertThat(serviceComRelogioFixo.consultarPainel("7d").edicoes().totalAcessos()).isEqualTo(2L);
        assertThat(serviceComRelogioFixo.consultarPainel("30d").edicoes().totalAcessos()).isEqualTo(4L);
        assertThat(serviceComRelogioFixo.consultarPainel("90d").edicoes().totalAcessos()).isEqualTo(5L);
        assertThat(serviceComRelogioFixo.consultarPainel("total").edicoes().totalAcessos()).isEqualTo(6L);
    }

    private void salvarEdicao(int numero, IdiomaEdicao idioma, String titulo, boolean publicado) {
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
        edicao.setCriadoEm(INSTANTE_FIXO);
        edicao.setAtualizadoEm(INSTANTE_FIXO);
        edicao.setNew(true);
        edicaoRepository.save(edicao);
    }
}
