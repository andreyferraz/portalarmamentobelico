package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.PeriodoAcesso;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;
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
    private JdbcTemplate jdbcTemplate;

    private AcessoPaginaService serviceComRelogioFixo;

    private static final Instant INSTANTE_FIXO = Instant.parse("2026-12-02T15:00:00Z");

    @BeforeEach
    void preparar() {
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");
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
}
