package com.armamentobelico.portalarmamentobelico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;

import javax.imageio.ImageIO;

import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import com.armamentobelico.portalarmamentobelico.controller.PublicPagesController;
import com.armamentobelico.portalarmamentobelico.dto.EdicaoFormDTO;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;

@SpringBootTest
@AutoConfigureMockMvc
class PublicCatalogControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("catalog-ctrl-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EdicaoService edicaoService;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @BeforeEach
    void limparBanco() {
        edicaoRepository.deleteAll();
    }

    private MockMultipartFile criarPng(String nome) throws IOException {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, 10, 10);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("capa", nome, "image/png", baos.toByteArray());
    }

    private void cadastrar(int numero, IdiomaEdicao idioma, String preco, StatusEstoque status, boolean publicado)
            throws IOException {
        EdicaoFormDTO form = new EdicaoFormDTO();
        form.setNumeroEdicao(numero);
        form.setIdioma(idioma);
        form.setTitulo("Armamento Bélico #" + numero + (idioma == IdiomaEdicao.EN ? " [ENG]" : ""));
        form.setSubtitulo("Subtítulo #" + numero);
        form.setMesLancamento(idioma == IdiomaEdicao.PT ? "Agosto" : "August");
        form.setAnoLancamento(2026);
        form.setAnoRevista(idioma == IdiomaEdicao.PT ? "Ano 18" : "Year 18");
        form.setPaginas(68);
        form.setPreco(new BigDecimal(preco));
        form.setStatusEstoque(status);
        form.setDescricao("Descrição #" + numero);
        form.setPublicado(publicado);
        form.setCapa(criarPng("capa-" + numero + ".png"));
        form.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Diabolizer", "Turquia", "Death Metal", null)));
        edicaoService.criar(form);
    }

    @Test
    void deveRenderizarHomeComApenasQuatroEdicoesEmEstoqueEConfiguracaoLoja() throws Exception {
        cadastrar(53, IdiomaEdicao.PT, "25.00", StatusEstoque.AVAILABLE, true);
        cadastrar(54, IdiomaEdicao.PT, "25.00", StatusEstoque.AVAILABLE, true);
        cadastrar(55, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(56, IdiomaEdicao.PT, "25.00", StatusEstoque.LOW, true);
        cadastrar(57, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);
        cadastrar(59, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, false); // rascunho
        cadastrar(58, IdiomaEdicao.EN, "12.00", StatusEstoque.AVAILABLE, true);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"page-home\"")))
                .andExpect(content().string(containsString("id=\"catalog-page-data\"")))
                .andExpect(content().string(containsString("id=\"store-config-data\"")))
                .andExpect(content().string(containsString("revistadeathmetal@hotmail.com")))
                .andExpect(content().string(containsString("0.064")))
                .andExpect(content().string(containsString("0.35")))
                .andExpect(content().string(containsString("href=\"/arquivo\"")))
                .andExpect(content().string(containsString("href=\"/assinatura\"")))
                .andExpect(content().string(containsString("/edicoes/pt/58")))
                .andExpect(content().string(containsString("/edicoes/pt/57")))
                .andExpect(content().string(containsString("/edicoes/pt/56")))
                .andExpect(content().string(containsString("/edicoes/pt/54")))
                .andExpect(content().string(not(containsString("/edicoes/pt/55")))) // esgotada fora da Home
                .andExpect(content().string(not(containsString("/edicoes/pt/53")))) // 5ª em estoque fora do limite 4
                .andExpect(content().string(not(containsString("/edicoes/pt/59")))) // rascunho
                .andExpect(content().string(containsString("/edicoes/en/58")))
                .andExpect(content().string(containsString("id=\"cart-currency-conflict-dialog\"")))
                .andExpect(content().string(containsString("id=\"paypal-checkout-confirm-dialog\"")));
    }

    @Test
    void deveRenderizarArquivoComTodasEdicoesPublicadasIncluindoEsgotadas() throws Exception {
        cadastrar(55, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.LOW, true);
        cadastrar(59, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, false); // rascunho
        cadastrar(58, IdiomaEdicao.EN, "12.00", StatusEstoque.AVAILABLE, true);

        LocalDate hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        int anosEsperados = Period.between(LocalDate.of(2008, 6, 1), hoje).getYears();

        mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("anosDeAtividade", anosEsperados))
                .andExpect(content().string(containsString("class=\"page-arquivo\"")))
                .andExpect(content().string(containsString("<span class=\"tape-tag blood\">CATÁLOGO HISTÓRICO GERAL</span>")))
                .andExpect(content().string(containsString("O registro histórico de " + anosEsperados + " anos de publicações impressas")))
                .andExpect(content().string(containsString("/assets/divisor-edicoes.webp")))
                .andExpect(content().string(containsString("id=\"catalog-page-data\"")))
                .andExpect(content().string(containsString("/edicoes/pt/58")))
                .andExpect(content().string(containsString("/edicoes/pt/55")))
                .andExpect(content().string(containsString("/edicoes/en/58")))
                .andExpect(content().string(not(containsString("/edicoes/pt/59"))));
    }

    @Test
    void deveRenderizarCatalogoVazioSemDadosMockadosQuandoBancoEstiverVazio() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("{\"pt\":[],\"en\":[]}")));

        mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("{\"pt\":[],\"en\":[]}")));
    }

    @Test
    void deveRenderizarHistoriaComSlideDinamicoDasUltimasEdicoesPublicadas() throws Exception {
        cadastrar(51, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(52, IdiomaEdicao.PT, "25.00", StatusEstoque.AVAILABLE, true);
        cadastrar(53, IdiomaEdicao.PT, "30.00", StatusEstoque.LOW, true);
        cadastrar(54, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, false); // rascunho não deve aparecer

        mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"page-historia\"")))
                .andExpect(content().string(containsString("id=\"history-editions-slider\"")))
                .andExpect(content().string(containsString("class=\"history-slide is-active\"")))
                .andExpect(content().string(containsString("/edicoes/pt/53")))
                .andExpect(content().string(containsString("/edicoes/pt/52")))
                .andExpect(content().string(containsString("/edicoes/pt/51")))
                .andExpect(content().string(not(containsString("/edicoes/pt/54"))))
                .andExpect(content().string(not(containsString("assets/images/capa-edicao-58.png"))));
    }

    @Test
    void deveRenderizarHistoriaSemQuebrarQuandoNaoHouverEdicoesPublicadas() throws Exception {
        mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("history-side-artifacts")))
                .andExpect(content().string(not(containsString("id=\"history-editions-slider\""))))
                .andExpect(content().string(containsString("Manifesto Físico")));
    }

    @Test
    void deveRenderizarManifestoFisicoEmWebpNaPaginaHistoria() throws Exception {
        mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("artifact-box--manifesto")))
                .andExpect(content().string(containsString("/assets/manifesto-fisico.webp")))
                .andExpect(content().string(containsString("alt=\"Manifesto Físico:")))
                .andExpect(content().string(not(containsString("📜"))))
                .andExpect(content().string(not(containsString("<h4 class=\"pirata-title\""))));

        mockMvc.perform(get("/assets/manifesto-fisico.webp"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/webp"));
    }

    @Test
    void deveRenderizarImagemAcervoEmWebpAbaixoDoTextoNaHistoria() throws Exception {
        String html = mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/assets/acervo-edicoes-historia.webp")))
                .andExpect(content().string(containsString("class=\"history-archive-img\"")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var article = Jsoup.parse(html).expectFirst("article.history-text");
        var img = article.expectFirst("img.history-archive-img");
        org.assertj.core.api.Assertions.assertThat(img.attr("src")).isEqualTo("/assets/acervo-edicoes-historia.webp");
        org.assertj.core.api.Assertions.assertThat(img.attr("alt")).isNotBlank();
        org.assertj.core.api.Assertions.assertThat(img.attr("width")).isEqualTo("1200");
        org.assertj.core.api.Assertions.assertThat(img.attr("height")).isEqualTo("666");

        int posTextoFinal = html.indexOf("evoluindo até se tornar a força que é hoje");
        int posImagem = html.indexOf("/assets/acervo-edicoes-historia.webp");
        org.assertj.core.api.Assertions.assertThat(posTextoFinal).isPositive().isLessThan(posImagem);

        mockMvc.perform(get("/assets/acervo-edicoes-historia.webp"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/webp"));
    }

    @Test
    void deveCalcularAnosDeAtividadeCompletosDesdeJunhoDe2008() {
        assertEquals(17, PublicPagesController.calcularAnosDeAtividade(LocalDate.of(2026, 5, 31)));
        assertEquals(18, PublicPagesController.calcularAnosDeAtividade(LocalDate.of(2026, 6, 1)));
        assertEquals(18, PublicPagesController.calcularAnosDeAtividade(LocalDate.of(2027, 5, 31)));
        assertEquals(19, PublicPagesController.calcularAnosDeAtividade(LocalDate.of(2027, 6, 1)));
    }

    @Test
    void deveExibirTextoOficialNaHistoria() throws Exception {
        mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Décadas de resistência e culto às velhas tradições das mídias físicas")))
                .andExpect(content().string(containsString(
                        "inicialmente batizado como Zine Death Metal")))
                .andExpect(content().string(containsString(
                        "o projeto começou a ganhar forma no isolamento da zona rural")))
                .andExpect(content().string(containsString(
                        "evoluindo até se tornar a força que é hoje")))
                .andExpect(content().string(containsString(
                        "initially baptized as Zine Death Metal")))
                .andExpect(content().string(containsString("/assets/divisor-edicoes.webp")))
                .andExpect(content().string(not(containsString("assets/images/divisor-edicoes.png"))));
    }

    @Test
    void deveRenderizarPrivacidadeComDivisorPadronizado() throws Exception {
        mockMvc.perform(get("/privacidade"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<span class=\"tape-tag blood\">MANIFESTO DE INTEGRIDADE</span>")))
                .andExpect(content().string(containsString("/assets/divisor-edicoes.webp")))
                .andExpect(content().string(not(containsString("<div class=\"divider\">"))));
    }

    @Test
    void deveRenderizarBuscaDeEntrevistasAcimaDeEdicoesDisponiveisNaHome() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"band-interview-search-form\"")))
                .andExpect(content().string(containsString("id=\"band-interview-search-input\"")))
                .andExpect(content().string(containsString("id=\"band-interview-search-results\"")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        int posBusca = html.indexOf("id=\"pesquisa-entrevistas\"");
        int posEdicoes = html.indexOf("id=\"edicoes-disponiveis\"");
        org.assertj.core.api.Assertions.assertThat(posBusca).isPositive().isLessThan(posEdicoes);
        var busca = Jsoup.parse(html).expectFirst("#pesquisa-entrevistas form[role=search]");
        var campo = busca.expectFirst("input[type=search]");
        var rotulo = busca.expectFirst("label[for=" + campo.id() + "]");
        org.assertj.core.api.Assertions.assertThat(rotulo.text()).isNotBlank();
        org.assertj.core.api.Assertions.assertThat(rotulo.hasClass("visually-hidden"))
                .as("O nome do campo deve continuar visível depois de digitar uma banda")
                .isFalse();
    }

    @Test
    void deveResponderApiPublicaDeBuscaDeEntrevistas() throws Exception {
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);

        mockMvc.perform(get("/api/entrevistas/buscar").param("q", "diabo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].edicao.editionNumber").value(58))
                .andExpect(jsonPath("$[0].edicao.detailUrl").value("/edicoes/pt/58"))
                .andExpect(jsonPath("$[0].bandasEncontradas[0]").value("Diabolizer"));

        mockMvc.perform(get("/api/entrevistas/buscar").param("q", "inexistente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/entrevistas/buscar").param("q", "d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveExibirVideoDaUltimaEdicaoPublicadaNaHomeQuandoNaoHaManual() throws Exception {
        EdicaoFormDTO form = new EdicaoFormDTO();
        form.setNumeroEdicao(60);
        form.setIdioma(IdiomaEdicao.PT);
        form.setTitulo("Armamento Bélico Zine #60");
        form.setSubtitulo("Subtítulo #60");
        form.setMesLancamento("Novembro");
        form.setAnoLancamento(2026);
        form.setAnoRevista("Ano 18");
        form.setPaginas(68);
        form.setPreco(new BigDecimal("35.00"));
        form.setStatusEstoque(StatusEstoque.AVAILABLE);
        form.setDescricao("Descrição #60");
        form.setPublicado(true);
        form.setYoutubeUrl("https://www.youtube.com/watch?v=3JZ_D3ELwOQ");
        form.setCapa(criarPng("capa-60.png"));
        form.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Vulcão", "Brasil", "Death Metal", null)));
        edicaoService.criar(form);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-youtube-id=\"3JZ_D3ELwOQ\"")))
                .andExpect(content().string(containsString("https://i.ytimg.com/vi/3JZ_D3ELwOQ/hqdefault.jpg")))
                .andExpect(content().string(containsString("[ARMAMENTO BÉLICO ZINE #60]")));
    }

    @Test
    void deveExibirNovaDescricaoNoCardDoYoutubeNaHome() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Apresentações das edições lançadas, comentários de materiais diversos e sons das bandas entrevistadas.")))
                .andExpect(content().string(not(containsString("Entrevistas em vídeo"))))
                .andExpect(content().string(not(containsString("youtube-features"))));
    }

    @Test
    void deveExibirTituloESubtituloAtualizadosNaSecaoDeEdicoesDaHome() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

        var doc = Jsoup.parse(html);
        var editionsSection = doc.expectFirst("section#edicoes-disponiveis");
        org.assertj.core.api.Assertions.assertThat(editionsSection.expectFirst("h2[data-i18n=section_editions_title]").text())
                .isEqualTo("Lançamentos recentes disponíveis");
        org.assertj.core.api.Assertions.assertThat(editionsSection.expectFirst("p.sub-title[data-i18n=section_editions_sub]").text())
                .isEqualTo("Tiragens limitadas • Nada digital, apenas impresso");

        String js = java.nio.file.Files.readString(
                Path.of("src/main/resources/static/js/script.js"), java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(js)
                .contains("section_editions_title: 'Lançamentos recentes disponíveis'")
                .contains("section_editions_sub: 'Tiragens limitadas • Nada digital, apenas impresso'")
                .contains("section_editions_title: 'Available Recent Releases'")
                .contains("section_editions_sub: 'Limited print runs • Nothing digital, print only'")
                .doesNotContain("Edições Disponíveis em Português")
                .doesNotContain("Tiragens impressas limitadas • Envio para todo o Brasil");
    }

    @Test
    void deveApontarBotaoComprarEdicaoAtualParaMaiorEdicaoPublicadaPorIdioma() throws Exception {
        cadastrar(57, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.SOLDOUT, true);
        cadastrar(59, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, false);
        cadastrar(56, IdiomaEdicao.EN, "12.00", StatusEstoque.AVAILABLE, true);

        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var botao = Jsoup.parse(html).expectFirst(".hero-actions a.btn-blood");
        org.assertj.core.api.Assertions.assertThat(botao.attr("href")).isEqualTo("/edicoes/pt/58");
        org.assertj.core.api.Assertions.assertThat(botao.attr("data-href-pt")).isEqualTo("/edicoes/pt/58");
        org.assertj.core.api.Assertions.assertThat(botao.attr("data-href-en")).isEqualTo("/edicoes/en/56");
    }

    @Test
    void deveUsarFallbackNoBotaoComprarEdicaoAtualQuandoNaoHaEdicaoPublicada() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var botao = Jsoup.parse(html).expectFirst(".hero-actions a.btn-blood");
        org.assertj.core.api.Assertions.assertThat(botao.attr("href")).isEqualTo("#edicoes-disponiveis");
        org.assertj.core.api.Assertions.assertThat(botao.attr("data-href-pt")).isEqualTo("#edicoes-disponiveis");
        org.assertj.core.api.Assertions.assertThat(botao.attr("data-href-en")).isEqualTo("#edicoes-disponiveis");
    }

    @Test
    void deveRenderizarCtaDeAssinaturaNoArquivoComCapaMaisRecenteEContagemPlural() throws Exception {
        cadastrar(55, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(56, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.LOW, true);
        cadastrar(59, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, false); // rascunho ignorado
        cadastrar(60, IdiomaEdicao.EN, "12.00", StatusEstoque.SOLDOUT, true); // EN ignorada

        String capaPt58 = edicaoRepository.findAll().stream()
                .filter(e -> e.getIdioma() == IdiomaEdicao.PT && Integer.valueOf(58).equals(e.getNumeroEdicao()))
                .findFirst()
                .orElseThrow()
                .getCapaPath();

        String html = mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalEsgotadasPt", 2L))
                .andExpect(model().attributeExists("edicaoMaisRecentePt"))
                .andExpect(content().string(not(containsString("Procurando edições clássicas"))))
                .andExpect(content().string(not(containsString("Consultar Acervo Raro via WhatsApp"))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var doc = Jsoup.parse(html);
        var main = doc.expectFirst("main");
        org.assertj.core.api.Assertions.assertThat(main.html())
                .doesNotContain("wa.me/5527981076157");
        var cta = doc.expectFirst("#cta-assinatura-arquivo");
        org.assertj.core.api.Assertions.assertThat(cta.text())
                .contains("2 edições já esgotaram no catálogo")
                .contains("ESGOTADO")
                .contains("R$ 20,00")
                .contains("Última lançada • Edição #58");
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst("a.archive-sub-btn").attr("href"))
                .isEqualTo("/assinatura");
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst(".archive-sub-cover-img").attr("src"))
                .isEqualTo("/uploads/" + capaPt58);
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst(".archive-sub-cover-img").attr("alt"))
                .contains("#58");
        org.assertj.core.api.Assertions.assertThat(cta.select(".archive-sub-corner-stamp"))
                .isEmpty();
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst(".archive-sub-cover-stage").text())
                .doesNotContain("ESGOTADO");
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst(".archive-sub-visual").text())
                .doesNotContain("ESGOTADO");
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst(".archive-sub-lead").text())
                .isEqualTo("Não espere a próxima edição esgotar. Assine o Armamento Bélico Zine e garanta cada novo exemplar impresso direto no seu endereço, antes que desapareça do catálogo.");
    }

    @Test
    void deveRenderizarCtaDeAssinaturaNoArquivoComContagemSingular() throws Exception {
        cadastrar(55, IdiomaEdicao.PT, "25.00", StatusEstoque.SOLDOUT, true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);

        String html = mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalEsgotadasPt", 1L))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var cta = Jsoup.parse(html).expectFirst("#cta-assinatura-arquivo");
        org.assertj.core.api.Assertions.assertThat(cta.text())
                .contains("1 edição já esgotou no catálogo")
                .doesNotContain("1 edições");
    }

    @Test
    void deveRenderizarCtaDeAssinaturaNoArquivoSemEsgotadas() throws Exception {
        cadastrar(58, IdiomaEdicao.PT, "30.00", StatusEstoque.AVAILABLE, true);

        String html = mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalEsgotadasPt", 0L))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var cta = Jsoup.parse(html).expectFirst("#cta-assinatura-arquivo");
        org.assertj.core.api.Assertions.assertThat(cta.text())
                .contains("Tiragens físicas limitadas — não espere esgotar")
                .doesNotContain("0 edições");
    }

    @Test
    void deveRenderizarCtaDeAssinaturaNoArquivoSemCapaQuandoBancoEstiverVazio() throws Exception {
        String html = mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("totalEsgotadasPt", 0L))
                .andReturn()
                .getResponse()
                .getContentAsString();

        var cta = Jsoup.parse(html).expectFirst("#cta-assinatura-arquivo");
        org.assertj.core.api.Assertions.assertThat(cta.expectFirst("a.archive-sub-btn").attr("href"))
                .isEqualTo("/assinatura");
        org.assertj.core.api.Assertions.assertThat(cta.text())
                .contains("Tiragens físicas limitadas — não espere esgotar");
        org.assertj.core.api.Assertions.assertThat(cta.select(".archive-sub-visual")).isEmpty();
    }

    @Test
    void deveAtualizarTituloEntrevistasEOcultarPrecoEmCardsEsgotadosNoJsECss() throws Exception {
        String js = java.nio.file.Files.readString(
                Path.of("src/main/resources/static/js/script.js"), java.nio.charset.StandardCharsets.UTF_8);
        String css = java.nio.file.Files.readString(
                Path.of("src/main/resources/static/css/style.css"), java.nio.charset.StandardCharsets.UTF_8);

        org.assertj.core.api.Assertions.assertThat(js)
                .contains("edition_interviews_title: 'Entidades Entrevistadas'")
                .contains("edition_interviews_title: 'Interviewed Entities'")
                .doesNotContain("Hordas & Artistas Entrevistados")
                .doesNotContain("Interviewed Hordes & Artists")
                .contains("const priceHtml = !isSoldOut")
                .contains("product-price-bar${isSoldOut ? ' is-soldout' : ''}")
                .contains("${priceHtml}");

        org.assertj.core.api.Assertions.assertThat(css)
                .contains(".product-price-bar.is-soldout .btn-sold-out")
                .contains("width: 100%;");
    }

    @Test
    void deveExibirLinksCorretosDasRedesSociaisNoRodape() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var links = Jsoup.parse(html).select("footer.site-footer .footer-socials a.social-link-btn");
        List<String> hrefs = links.stream().map(a -> a.attr("href")).toList();

        org.assertj.core.api.Assertions.assertThat(hrefs).containsExactly(
                "https://www.youtube.com/@armamentobelicozine",
                "https://www.instagram.com/revistadeathmetal/",
                "https://www.facebook.com/zinedeathmetal",
                "https://nascemosmortos.bandcamp.com/",
                "https://wa.me/5527981076157");
    }

    @Test
    void naoDeveExibirBotaoDeContatoPorEmailNoRodape() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var footerLinks = Jsoup.parse(html).select("footer.site-footer .footer-links-list a");
        List<String> hrefs = footerLinks.stream().map(a -> a.attr("href")).toList();
        List<String> textos = footerLinks.stream().map(org.jsoup.nodes.Element::text).toList();

        org.assertj.core.api.Assertions.assertThat(hrefs)
                .doesNotContain("mailto:armamento.belico.zine@gmail.com");
        org.assertj.core.api.Assertions.assertThat(textos)
                .doesNotContain("Contato por E-mail")
                .contains("Privacidade & Cookies", "WhatsApp Oficial");
    }

    @Test
    void deveExibirLinksCorretosDasRedesSociaisNoHero() throws Exception {
        String html = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var links = Jsoup.parse(html).select(".hero-socials-links a.hero-social-link");
        List<String> hrefs = links.stream().map(a -> a.attr("href")).toList();

        org.assertj.core.api.Assertions.assertThat(hrefs).containsExactly(
                "https://www.facebook.com/zinedeathmetal",
                "https://www.instagram.com/revistadeathmetal/",
                "https://www.youtube.com/@armamentobelicozine");
    }

    @Test
    void deveRenderizarFiltroDeAnoEPaginacaoNoArquivoComMagazineYearNoJson() throws Exception {
        EdicaoFormDTO pt18 = new EdicaoFormDTO();
        pt18.setNumeroEdicao(58);
        pt18.setIdioma(IdiomaEdicao.PT);
        pt18.setTitulo("Armamento Bélico #58");
        pt18.setSubtitulo("Subtítulo #58");
        pt18.setMesLancamento("Agosto");
        pt18.setAnoLancamento(2026);
        pt18.setAnoRevista("Ano 18");
        pt18.setPaginas(68);
        pt18.setPreco(new BigDecimal("30.00"));
        pt18.setStatusEstoque(StatusEstoque.AVAILABLE);
        pt18.setDescricao("Descrição #58");
        pt18.setPublicado(true);
        pt18.setCapa(criarPng("capa-58.png"));
        pt18.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Diabolizer", "Turquia", "Death Metal", null)));
        edicaoService.criar(pt18);

        EdicaoFormDTO pt01 = new EdicaoFormDTO();
        pt01.setNumeroEdicao(1);
        pt01.setIdioma(IdiomaEdicao.PT);
        pt01.setTitulo("Armamento Bélico #1");
        pt01.setSubtitulo("Subtítulo #1");
        pt01.setMesLancamento("Junho");
        pt01.setAnoLancamento(2008);
        pt01.setAnoRevista("Ano 1 <script>");
        pt01.setPaginas(24);
        pt01.setPreco(new BigDecimal("15.00"));
        pt01.setStatusEstoque(StatusEstoque.SOLDOUT);
        pt01.setDescricao("Descrição #1");
        pt01.setPublicado(true);
        pt01.setCapa(criarPng("capa-1.png"));
        edicaoService.criar(pt01);

        EdicaoFormDTO en18 = new EdicaoFormDTO();
        en18.setNumeroEdicao(58);
        en18.setIdioma(IdiomaEdicao.EN);
        en18.setTitulo("Armamento Bélico #58 [ENG]");
        en18.setSubtitulo("Subtitle #58");
        en18.setMesLancamento("August");
        en18.setAnoLancamento(2026);
        en18.setAnoRevista("Year 18");
        en18.setPaginas(68);
        en18.setPreco(new BigDecimal("12.00"));
        en18.setStatusEstoque(StatusEstoque.AVAILABLE);
        en18.setDescricao("Description #58");
        en18.setPublicado(true);
        en18.setCapa(criarPng("capa-58-en.png"));
        edicaoService.criar(en18);

        String html = mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        var doc = Jsoup.parse(html);
        var filters = doc.expectFirst(".archive-filters");
        var filterButtons = filters.select("button.filter-btn");
        org.assertj.core.api.Assertions.assertThat(filterButtons).hasSize(3);
        org.assertj.core.api.Assertions.assertThat(filterButtons.get(0).attr("aria-pressed")).isEqualTo("true");
        org.assertj.core.api.Assertions.assertThat(filterButtons.get(1).attr("aria-pressed")).isEqualTo("false");
        org.assertj.core.api.Assertions.assertThat(filterButtons.get(2).attr("aria-pressed")).isEqualTo("false");
        org.assertj.core.api.Assertions.assertThat(filterButtons.get(2).attr("data-filter")).isEqualTo("soldout");

        var yearSelect = filters.expectFirst("select#archive-year-filter[name=ano]");
        var yearLabel = filters.expectFirst("label[for=archive-year-filter]");
        org.assertj.core.api.Assertions.assertThat(yearLabel.text()).isNotBlank();
        org.assertj.core.api.Assertions.assertThat(yearSelect.selectFirst("option[value=all]")).isNotNull();

        var paginationNav = doc.expectFirst("nav#archive-pagination");
        org.assertj.core.api.Assertions.assertThat(paginationNav.hasAttr("aria-label")).isTrue();
        org.assertj.core.api.Assertions.assertThat(paginationNav.hasAttr("hidden")).isTrue();

        String rawJson = doc.expectFirst("script#catalog-page-data").data();
        org.assertj.core.api.Assertions.assertThat(rawJson)
                .contains("\"magazineYear\":\"Ano 18\"")
                .contains("\"magazineYear\":\"Ano 1 \\u003cscript\\u003e\"")
                .contains("\"magazineYear\":\"Year 18\"")
                .doesNotContain("<script>");
    }

    @Test
    void deveRenderizarTelaDeEntradaParaVisitantesAnonimosEmPaginasPublicas() throws Exception {
        for (String route : List.of("/", "/arquivo")) {
            String html = mockMvc.perform(get(route))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString();

            var doc = Jsoup.parse(html);
            var headScripts = doc.head().select("script");
            org.assertj.core.api.Assertions.assertThat(headScripts.stream().map(s -> s.data()))
                    .anyMatch(data -> data.contains("ab_entry_gate_passed") && data.contains("entry-gate-pending"));

            var dialog = doc.expectFirst("dialog#entry-gate-dialog");
            org.assertj.core.api.Assertions.assertThat(dialog.attr("closedby")).isEqualTo("none");
            org.assertj.core.api.Assertions.assertThat(dialog.attr("aria-labelledby")).isEqualTo("entry-gate-question");
            org.assertj.core.api.Assertions.assertThat(dialog.hasAttr("role")).isFalse();
            org.assertj.core.api.Assertions.assertThat(dialog.hasAttr("aria-modal")).isFalse();

            var artworkStage = dialog.expectFirst("#entry-gate-artwork-stage.entry-gate-artwork-stage");

            var artwork = artworkStage.expectFirst("img#entry-gate-artwork.entry-gate-artwork.entry-gate-artwork--default");
            org.assertj.core.api.Assertions.assertThat(artwork.attr("src")).isEqualTo("/assets/baphomet-gate.webp");
            org.assertj.core.api.Assertions.assertThat(artwork.attr("alt")).isEmpty();
            org.assertj.core.api.Assertions.assertThat(artwork.attr("width")).isEqualTo("415");
            org.assertj.core.api.Assertions.assertThat(artwork.attr("height")).isEqualTo("553");
            org.assertj.core.api.Assertions.assertThat(artwork.attr("loading")).isEqualTo("lazy");
            org.assertj.core.api.Assertions.assertThat(artwork.attr("decoding")).isEqualTo("async");

            var deniedArtwork = artworkStage.expectFirst("img#entry-gate-artwork-denied.entry-gate-artwork.entry-gate-artwork--denied");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("src")).isEqualTo("/assets/baphomet-gate-denied.webp");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("alt")).isEmpty();
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("width")).isEqualTo("415");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("height")).isEqualTo("553");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("loading")).isEqualTo("lazy");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("fetchpriority")).isEqualTo("low");
            org.assertj.core.api.Assertions.assertThat(deniedArtwork.attr("decoding")).isEqualTo("async");

            var content = dialog.expectFirst("#entry-gate-content.entry-gate-content");
            var question = content.expectFirst("#entry-gate-question");
            org.assertj.core.api.Assertions.assertThat(question.text())
                    .isEqualTo("Antes de continuarmos, você é cristão, judeu ou muçulmano?");

            var yesBtn = content.expectFirst("button#entry-gate-yes-btn");
            org.assertj.core.api.Assertions.assertThat(yesBtn.text()).isEqualTo("SIM");
            org.assertj.core.api.Assertions.assertThat(yesBtn.attr("type")).isEqualTo("button");

            var noBtn = content.expectFirst("button#entry-gate-no-btn");
            org.assertj.core.api.Assertions.assertThat(noBtn.text()).isEqualTo("NÃO");
            org.assertj.core.api.Assertions.assertThat(noBtn.attr("type")).isEqualTo("button");
            org.assertj.core.api.Assertions.assertThat(noBtn.hasAttr("autofocus")).isTrue();

            var denied = content.expectFirst("p#entry-gate-denied");
            org.assertj.core.api.Assertions.assertThat(denied.attr("role")).isEqualTo("alert");
            org.assertj.core.api.Assertions.assertThat(denied.hasAttr("hidden")).isTrue();
            org.assertj.core.api.Assertions.assertThat(denied.text())
                    .isEqualTo("Lamento, mas este conteúdo não foi feito para você!");
        }
    }
}
