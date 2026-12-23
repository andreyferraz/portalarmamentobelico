package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class StaticAssetsOptimizationTests {

    private static final Path ASSETS_DIR = Path.of("src/main/resources/static/assets");
    private static final Path STYLE_CSS = Path.of("src/main/resources/static/css/style.css");
    private static final Path TEMPLATES_DIR = Path.of("src/main/resources/templates");

    private static final List<String> ATIVOS_WEBP = List.of(
            "acervo-edicoes-historia.webp",
            "baphomet-gate.webp",
            "baphomet-gate-denied.webp",
            "capa-edicao-57.webp",
            "capa-edicao-58.webp",
            "cta-assinatura-bg.webp",
            "divisor-edicoes.webp",
            "footer-baphomet-bg.webp",
            "header-menu-bg.webp",
            "hero-banner-bg.webp",
            "logo-armamento-belico.webp",
            "main-wrapper-bg.webp",
            "manifesto-fisico.webp",
            "og-default.webp",
            "youtube-spotlight-bg.webp");

    private static final List<String> ARQUIVOS_REMOVIDOS = List.of(
            "capa-edicao-55.jpg",
            "capa-edicao-56.jpg",
            "capa-edicao-57.jpg",
            "capa-edicao-58.png",
            "cta-assinatura-bg.png",
            "cta-baphomet-assinatura.png",
            "divisor-edicoes.png",
            "footer-baphomet-bg.png",
            "header-menu-bg.png",
            "hero-banner-bg.png",
            "logo-armamento-belico.png",
            "main-wrapper-bg.png",
            "youtube-spotlight-bg.png");

    private static final Pattern ASSET_REF_PATTERN = Pattern.compile("/assets/([A-Za-z0-9._-]+)");

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("assets-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveServirTodosOsAssetsWebpComCachePublicoESemSessao() throws Exception {
        for (String arquivo : ATIVOS_WEBP) {
            MvcResult result = mockMvc.perform(get("/assets/" + arquivo))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith("image/webp"))
                    .andReturn();

            String cacheControl = result.getResponse().getHeader("Cache-Control");
            assertThat(cacheControl)
                    .as("Cache-Control para /assets/%s", arquivo)
                    .isNotNull()
                    .contains("max-age=2592000")
                    .contains("public")
                    .doesNotContain("no-store");
            assertThat(result.getRequest().getSession(false))
                    .as("Sessão não deve ser criada para /assets/%s", arquivo)
                    .isNull();
        }
    }

    @Test
    void deveServirFaviconPng64x64ComCachePublicoESemSessao() throws Exception {
        MvcResult result = mockMvc.perform(get("/assets/favicon.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/png"))
                .andReturn();

        String cacheControl = result.getResponse().getHeader("Cache-Control");
        assertThat(cacheControl)
                .isNotNull()
                .contains("max-age=2592000")
                .contains("public")
                .doesNotContain("no-store");
        assertThat(result.getRequest().getSession(false)).isNull();

        BufferedImage favicon = ImageIO.read(new ByteArrayInputStream(result.getResponse().getContentAsByteArray()));
        assertThat(favicon).isNotNull();
        assertThat(favicon.getWidth()).isEqualTo(64);
        assertThat(favicon.getHeight()).isEqualTo(64);
    }

    @Test
    void deveRespeitarDimensoesOtimizadasNasImagensRedimensionadas() throws IOException {
        int[] divisorDims = lerDimensoesWebp(ASSETS_DIR.resolve("divisor-edicoes.webp"));
        assertThat(divisorDims[0]).isLessThanOrEqualTo(1400).isEqualTo(1400);
        assertThat(divisorDims[1]).isEqualTo(324);

        int[] capa57Dims = lerDimensoesWebp(ASSETS_DIR.resolve("capa-edicao-57.webp"));
        assertThat(capa57Dims[0]).isLessThanOrEqualTo(400).isEqualTo(400);
        assertThat(capa57Dims[1]).isEqualTo(567);

        int[] capa58Dims = lerDimensoesWebp(ASSETS_DIR.resolve("capa-edicao-58.webp"));
        assertThat(capa58Dims[0]).isEqualTo(283);
        assertThat(capa58Dims[1]).isEqualTo(400);

        int[] logoDims = lerDimensoesWebp(ASSETS_DIR.resolve("logo-armamento-belico.webp"));
        assertThat(logoDims[0]).isEqualTo(257);
        assertThat(logoDims[1]).isEqualTo(225);

        Path gateAsset = ASSETS_DIR.resolve("baphomet-gate.webp");
        int[] gateDims = lerDimensoesWebp(gateAsset);
        assertThat(gateDims[0]).isEqualTo(415);
        assertThat(gateDims[1]).isEqualTo(553);
        assertThat(Files.size(gateAsset)).isLessThanOrEqualTo(100 * 1024);

        Path gateDeniedAsset = ASSETS_DIR.resolve("baphomet-gate-denied.webp");
        int[] gateDeniedDims = lerDimensoesWebp(gateDeniedAsset);
        assertThat(gateDeniedDims[0]).isEqualTo(gateDims[0]);
        assertThat(gateDeniedDims[1]).isEqualTo(gateDims[1]);
        assertThat(Files.size(gateDeniedAsset)).isLessThanOrEqualTo(100 * 1024);

        Path ogDefaultAsset = ASSETS_DIR.resolve("og-default.webp");
        int[] ogDims = lerDimensoesWebp(ogDefaultAsset);
        assertThat(ogDims[0]).isEqualTo(1200);
        assertThat(ogDims[1]).isEqualTo(630);
        assertThat(Files.size(ogDefaultAsset)).isLessThanOrEqualTo(100 * 1024);
    }

    @Test
    void deveRemoverOriginaisSubstituidosEImagensOrfas() throws Exception {
        for (String removido : ARQUIVOS_REMOVIDOS) {
            assertThat(ASSETS_DIR.resolve(removido))
                    .as("Arquivo antigo ou órfão deve ter sido removido: %s", removido)
                    .doesNotExist();

            mockMvc.perform(get("/assets/" + removido))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void naoDeveTerReferenciasAntigasOuQuebradasEmCssETemplates() throws IOException {
        validarReferencias(STYLE_CSS);

        try (Stream<Path> walk = Files.walk(TEMPLATES_DIR)) {
            List<Path> templates = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".html"))
                    .sorted()
                    .toList();
            assertThat(templates).isNotEmpty();
            for (Path template : templates) {
                validarReferencias(template);
            }
        }
    }

    @Test
    void deveConfigurarAtributosDeCarregamentoNaHomeHistoriaEAdmin() throws Exception {
        String homeHtml = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        Document home = Jsoup.parse(homeHtml);
        Element favicon = home.expectFirst("link[rel=icon]");
        assertThat(favicon.attr("href")).isEqualTo("/assets/favicon.png");
        assertThat(favicon.attr("type")).isEqualTo("image/png");

        Element headerLogo = home.expectFirst("img.header-logo-img");
        assertThat(headerLogo.attr("src")).isEqualTo("/assets/logo-armamento-belico.webp");
        assertThat(headerLogo.attr("width")).isEqualTo("257");
        assertThat(headerLogo.attr("height")).isEqualTo("225");
        assertThat(headerLogo.attr("decoding")).isEqualTo("async");
        assertThat(headerLogo.attr("loading")).isNotEqualTo("lazy");

        Element heroHeading = home.expectFirst(".hero-content h1.hero-logo-title");
        assertThat(heroHeading.hasAttr("data-i18n")).isFalse();

        Element heroLogo = heroHeading.expectFirst("img.hero-logo-img");
        assertThat(heroLogo.attr("src")).isEqualTo("/assets/logo-armamento-belico.webp");
        assertThat(heroLogo.attr("alt")).isEqualTo("Armamento Bélico Zine");
        assertThat(heroLogo.attr("width")).isEqualTo("257");
        assertThat(heroLogo.attr("height")).isEqualTo("225");
        assertThat(heroLogo.attr("decoding")).isEqualTo("async");
        assertThat(heroLogo.attr("fetchpriority")).isEqualTo("high");
        assertThat(heroLogo.attr("loading")).isNotEqualTo("lazy");

        Element footerLogo = home.expectFirst(".footer-col-brand img");
        assertThat(footerLogo.attr("src")).isEqualTo("/assets/logo-armamento-belico.webp");
        assertThat(footerLogo.attr("width")).isEqualTo("257");
        assertThat(footerLogo.attr("height")).isEqualTo("225");
        assertThat(footerLogo.attr("loading")).isEqualTo("lazy");
        assertThat(footerLogo.attr("decoding")).isEqualTo("async");

        Elements collage = home.select(".band-search-collage img");
        assertThat(collage).hasSize(2);
        assertThat(collage.get(0).attr("src")).isEqualTo("/assets/capa-edicao-57.webp");
        assertThat(collage.get(0).attr("width")).isEqualTo("400");
        assertThat(collage.get(0).attr("height")).isEqualTo("567");
        assertThat(collage.get(0).attr("loading")).isEqualTo("lazy");
        assertThat(collage.get(0).attr("decoding")).isEqualTo("async");

        assertThat(collage.get(1).attr("src")).isEqualTo("/assets/capa-edicao-58.webp");
        assertThat(collage.get(1).attr("width")).isEqualTo("283");
        assertThat(collage.get(1).attr("height")).isEqualTo("400");
        assertThat(collage.get(1).attr("loading")).isEqualTo("lazy");
        assertThat(collage.get(1).attr("decoding")).isEqualTo("async");

        Elements homeDividers = home.select("img.editions-divider");
        assertThat(homeDividers).hasSize(1);
        for (Element divider : homeDividers) {
            assertThat(divider.attr("src")).isEqualTo("/assets/divisor-edicoes.webp");
            assertThat(divider.attr("width")).isEqualTo("1400");
            assertThat(divider.attr("height")).isEqualTo("324");
            assertThat(divider.attr("loading")).isEqualTo("lazy");
            assertThat(divider.attr("decoding")).isEqualTo("async");
        }

        Document indexTemplate = Jsoup.parse(Files.readString(TEMPLATES_DIR.resolve("index.html"), StandardCharsets.UTF_8));
        Elements indexTemplateDividers = indexTemplate.select("img.editions-divider");
        assertThat(indexTemplateDividers).hasSize(2);
        for (Element divider : indexTemplateDividers) {
            assertThat(divider.attr("th:src")).isEqualTo("@{/assets/divisor-edicoes.webp}");
            assertThat(divider.attr("width")).isEqualTo("1400");
            assertThat(divider.attr("height")).isEqualTo("324");
            assertThat(divider.attr("loading")).isEqualTo("lazy");
            assertThat(divider.attr("decoding")).isEqualTo("async");
        }

        String historiaHtml = mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        Document historia = Jsoup.parse(historiaHtml);
        Element topDivider = historia.expectFirst("img.editions-divider");
        assertThat(topDivider.attr("src")).isEqualTo("/assets/divisor-edicoes.webp");
        assertThat(topDivider.attr("width")).isEqualTo("1400");
        assertThat(topDivider.attr("height")).isEqualTo("324");
        assertThat(topDivider.attr("decoding")).isEqualTo("async");
        assertThat(topDivider.attr("loading")).isNotEqualTo("lazy");

        Document historiaTemplate = Jsoup.parse(Files.readString(TEMPLATES_DIR.resolve("historia.html"), StandardCharsets.UTF_8));
        Elements templateDividers = historiaTemplate.select("img.editions-divider");
        assertThat(templateDividers).hasSize(2);
        assertThat(templateDividers.get(0).attr("loading")).isNotEqualTo("lazy");
        assertThat(templateDividers.get(1).attr("loading")).isEqualTo("lazy");
        assertThat(templateDividers.get(1).attr("decoding")).isEqualTo("async");
        assertThat(templateDividers.get(1).attr("width")).isEqualTo("1400");
        assertThat(templateDividers.get(1).attr("height")).isEqualTo("324");

        try (Stream<Path> walk = Files.walk(TEMPLATES_DIR.resolve("admin"))) {
            List<Path> adminTemplates = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".html"))
                    .sorted()
                    .toList();
            assertThat(adminTemplates).hasSize(14);
            for (Path template : adminTemplates) {
                Document doc = Jsoup.parse(Files.readString(template, StandardCharsets.UTF_8));
                Element icon = doc.expectFirst("link[rel=icon]");
                assertThat(icon.attr("th:href"))
                        .as("Favicon em %s", template)
                        .isEqualTo("@{/assets/favicon.png}");

                Element brandLogo = doc.expectFirst("img.sidebar-brand-logo");
                assertThat(brandLogo.attr("th:src"))
                        .as("Logo admin em %s", template)
                        .isEqualTo("@{/assets/logo-armamento-belico.webp}");
                assertThat(brandLogo.attr("width")).isEqualTo("257");
                assertThat(brandLogo.attr("height")).isEqualTo("225");
                assertThat(brandLogo.attr("decoding")).isEqualTo("async");
            }
        }
    }

    private void validarReferencias(Path file) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        Matcher matcher = ASSET_REF_PATTERN.matcher(content);
        while (matcher.find()) {
            String assetName = matcher.group(1);
            if (assetName.endsWith(".png")) {
                assertThat(assetName)
                        .as("Apenas favicon.png pode ser PNG em %s", file)
                        .isEqualTo("favicon.png");
            }
            assertThat(assetName)
                    .as("Não deve referenciar JPG/JPEG em %s", file)
                    .doesNotEndWith(".jpg")
                    .doesNotEndWith(".jpeg");
            assertThat(ASSETS_DIR.resolve(assetName))
                    .as("Asset referenciado em %s deve existir: %s", file, assetName)
                    .exists();
        }
    }

    private int[] lerDimensoesWebp(Path path) throws IOException {
        byte[] data = Files.readAllBytes(path);
        assertThat(data.length).isGreaterThan(20);
        assertThat(new String(data, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(data, 8, 4, StandardCharsets.US_ASCII)).isEqualTo("WEBP");

        int offset = 12;
        while (offset + 8 <= data.length) {
            String fourCc = new String(data, offset, 4, StandardCharsets.US_ASCII);
            int chunkSize = lerInt32LE(data, offset + 4);
            int chunkStart = offset + 8;

            if ("VP8X".equals(fourCc) && chunkStart + 10 <= data.length) {
                int width = lerInt24LE(data, chunkStart + 4) + 1;
                int height = lerInt24LE(data, chunkStart + 7) + 1;
                return new int[] { width, height };
            }
            if ("VP8 ".equals(fourCc) && chunkStart + 10 <= data.length) {
                boolean isKeyFrame = (data[chunkStart] & 0x01) == 0;
                if (isKeyFrame
                        && (data[chunkStart + 3] & 0xFF) == 0x9D
                        && (data[chunkStart + 4] & 0xFF) == 0x01
                        && (data[chunkStart + 5] & 0xFF) == 0x2A) {
                    int width = lerInt16LE(data, chunkStart + 6) & 0x3FFF;
                    int height = lerInt16LE(data, chunkStart + 8) & 0x3FFF;
                    return new int[] { width, height };
                }
            }
            if ("VP8L".equals(fourCc) && chunkStart + 5 <= data.length && (data[chunkStart] & 0xFF) == 0x2F) {
                int bits = lerInt32LE(data, chunkStart + 1);
                int width = (bits & 0x3FFF) + 1;
                int height = ((bits >> 14) & 0x3FFF) + 1;
                return new int[] { width, height };
            }

            offset = chunkStart + chunkSize + (chunkSize & 1);
        }
        throw new IllegalStateException("Não foi possível ler dimensões WebP de " + path);
    }

    private int lerInt16LE(byte[] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
    }

    private int lerInt24LE(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16);
    }

    private int lerInt32LE(byte[] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    @Test
    void deveConfigurarEstiloResponsivoDaLogoNoHero() throws IOException {
        String css = Files.readString(STYLE_CSS, StandardCharsets.UTF_8);
        assertThat(css)
                .contains(".hero-content h1.hero-logo-title")
                .contains(".hero-logo-img")
                .contains("width: min(100%, 257px);")
                .contains("width: min(100%, 210px);")
                .contains("padding: clamp(40px, 4.5vw, 68px) 20px;");
    }
}
