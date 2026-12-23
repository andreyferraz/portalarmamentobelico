package com.armamentobelico.portalarmamentobelico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;

import javax.imageio.ImageIO;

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

import com.armamentobelico.portalarmamentobelico.dto.EdicaoFormDTO;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;

@SpringBootTest
@AutoConfigureMockMvc
class EdicaoPublicControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("public-ctrl-test.db"));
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

    private void cadastrar(int numero, IdiomaEdicao idioma, String preco, boolean publicado) throws IOException {
        cadastrar(numero, idioma, preco, publicado, StatusEstoque.AVAILABLE);
    }

    private void cadastrar(int numero, IdiomaEdicao idioma, String preco, boolean publicado, StatusEstoque statusEstoque)
            throws IOException {
        EdicaoFormDTO form = new EdicaoFormDTO();
        form.setNumeroEdicao(numero);
        form.setIdioma(idioma);
        form.setTitulo("Armamento Bélico #" + numero + (idioma == IdiomaEdicao.EN ? " [ENG]" : ""));
        form.setSubtitulo(idioma == IdiomaEdicao.PT ? "Edição Nacional" : "International English Edition");
        form.setMesLancamento(idioma == IdiomaEdicao.PT ? "Agosto" : "August");
        form.setAnoLancamento(2026);
        form.setAnoRevista(idioma == IdiomaEdicao.PT ? "Ano 18" : "Year 18");
        form.setPaginas(68);
        form.setPreco(new BigDecimal(preco));
        form.setStatusEstoque(statusEstoque);
        form.setDescricao("Descrição completa #" + numero);
        form.setFormato("A5");
        form.setPapelImpressao("Offset 90g");
        form.setTiragem("300 cópias");
        form.setYoutubeUrl("https://www.youtube.com/watch?v=5J1o1DHkekE");
        form.setPublicado(publicado);
        form.setCapa(criarPng("capa-" + numero + ".png"));
        form.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Diabolizer", "Turquia", "Death Metal", null)));
        form.setConteudosExtras(List.of("70 resenhas sem filtros"));
        edicaoService.criar(form);
    }

    @Test
    void deveRenderizarPaginaPublicaPtEEnComJsonEmbutidoEVersaoAlternativa() throws Exception {
        cadastrar(57, IdiomaEdicao.PT, "25.00", true);
        cadastrar(58, IdiomaEdicao.PT, "30.00", true);
        cadastrar(58, IdiomaEdicao.EN, "12.00", true);

        mockMvc.perform(get("/edicoes/pt/58"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"page-edicao\"")))
                .andExpect(content().string(containsString("Armamento Bélico #58")))
                .andExpect(content().string(containsString("R$ 30,00")))
                .andExpect(content().string(containsString("Português (Brasil)")))
                .andExpect(content().string(containsString("Diabolizer")))
                .andExpect(content().string(containsString("id=\"edition-page-data\"")))
                .andExpect(content().string(containsString("\"alternateLangUrl\":\"/edicoes/en/58\"")))
                .andExpect(content().string(containsString("href=\"/edicoes/pt/57\"")));

        mockMvc.perform(get("/edicoes/en/58"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Armamento Bélico #58 [ENG]")))
                .andExpect(content().string(containsString("€ 12.00")))
                .andExpect(content().string(containsString("€ 10.00")))
                .andExpect(content().string(containsString("€ 3.00")))
                .andExpect(content().string(containsString("id=\"store-config-data\"")))
                .andExpect(content().string(containsString("English (International)")))
                .andExpect(content().string(containsString("\"alternateLangUrl\":\"/edicoes/pt/58\"")));
    }

    @Test
    void deveRedirecionarAtalhoPorNumeroERetornar404ParaRascunhoOuIdiomaInvalido() throws Exception {
        cadastrar(58, IdiomaEdicao.PT, "30.00", true);
        cadastrar(59, IdiomaEdicao.EN, "12.00", true);
        cadastrar(60, IdiomaEdicao.PT, "30.00", false); // rascunho

        mockMvc.perform(get("/edicoes/58"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/edicoes/pt/58"));

        mockMvc.perform(get("/edicoes/59"))
                .andExpect(status().isMovedPermanently())
                .andExpect(redirectedUrl("/edicoes/en/59"));

        mockMvc.perform(get("/edicoes/pt/60"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/edicoes/60"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/edicoes/es/58"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveEmitirAlternateLangUrlNullQuandoEdicaoExistirEmApenasUmIdioma() throws Exception {
        cadastrar(55, IdiomaEdicao.PT, "25.00", true);

        mockMvc.perform(get("/edicoes/pt/55"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"alternateLangUrl\":null")))
                .andExpect(content().string(containsString("id=\"edition-single-lang-notice\"")))
                .andExpect(content().string(not(containsString("US$"))));
    }

    @Test
    void deveExibirAvisoDeEsgotadaApenasQuandoStatusForSoldout() throws Exception {
        cadastrar(51, IdiomaEdicao.PT, "30.00", true, StatusEstoque.AVAILABLE);
        cadastrar(51, IdiomaEdicao.EN, "12.00", true, StatusEstoque.AVAILABLE);
        cadastrar(52, IdiomaEdicao.PT, "30.00", true, StatusEstoque.LOW);
        cadastrar(53, IdiomaEdicao.PT, "30.00", true, StatusEstoque.SOLDOUT);
        cadastrar(53, IdiomaEdicao.EN, "12.00", true, StatusEstoque.SOLDOUT);

        mockMvc.perform(get("/edicoes/pt/51"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"edition-price-value\"")))
                .andExpect(content().string(containsString("data-i18n=\"edition_price_label\"")))
                .andExpect(content().string(containsString("R$ 30,00")))
                .andExpect(content().string(not(containsString("id=\"edition-soldout-alert\""))))
                .andExpect(content().string(not(containsString("Esta edição física encontra-se esgotada"))));

        mockMvc.perform(get("/edicoes/en/51"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"edition-price-value\"")))
                .andExpect(content().string(containsString("data-i18n=\"edition_price_label\"")))
                .andExpect(content().string(containsString("€ 12.00")))
                .andExpect(content().string(not(containsString("id=\"edition-soldout-alert\""))));

        mockMvc.perform(get("/edicoes/pt/52"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"edition-price-value\"")))
                .andExpect(content().string(containsString("data-i18n=\"edition_price_label\"")))
                .andExpect(content().string(containsString("R$ 30,00")))
                .andExpect(content().string(not(containsString("id=\"edition-soldout-alert\""))))
                .andExpect(content().string(not(containsString("Esta edição física encontra-se esgotada"))));

        mockMvc.perform(get("/edicoes/pt/53"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"edition-price-value\""))))
                .andExpect(content().string(not(containsString("data-i18n=\"edition_price_label\""))))
                .andExpect(content().string(not(containsString("R$ 30,00"))))
                .andExpect(content().string(containsString("id=\"edition-stock-inline\"")))
                .andExpect(content().string(containsString("Tiragem esgotada")))
                .andExpect(content().string(containsString("id=\"edition-soldout-alert\"")))
                .andExpect(content().string(containsString("Esta edição física encontra-se esgotada")))
                .andExpect(content().string(containsString("id=\"edition-btn-buy\"")))
                .andExpect(content().string(containsString("id=\"edition-shipping-box\"")));

        mockMvc.perform(get("/edicoes/en/53"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"edition-price-value\""))))
                .andExpect(content().string(not(containsString("data-i18n=\"edition_price_label\""))))
                .andExpect(content().string(not(containsString("€ 12.00"))))
                .andExpect(content().string(containsString("id=\"edition-stock-inline\"")))
                .andExpect(content().string(containsString("Print run sold out")))
                .andExpect(content().string(containsString("id=\"edition-soldout-alert\"")))
                .andExpect(content().string(containsString("id=\"edition-btn-buy\"")))
                .andExpect(content().string(containsString("id=\"edition-shipping-box\"")));
    }

    @Test
    void deveExibirTituloEntidadesEntrevistadasEmPtEEn() throws Exception {
        cadastrar(62, IdiomaEdicao.PT, "30.00", true);
        cadastrar(62, IdiomaEdicao.EN, "12.00", true);

        mockMvc.perform(get("/edicoes/pt/62"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entidades Entrevistadas")))
                .andExpect(content().string(not(containsString("Hordas &amp; Artistas Entrevistados"))))
                .andExpect(content().string(not(containsString("Hordas & Artistas Entrevistados"))));

        mockMvc.perform(get("/edicoes/en/62"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Interviewed Entities")))
                .andExpect(content().string(not(containsString("Hordas &amp; Artistas Entrevistados"))))
                .andExpect(content().string(not(containsString("Interviewed Hordes &amp; Artists"))))
                .andExpect(content().string(not(containsString("Interviewed Hordes & Artists"))));
    }

    @Test
    void deveExibirBotaoOuvirBandaApenasParaEntrevistasComLinkCadastrado() throws Exception {
        for (IdiomaEdicao idioma : List.of(IdiomaEdicao.PT, IdiomaEdicao.EN)) {
            EdicaoFormDTO form = new EdicaoFormDTO();
            form.setNumeroEdicao(61);
            form.setIdioma(idioma);
            form.setTitulo("Armamento Bélico #61" + (idioma == IdiomaEdicao.EN ? " [ENG]" : ""));
            form.setMesLancamento(idioma == IdiomaEdicao.PT ? "Novembro" : "November");
            form.setAnoLancamento(2026);
            form.setAnoRevista(idioma == IdiomaEdicao.PT ? "Ano 18" : "Year 18");
            form.setPaginas(68);
            form.setPreco(new BigDecimal(idioma == IdiomaEdicao.PT ? "30.00" : "12.00"));
            form.setStatusEstoque(StatusEstoque.AVAILABLE);
            form.setDescricao("Descrição #61");
            form.setPublicado(true);
            form.setCapa(criarPng("capa-61-" + idioma.getSlug() + ".png"));
            form.setEntrevistas(List.of(
                    new EdicaoFormDTO.EntrevistaItem(
                            "Diabolizer", "Turquia", "Death Metal", null, "https://diabolizer.bandcamp.com"),
                    new EdicaoFormDTO.EntrevistaItem(
                            "Grave Miasma", "Reino Unido", "Death Metal", null, null)));
            edicaoService.criar(form);
        }

        mockMvc.perform(get("/edicoes/pt/61"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"edition-interview-listen-btn\"")))
                .andExpect(content().string(containsString("href=\"https://diabolizer.bandcamp.com\"")))
                .andExpect(content().string(containsString("target=\"_blank\"")))
                .andExpect(content().string(containsString("rel=\"noopener noreferrer\"")))
                .andExpect(content().string(containsString("Ouvir banda")))
                .andExpect(content().string(containsString(": Diabolizer")))
                .andExpect(content().string(containsString("Grave Miasma")))
                .andExpect(content().string(not(containsString(": Grave Miasma"))));

        mockMvc.perform(get("/edicoes/en/61"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"https://diabolizer.bandcamp.com\"")))
                .andExpect(content().string(containsString("Listen to band")))
                .andExpect(content().string(not(containsString(": Grave Miasma"))));
    }
}
