package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO;
import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.MoedaEdicao;
import com.armamentobelico.portalarmamentobelico.model.Noticia;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.repository.NoticiaRepository;
import com.armamentobelico.portalarmamentobelico.service.AcessoPaginaService;

@SpringBootTest
@AutoConfigureMockMvc
class AcessoPaginaIntegrationTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("acesso-integration-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AcessoPaginaService acessoPaginaService;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @Autowired
    private NoticiaRepository noticiaRepository;

    @BeforeEach
    void limparBanco() {
        jdbcTemplate.update("DELETE FROM acesso_edicao_diario");
        jdbcTemplate.update("DELETE FROM acesso_pagina_diario");
        noticiaRepository.deleteAll();
        edicaoRepository.deleteAll();
    }

    @Test
    void deveContabilizarAcessosPublicosAgrupandoRotasDinamicasESemDuplicarRedirect() throws Exception {
        Instant agora = Instant.now();

        Edicao edicao = new Edicao();
        edicao.setId(UUID.randomUUID());
        edicao.setNumeroEdicao(1);
        edicao.setIdioma(IdiomaEdicao.PT);
        edicao.setTitulo("Edição #01");
        edicao.setSubtitulo("Edição Nacional");
        edicao.setMesLancamento("Dezembro");
        edicao.setAnoLancamento(2026);
        edicao.setAnoRevista("Ano 18");
        edicao.setPaginas(68);
        edicao.setPreco(new BigDecimal("45.00"));
        edicao.setMoeda(MoedaEdicao.BRL);
        edicao.setStatusEstoque(StatusEstoque.AVAILABLE);
        edicao.setDescricao("Descrição completa da edição.");
        edicao.setCapaPath("capa-ed1.webp");
        edicao.setPublicado(true);
        edicao.setCriadoEm(agora);
        edicao.setAtualizadoEm(agora);
        edicao.setNew(true);
        edicaoRepository.save(edicao);

        Noticia noticia = new Noticia();
        noticia.setId(UUID.randomUUID());
        noticia.setSlug("novo-lancamento-metal");
        noticia.setTituloPt("Novo Lançamento Metal");
        noticia.setCategoriaPt("Lançamentos");
        noticia.setAutor("Redação");
        noticia.setResumoPt("Resumo curto da notícia.");
        noticia.setConteudoHtmlPt("<p>Conteúdo completo.</p>");
        noticia.setDataPublicacao(LocalDate.of(2026, 12, 1));
        noticia.setPublicado(true);
        noticia.setCriadoEm(agora);
        noticia.setAtualizadoEm(agora);
        noticia.setNew(true);
        noticiaRepository.save(noticia);

        String chromeUa = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";

        mockMvc.perform(get("/").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/historia").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/aliados").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/noticias/novo-lancamento-metal").header("User-Agent", chromeUa)).andExpect(status().isOk());

        // Redirect /edicoes/1 -> /edicoes/pt/1 não deve duplicar
        mockMvc.perform(get("/edicoes/1").header("User-Agent", chromeUa)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/edicoes/pt/1").header("User-Agent", chromeUa)).andExpect(status().isOk());

        PainelAcessosDTO painel = acessoPaginaService.consultarPainel("30d");
        assertThat(painel.totalAcessos()).isEqualTo(6L);
        assertThat(painel.paginasComAcesso()).isEqualTo(5);

        assertThat(quantidadeDe(painel, PaginaMonitorada.INICIO)).isEqualTo(2L);
        assertThat(quantidadeDe(painel, PaginaMonitorada.HISTORIA)).isEqualTo(1L);
        assertThat(quantidadeDe(painel, PaginaMonitorada.ALIADOS)).isEqualTo(1L);
        assertThat(quantidadeDe(painel, PaginaMonitorada.LEITURA_NOTICIAS)).isEqualTo(1L);
        assertThat(quantidadeDe(painel, PaginaMonitorada.LEITURA_EDICOES)).isEqualTo(1L);
        assertThat(quantidadeDe(painel, PaginaMonitorada.EVENTOS)).isZero();
    }

    @Test
    void deveIgnorar404RedirectsDeLoginBotsPrefetchEAdminAutenticado() throws Exception {
        String chromeUa = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";

        mockMvc.perform(get("/noticias/slug-que-nao-existe").header("User-Agent", chromeUa))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/?login=required").header("User-Agent", chromeUa))
                .andExpect(status().isOk());
        mockMvc.perform(get("/?loginError=true").header("User-Agent", chromeUa))
                .andExpect(status().isOk());
        mockMvc.perform(get("/").header("User-Agent", "Mozilla/5.0 (compatible; Googlebot/2.1)"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/aliados").header("User-Agent", "WhatsApp/2.24.10 A"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/").header("User-Agent", chromeUa).header("Sec-Purpose", "prefetch"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/").with(user("admin").roles("ADMIN")).header("User-Agent", chromeUa))
                .andExpect(status().isOk());
        mockMvc.perform(get("/historia").with(user("admin").roles("ADMIN")).header("User-Agent", chromeUa))
                .andExpect(status().isOk());

        PainelAcessosDTO painel = acessoPaginaService.consultarPainel("total");
        assertThat(painel.totalAcessos()).isZero();
        assertThat(painel.paginaLider()).isNull();
    }

    @Test
    void deveRenderizarPainelEGraficoDeAcessosNoDashboardAdminComFiltroDePeriodo() throws Exception {
        String chromeUa = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";
        mockMvc.perform(get("/").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/aliados").header("User-Agent", chromeUa)).andExpect(status().isOk());

        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Acessos por Página")))
                .andExpect(content().string(containsString("Início")))
                .andExpect(content().string(containsString("Aliados")))
                .andExpect(content().string(containsString("Leitura de Notícias")))
                .andExpect(content().string(containsString("Leitura de Edições")))
                .andExpect(content().string(containsString("75,0%")))
                .andExpect(content().string(containsString("25,0%")))
                .andExpect(content().string(containsString("access-chart-svg")));

        mockMvc.perform(get("/admin").param("periodo", "7d").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Últimos 7 dias")));
    }

    @Test
    void deveContabilizarAcessosPorEdicaoPtEnSemDuplicarRedirectEIgnorandoRuido() throws Exception {
        Instant agora = Instant.now();
        salvarEdicao(1, IdiomaEdicao.PT, "Armamento Bélico #01", agora);
        salvarEdicao(1, IdiomaEdicao.EN, "Armamento Bélico #01 [ENG]", agora);
        salvarEdicao(2, IdiomaEdicao.PT, "Especial Culto", agora);

        String chromeUa = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";

        // Redirect /edicoes/1 -> /edicoes/pt/1 não deve duplicar
        mockMvc.perform(get("/edicoes/1").header("User-Agent", chromeUa)).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/edicoes/pt/1").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/edicoes/pt/1").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/edicoes/en/1").header("User-Agent", chromeUa)).andExpect(status().isOk());
        mockMvc.perform(get("/edicoes/pt/2").header("User-Agent", chromeUa)).andExpect(status().isOk());

        // Ruídos ignorados
        mockMvc.perform(get("/edicoes/pt/999").header("User-Agent", chromeUa)).andExpect(status().isNotFound());
        mockMvc.perform(get("/edicoes/pt/1").header("User-Agent", "Mozilla/5.0 (compatible; Googlebot/2.1)"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/edicoes/pt/1").header("User-Agent", chromeUa).header("Sec-Purpose", "prefetch"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/edicoes/pt/1").with(user("admin").roles("ADMIN")).header("User-Agent", chromeUa))
                .andExpect(status().isOk());

        PainelAcessosDTO painel = acessoPaginaService.consultarPainel("30d");
        assertThat(quantidadeDe(painel, PaginaMonitorada.LEITURA_EDICOES)).isEqualTo(4L);
        assertThat(painel.edicoes().totalAcessos()).isEqualTo(4L);
        assertThat(painel.edicoes().edicoesVisitadas()).isEqualTo(2);

        PainelAcessosDTO.ItemRankingEdicaoDTO ed1 = painel.edicoes().topEdicoes().get(0);
        assertThat(ed1.numeroEdicao()).isEqualTo(1);
        assertThat(ed1.acessosPt()).isEqualTo(2L);
        assertThat(ed1.acessosEn()).isEqualTo(1L);
        assertThat(ed1.quantidade()).isEqualTo(3L);
        assertThat(ed1.percentualFormatado()).isEqualTo("75,0%");

        PainelAcessosDTO.ItemRankingEdicaoDTO ed2 = painel.edicoes().topEdicoes().get(1);
        assertThat(ed2.numeroEdicao()).isEqualTo(2);
        assertThat(ed2.acessosPt()).isEqualTo(1L);
        assertThat(ed2.acessosEn()).isZero();

        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edições Mais Visitadas")))
                .andExpect(content().string(containsString("id=\"acessos-edicoes-painel\"")))
                .andExpect(content().string(containsString("Armamento Bélico #01")))
                .andExpect(content().string(containsString("PT: 2 • EN: 1")))
                .andExpect(content().string(containsString("href=\"/edicoes/pt/1\"")))
                .andExpect(content().string(containsString("Edição #2 — Especial Culto")))
                .andExpect(content().string(containsString("75,0%")));
    }

    @Test
    void deveExibirExpansaoVerTodasQuandoHouverMaisDe10EdicoesVisitadas() throws Exception {
        Instant agora = Instant.now();
        String chromeUa = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";

        for (int n = 1; n <= 12; n++) {
            salvarEdicao(n, IdiomaEdicao.PT, "Tiragem #" + n, agora);
            mockMvc.perform(get("/edicoes/pt/" + n).header("User-Agent", chromeUa))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/admin").param("periodo", "90d").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("access-expand-details")))
                .andExpect(content().string(containsString("Ver todas as 12 edições (+2)")))
                .andExpect(content().string(containsString("start=\"11\"")));
    }

    private void salvarEdicao(int numero, IdiomaEdicao idioma, String titulo, Instant agora) {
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
        edicao.setPublicado(true);
        edicao.setCriadoEm(agora);
        edicao.setAtualizadoEm(agora);
        edicao.setNew(true);
        edicaoRepository.save(edicao);
    }

    private long quantidadeDe(PainelAcessosDTO painel, PaginaMonitorada pagina) {
        return painel.ranking().stream()
                .filter(item -> item.pagina() == pagina)
                .findFirst()
                .orElseThrow()
                .quantidade();
    }
}
