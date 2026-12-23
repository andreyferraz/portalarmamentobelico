package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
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
import org.springframework.test.web.servlet.MvcResult;

import com.armamentobelico.portalarmamentobelico.dto.EdicaoFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.NoticiaFormDTO;
import com.armamentobelico.portalarmamentobelico.model.EstiloTag;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.repository.NoticiaRepository;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;
import com.armamentobelico.portalarmamentobelico.service.NoticiaService;

@SpringBootTest
@AutoConfigureMockMvc
class SeoTechnicalTests {

    private static final String BASE_URL = "https://www.armamentobelicozine.com";

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("seo-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EdicaoService edicaoService;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @Autowired
    private NoticiaService noticiaService;

    @Autowired
    private NoticiaRepository noticiaRepository;

    @BeforeEach
    void limparBanco() {
        noticiaRepository.deleteAll();
        edicaoRepository.deleteAll();
    }

    private MockMultipartFile criarPng(String nome) throws IOException {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("arquivo", nome, "image/png", baos.toByteArray());
    }

    private void cadastrarEdicao(int numero, IdiomaEdicao idioma, String titulo, StatusEstoque estoque, boolean publicado)
            throws IOException {
        EdicaoFormDTO form = new EdicaoFormDTO();
        form.setNumeroEdicao(numero);
        form.setIdioma(idioma);
        form.setTitulo(titulo);
        form.setSubtitulo(idioma == IdiomaEdicao.PT ? "Subtítulo nacional #" + numero : "International edition #" + numero);
        form.setMesLancamento(idioma == IdiomaEdicao.PT ? "Agosto" : "August");
        form.setAnoLancamento(2026);
        form.setAnoRevista(idioma == IdiomaEdicao.PT ? "Ano 18" : "Year 18");
        form.setPaginas(68);
        form.setPreco(new BigDecimal(idioma == IdiomaEdicao.PT ? "30.00" : "12.00"));
        form.setStatusEstoque(estoque);
        form.setDescricao("Descrição completa da edição #" + numero + " com entrevistas extremas.");
        form.setPublicado(publicado);
        form.setCapa(criarPng("capa-" + numero + "-" + idioma.getSlug() + ".png"));
        form.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Diabolizer", "Turquia", "Death Metal", null)));
        edicaoService.criar(form);
    }

    private void cadastrarNoticia(String slug, String tituloPt, boolean publicado) throws IOException {
        NoticiaFormDTO form = new NoticiaFormDTO();
        form.setSlug(slug);
        form.setTituloPt(tituloPt);
        form.setCategoriaPt("Death Metal");
        form.setAutor("Editoria Armamento Bélico");
        form.setDataPublicacao(LocalDate.of(2026, 8, 24));
        form.setResumoPt("Resumo exclusivo sobre o lançamento underground de " + tituloPt);
        form.setConteudoHtmlPt("<p>Texto completo da notícia sobre metal extremo.</p>");
        form.setImagemDestaque(criarPng("noticia-" + slug + ".png"));
        form.setTags(List.of(new NoticiaFormDTO.TagFormItem("Death Metal", EstiloTag.BLOOD)));
        form.setPublicado(publicado);
        noticiaService.criar(form);
    }

    @Test
    void deveServirRobotsTxtComSitemapECacheSemCriarSessao() throws Exception {
        MvcResult result = mockMvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(body)
                .contains("User-agent: *")
                .contains("Allow: /")
                .contains("Disallow: /admin")
                .contains("Disallow: /api/")
                .contains("Disallow: /login")
                .contains("Sitemap: " + BASE_URL + "/sitemap.xml");

        assertThat(result.getResponse().getHeader("Cache-Control"))
                .isNotNull()
                .contains("public");
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void deveGerarSitemapXmlDinamicoComRotasEstaticasEdicoesBilinguesENoticiasPublicadas() throws Exception {
        cadastrarEdicao(58, IdiomaEdicao.PT, "Armamento Bélico #58", StatusEstoque.AVAILABLE, true);
        cadastrarEdicao(58, IdiomaEdicao.EN, "Armamento Bélico #58 [ENG]", StatusEstoque.AVAILABLE, true);
        cadastrarEdicao(59, IdiomaEdicao.PT, "Armamento Bélico #59 Rascunho", StatusEstoque.AVAILABLE, false);
        cadastrarNoticia("lancamento-58", "Lançamento Edição #58", true);
        cadastrarNoticia("rascunho-secreto", "Rascunho Secreto", false);

        MvcResult result = mockMvc.perform(get("/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/xml"))
                .andReturn();

        String xml = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getHeader("Cache-Control"))
                .isNotNull()
                .contains("public");

        // Deve ser XML bem-formado com namespaces
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        var xmlDoc = factory.newDocumentBuilder()
                .parse(new java.io.ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        assertThat(xmlDoc.getDocumentElement().getLocalName()).isEqualTo("urlset");

        assertThat(xml)
                .contains("<loc>" + BASE_URL + "/</loc>")
                .contains("<loc>" + BASE_URL + "/historia</loc>")
                .contains("<loc>" + BASE_URL + "/arquivo</loc>")
                .contains("<loc>" + BASE_URL + "/noticias</loc>")
                .contains("<loc>" + BASE_URL + "/indique</loc>")
                .contains("<loc>" + BASE_URL + "/aliados</loc>")
                .contains("<loc>" + BASE_URL + "/assinatura</loc>")
                .contains("<loc>" + BASE_URL + "/privacidade</loc>")
                .contains("<loc>" + BASE_URL + "/edicoes/pt/58</loc>")
                .contains("<loc>" + BASE_URL + "/edicoes/en/58</loc>")
                .contains("<loc>" + BASE_URL + "/noticias/lancamento-58</loc>")
                .contains("hreflang=\"pt-BR\"")
                .contains("hreflang=\"en\"")
                .contains("hreflang=\"x-default\"")
                .contains("<lastmod>")
                .doesNotContain("/edicoes/pt/59")
                .doesNotContain("/noticias/rascunho-secreto")
                .doesNotContain(BASE_URL + "/eventos");
    }

    @Test
    void deveServirFaviconIcoValidoComCachePublicoESemSessao() throws Exception {
        MvcResult result = mockMvc.perform(get("/favicon.ico"))
                .andExpect(status().isOk())
                .andReturn();

        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertThat(bytes.length).isGreaterThan(22);
        // Header ICO: 00 00 01 00
        assertThat(bytes[0]).isEqualTo((byte) 0x00);
        assertThat(bytes[1]).isEqualTo((byte) 0x00);
        assertThat(bytes[2]).isEqualTo((byte) 0x01);
        assertThat(bytes[3]).isEqualTo((byte) 0x00);
        assertThat(result.getResponse().getHeader("Cache-Control"))
                .isNotNull()
                .contains("max-age=2592000")
                .contains("public");
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void deveRedirecionarIndexEAtalhoEdicaoCom301EMarcarApisComXRobotsTag() throws Exception {
        cadastrarEdicao(58, IdiomaEdicao.PT, "Armamento Bélico #58", StatusEstoque.AVAILABLE, true);

        mockMvc.perform(get("/index"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", "/"));

        mockMvc.perform(get("/edicoes/58"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", "/edicoes/pt/58"));

        mockMvc.perform(get("/api/entrevistas/buscar").param("q", "Diabolizer"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Robots-Tag", "noindex"));

        mockMvc.perform(get("/api/indicacoes/verificar").param("nome", "Diabolizer").param("pais", "Turquia"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Robots-Tag", "noindex"));
    }

    @Test
    void deveEmitirMetaTagsUnicasCanonicalOgTwitterJsonLdEUnicoH1EmTodasPaginasPublicas() throws Exception {
        cadastrarEdicao(58, IdiomaEdicao.PT, "Armamento Bélico #58", StatusEstoque.LOW, true);
        cadastrarEdicao(58, IdiomaEdicao.EN, "Armamento Bélico #58 [ENG]", StatusEstoque.AVAILABLE, true);
        cadastrarNoticia("especial-death", "Especial </script> Death Metal", true);

        List<String> rotas = List.of(
                "/",
                "/historia",
                "/arquivo",
                "/noticias",
                "/noticias/especial-death",
                "/edicoes/pt/58",
                "/edicoes/en/58",
                "/indique",
                "/aliados",
                "/assinatura",
                "/privacidade");

        Set<String> titles = new HashSet<>();
        Set<String> descriptions = new HashSet<>();

        for (String rota : rotas) {
            String html = mockMvc.perform(get(rota))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString(StandardCharsets.UTF_8);

            Document doc = Jsoup.parse(html);

            String expectedLang = rota.equals("/edicoes/en/58") ? "en" : "pt-BR";
            assertThat(doc.selectFirst("html").attr("lang"))
                    .as("lang em %s", rota)
                    .isEqualTo(expectedLang);

            String title = doc.title();
            assertThat(title).as("title em %s", rota).isNotBlank();
            titles.add(title);

            Element desc = doc.expectFirst("meta[name=description]");
            assertThat(desc.attr("content")).as("description em %s", rota).isNotBlank();
            descriptions.add(desc.attr("content"));

            Element canonical = doc.expectFirst("link[rel=canonical]");
            String expectedCanonical = BASE_URL + rota;
            assertThat(canonical.attr("href"))
                    .as("canonical em %s", rota)
                    .isEqualTo(expectedCanonical);

            Element robots = doc.expectFirst("meta[name=robots]");
            assertThat(robots.attr("content")).as("robots em %s", rota).isEqualTo("index, follow");

            assertThat(doc.expectFirst("meta[property=og:site_name]").attr("content")).isEqualTo("Armamento Bélico Zine");
            assertThat(doc.expectFirst("meta[property=og:title]").attr("content")).isNotBlank();
            assertThat(doc.expectFirst("meta[property=og:description]").attr("content")).isEqualTo(desc.attr("content"));
            assertThat(doc.expectFirst("meta[property=og:url]").attr("content")).isEqualTo(expectedCanonical);
            assertThat(doc.expectFirst("meta[property=og:image]").attr("content")).startsWith(BASE_URL + "/");
            assertThat(doc.expectFirst("meta[name=twitter:card]").attr("content")).isEqualTo("summary_large_image");

            Elements jsonLdScripts = doc.select("script[type='application/ld+json']");
            assertThat(jsonLdScripts).as("JSON-LD em %s", rota).isNotEmpty();
            String allJsonLd = jsonLdScripts.stream().map(Element::data).collect(Collectors.joining("\n"));
            assertThat(allJsonLd).contains("\"@context\":\"https://schema.org\"");
            assertThat(allJsonLd).doesNotContain("</script>");

            // Apenas 1 único <h1> por página pública (mesmo para visitantes anônimos com modais)
            Elements h1s = doc.select("h1");
            assertThat(h1s).as("Quantidade de <h1> em %s", rota).hasSize(1);

            // Entry gate preservado com data-nosnippet e pergunta em <h2>
            Element gate = doc.expectFirst("dialog#entry-gate-dialog");
            assertThat(gate.hasAttr("data-nosnippet")).as("data-nosnippet no gate em %s", rota).isTrue();
            assertThat(gate.expectFirst("#entry-gate-question").tagName()).isEqualTo("h2");

            // Modal de login admin com título em <h2>
            assertThat(doc.expectFirst("#admin-login-title").tagName()).isEqualTo("h2");
        }

        assertThat(titles).hasSize(rotas.size());
        assertThat(descriptions).hasSize(rotas.size());

        // Verificações específicas da edição bilíngue (hreflang + Product/Offer + fetchpriority)
        Document edicaoPt = Jsoup.parse(mockMvc.perform(get("/edicoes/pt/58"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(edicaoPt.expectFirst("meta[property=og:type]").attr("content")).isEqualTo("product");
        assertThat(edicaoPt.select("link[rel=alternate][hreflang=pt-BR]").attr("href"))
                .isEqualTo(BASE_URL + "/edicoes/pt/58");
        assertThat(edicaoPt.select("link[rel=alternate][hreflang=en]").attr("href"))
                .isEqualTo(BASE_URL + "/edicoes/en/58");
        assertThat(edicaoPt.select("link[rel=alternate][hreflang=x-default]").attr("href"))
                .isEqualTo(BASE_URL + "/edicoes/pt/58");
        assertThat(edicaoPt.select("script[type='application/ld+json']").stream().map(Element::data).collect(Collectors.joining("\n")))
                .contains("\"@type\":\"Product\"")
                .contains("\"priceCurrency\":\"BRL\"")
                .contains("LimitedAvailability")
                .contains("\"@type\":\"BreadcrumbList\"");
        assertThat(edicaoPt.expectFirst("img#edition-main-photo").attr("fetchpriority")).isEqualTo("high");

        // Verificações específicas da notícia (NewsArticle + escape XSS + <time> + fetchpriority)
        Document noticiaDoc = Jsoup.parse(mockMvc.perform(get("/noticias/especial-death"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(noticiaDoc.expectFirst("meta[property=og:type]").attr("content")).isEqualTo("article");
        assertThat(noticiaDoc.select("script[type='application/ld+json']").stream().map(Element::data).collect(Collectors.joining("\n")))
                .contains("\"@type\":\"NewsArticle\"")
                .contains("\\u003c/script\\u003e")
                .contains("\"datePublished\":\"2026-08-24\"")
                .contains("\"@type\":\"BreadcrumbList\"");
        assertThat(noticiaDoc.selectFirst("time[datetime=2026-08-24]")).isNotNull();
        assertThat(noticiaDoc.expectFirst(".article-featured-img img").attr("fetchpriority")).isEqualTo("high");
    }

    @Test
    void deveEmitirNoindexEmParametrosDeLoginBuscaFiltrosErroETemplatesAdmin() throws Exception {
        for (String rotaNoindex : List.of(
                "/?login=required",
                "/?loginError=true",
                "/noticias?busca=death",
                "/noticias?tag=Death+Metal",
                "/arquivo?estoque=soldout",
                "/indique?banda=Diabolizer")) {
            Document doc = Jsoup.parse(mockMvc.perform(get(rotaNoindex))
                    .andExpect(status().isOk())
                    .andReturn()
                    .getResponse()
                    .getContentAsString(StandardCharsets.UTF_8));
            assertThat(doc.expectFirst("meta[name=robots]").attr("content"))
                    .as("robots em %s", rotaNoindex)
                    .isEqualTo("noindex, follow");
        }

        // Página de erro (404) deve ter noindex, nofollow e sem canonical
        Document errorDoc = Jsoup.parse(mockMvc.perform(get("/eventos"))
                .andExpect(status().isNotFound())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8));
        assertThat(errorDoc.expectFirst("meta[name=robots]").attr("content")).isEqualTo("noindex, nofollow");
        assertThat(errorDoc.selectFirst("link[rel=canonical]")).isNull();

        // Todos os 14 templates admin devem conter meta robots noindex, nofollow
        try (Stream<Path> walk = Files.walk(Path.of("src/main/resources/templates/admin"))) {
            List<Path> adminTemplates = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".html"))
                    .sorted()
                    .toList();
            assertThat(adminTemplates).hasSize(14);
            for (Path template : adminTemplates) {
                Document doc = Jsoup.parse(Files.readString(template, StandardCharsets.UTF_8));
                Element robots = doc.selectFirst("meta[name=robots]");
                assertThat(robots).as("meta robots em %s", template).isNotNull();
                assertThat(robots.attr("content")).isEqualTo("noindex, nofollow");
            }
        }
    }

    @Test
    void deveRenderizarCardsEPaginacaoRastreavelViaSsrNaHomeENoArquivo() throws Exception {
        for (int i = 45; i <= 58; i++) {
            StatusEstoque st = (i == 55) ? StatusEstoque.SOLDOUT : StatusEstoque.AVAILABLE;
            cadastrarEdicao(i, IdiomaEdicao.PT, "Armamento Bélico #" + i, st, true);
        }

        // Home: 4 cards SSR dentro de #products-grid-container + <main> contendo hero h1
        Document home = Jsoup.parse(mockMvc.perform(get("/"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(home.selectFirst("main h1.hero-logo-title")).isNotNull();
        Elements homeCards = home.select("#products-grid-container article.product-card");
        assertThat(homeCards).hasSize(4);
        assertThat(home.select("#products-grid-container a[href='/edicoes/pt/58']")).isNotEmpty();
        assertThat(home.select("#products-grid-container a[href='/edicoes/pt/55']")).isEmpty();

        // Arquivo página 1: 12 cards SSR + paginação SSR visível com link real para página 2
        Document arq1 = Jsoup.parse(mockMvc.perform(get("/arquivo"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(arq1.select("#products-grid-container article.product-card")).hasSize(12);
        assertThat(arq1.select("#products-grid-container a[href='/edicoes/pt/58']")).isNotEmpty();
        Element pagNav = arq1.expectFirst("nav#archive-pagination");
        assertThat(pagNav.hasAttr("hidden")).isFalse();
        assertThat(pagNav.select("a.archive-page-btn[href='/arquivo?pagina=2']")).isNotEmpty();

        // Arquivo página 2: 2 cards restantes SSR e canonical apontando para página 2
        Document arq2 = Jsoup.parse(mockMvc.perform(get("/arquivo").param("pagina", "2"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(arq2.select("#products-grid-container article.product-card")).hasSize(2);
        assertThat(arq2.expectFirst("link[rel=canonical]").attr("href")).isEqualTo(BASE_URL + "/arquivo?pagina=2");
    }

    @Test
    void deveCarregarFontesViaLinkPreconnectSemImportNoCssERemoverHtmlInvalido() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/static/css/style.css"), StandardCharsets.UTF_8);
        assertThat(css).doesNotContain("@import");

        Document home = Jsoup.parse(mockMvc.perform(get("/"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(home.selectFirst("link[rel=preconnect][href='https://fonts.googleapis.com']")).isNotNull();
        assertThat(home.selectFirst("link[rel=preconnect][href='https://fonts.gstatic.com']")).isNotNull();
        assertThat(home.selectFirst("link[rel=stylesheet][href*='fonts.googleapis.com/css2']")).isNotNull();

        // Nenhum template público deve manter <header><title> morto nem img com src=""
        try (Stream<Path> files = Files.list(Path.of("src/main/resources/templates"))) {
            for (Path template : files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".html")).toList()) {
                String raw = Files.readString(template, StandardCharsets.UTF_8);
                assertThat(raw).as("Boilerplate morto <header><title> em %s", template)
                        .doesNotContain("<header>\n    <title");
                assertThat(raw).as("Atributo src vazio em %s", template)
                        .doesNotContain("src=\"\"");
            }
        }
    }
}
