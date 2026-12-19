package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.dto.ConfiguracaoHomeFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.EdicaoFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.VideoDestaqueHomeDTO;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.service.ConfiguracaoPortalService;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;

@SpringBootTest
class ConfiguracaoPortalServiceTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("config-service-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private ConfiguracaoPortalService configuracaoPortalService;

    @Autowired
    private EdicaoService edicaoService;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparBanco() {
        jdbcTemplate.update("DELETE FROM configuracao_portal");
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

    private void cadastrarEdicao(int numero, IdiomaEdicao idioma, boolean publicado, String youtubeUrl)
            throws IOException {
        EdicaoFormDTO form = new EdicaoFormDTO();
        form.setNumeroEdicao(numero);
        form.setIdioma(idioma);
        form.setTitulo("Armamento Bélico Zine #" + numero + (idioma == IdiomaEdicao.EN ? " [ENG]" : ""));
        form.setSubtitulo("Subtítulo #" + numero);
        form.setMesLancamento(idioma == IdiomaEdicao.PT ? "Agosto" : "August");
        form.setAnoLancamento(2026);
        form.setAnoRevista(idioma == IdiomaEdicao.PT ? "Ano 18" : "Year 18");
        form.setPaginas(68);
        form.setPreco(new BigDecimal("30.00"));
        form.setStatusEstoque(StatusEstoque.AVAILABLE);
        form.setDescricao("Descrição #" + numero);
        form.setPublicado(publicado);
        form.setYoutubeUrl(youtubeUrl);
        form.setCapa(criarPng("capa-" + numero + "-" + idioma + ".png"));
        form.setEntrevistas(List.of(new EdicaoFormDTO.EntrevistaItem("Diabolizer", "Turquia", "Death Metal", null)));
        edicaoService.criar(form);
    }

    @Test
    void deveUsarFallbackPadraoQuandoNaoHaConfigNemEdicaoComYoutube() {
        VideoDestaqueHomeDTO video = configuracaoPortalService.resolverVideoDestaqueHome();

        assertThat(video.videoId()).isEqualTo("5J1o1DHkekE");
        assertThat(video.titulo()).isEqualTo("Armamento Bélico Zine #58");
        assertThat(video.legendaExibicao()).isEqualTo("[ARMAMENTO BÉLICO ZINE #58]");
        assertThat(video.origem()).isEqualTo(VideoDestaqueHomeDTO.Origem.PADRAO);
    }

    @Test
    void deveUsarFallbackDaEdicaoPublicadaMaisRecentePriorizandoPt() throws IOException {
        cadastrarEdicao(57, IdiomaEdicao.PT, true, "https://youtu.be/dQw4w9WgXcQ");
        cadastrarEdicao(59, IdiomaEdicao.PT, false, "https://youtu.be/9bZkp7q19f0"); // rascunho ignorado
        cadastrarEdicao(58, IdiomaEdicao.EN, true, "https://youtu.be/kJQP7kiw5Fk");
        cadastrarEdicao(58, IdiomaEdicao.PT, true, "https://www.youtube.com/watch?v=3JZ_D3ELwOQ");

        VideoDestaqueHomeDTO video = configuracaoPortalService.resolverVideoDestaqueHome();

        assertThat(video.videoId()).isEqualTo("3JZ_D3ELwOQ");
        assertThat(video.titulo()).isEqualTo("Armamento Bélico Zine #58");
        assertThat(video.legendaExibicao()).isEqualTo("[ARMAMENTO BÉLICO ZINE #58]");
        assertThat(video.origem()).isEqualTo(VideoDestaqueHomeDTO.Origem.ULTIMA_EDICAO);
    }

    @Test
    void devePriorizarVideoManualComESemLegenda() throws IOException {
        cadastrarEdicao(58, IdiomaEdicao.PT, true, "https://www.youtube.com/watch?v=3JZ_D3ELwOQ");

        ConfiguracaoHomeFormDTO formComLegenda = new ConfiguracaoHomeFormDTO();
        formComLegenda.setYoutubeVideoUrl("https://youtu.be/aqz-KE-bpKQ");
        formComLegenda.setYoutubeVideoLegenda("  [Entrevista Especial #60]  ");

        VideoDestaqueHomeDTO salvo = configuracaoPortalService.salvarVideoDestaqueHome(formComLegenda);
        assertThat(salvo.videoId()).isEqualTo("aqz-KE-bpKQ");
        assertThat(salvo.titulo()).isEqualTo("Entrevista Especial #60");
        assertThat(salvo.legendaExibicao()).isEqualTo("[ENTREVISTA ESPECIAL #60]");
        assertThat(salvo.origem()).isEqualTo(VideoDestaqueHomeDTO.Origem.MANUAL);

        ConfiguracaoHomeFormDTO carregado = configuracaoPortalService.carregarFormularioHome();
        assertThat(carregado.getYoutubeVideoUrl()).isEqualTo("https://youtu.be/aqz-KE-bpKQ");
        assertThat(carregado.getYoutubeVideoLegenda()).isEqualTo("[Entrevista Especial #60]");

        ConfiguracaoHomeFormDTO formSemLegenda = new ConfiguracaoHomeFormDTO();
        formSemLegenda.setYoutubeVideoUrl("https://www.youtube.com/shorts/M7lc1UVf-VE");
        formSemLegenda.setYoutubeVideoLegenda("   ");

        VideoDestaqueHomeDTO semLegenda = configuracaoPortalService.salvarVideoDestaqueHome(formSemLegenda);
        assertThat(semLegenda.videoId()).isEqualTo("M7lc1UVf-VE");
        assertThat(semLegenda.titulo()).isEqualTo("Armamento Bélico Zine #58");
        assertThat(semLegenda.origem()).isEqualTo(VideoDestaqueHomeDTO.Origem.MANUAL);
    }

    @Test
    void deveRestaurarFallbackQuandoLimparCampos() throws IOException {
        cadastrarEdicao(58, IdiomaEdicao.PT, true, "https://www.youtube.com/watch?v=3JZ_D3ELwOQ");

        ConfiguracaoHomeFormDTO manual = new ConfiguracaoHomeFormDTO();
        manual.setYoutubeVideoUrl("https://youtu.be/aqz-KE-bpKQ");
        manual.setYoutubeVideoLegenda("Vídeo Manual");
        configuracaoPortalService.salvarVideoDestaqueHome(manual);

        ConfiguracaoHomeFormDTO vazio = new ConfiguracaoHomeFormDTO();
        vazio.setYoutubeVideoUrl("");
        vazio.setYoutubeVideoLegenda("");

        VideoDestaqueHomeDTO aposLimpar = configuracaoPortalService.salvarVideoDestaqueHome(vazio);
        assertThat(aposLimpar.videoId()).isEqualTo("3JZ_D3ELwOQ");
        assertThat(aposLimpar.origem()).isEqualTo(VideoDestaqueHomeDTO.Origem.ULTIMA_EDICAO);

        ConfiguracaoHomeFormDTO carregado = configuracaoPortalService.carregarFormularioHome();
        assertThat(carregado.getYoutubeVideoUrl()).isNull();
        assertThat(carregado.getYoutubeVideoLegenda()).isNull();
    }

    @Test
    void deveValidarUrlELegendaDoVideoManual() {
        ConfiguracaoHomeFormDTO urlInvalida = new ConfiguracaoHomeFormDTO();
        urlInvalida.setYoutubeVideoUrl("https://evil.example/watch?v=12345678901");
        assertThatThrownBy(() -> configuracaoPortalService.salvarVideoDestaqueHome(urlInvalida))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("URL do YouTube inválida");

        ConfiguracaoHomeFormDTO legendaSemUrl = new ConfiguracaoHomeFormDTO();
        legendaSemUrl.setYoutubeVideoUrl("  ");
        legendaSemUrl.setYoutubeVideoLegenda("Legenda órfã");
        assertThatThrownBy(() -> configuracaoPortalService.salvarVideoDestaqueHome(legendaSemUrl))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Informe a URL do YouTube");

        ConfiguracaoHomeFormDTO urlLonga = new ConfiguracaoHomeFormDTO();
        urlLonga.setYoutubeVideoUrl("https://www.youtube.com/watch?v=5J1o1DHkekE&pad=" + "a".repeat(300));
        assertThatThrownBy(() -> configuracaoPortalService.salvarVideoDestaqueHome(urlLonga))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("300");

        ConfiguracaoHomeFormDTO legendaLonga = new ConfiguracaoHomeFormDTO();
        legendaLonga.setYoutubeVideoUrl("https://youtu.be/5J1o1DHkekE");
        legendaLonga.setYoutubeVideoLegenda("L".repeat(121));
        assertThatThrownBy(() -> configuracaoPortalService.salvarVideoDestaqueHome(legendaLonga))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("120");
    }
}
