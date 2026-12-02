package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.dto.AliadoFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.AliadoPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.AliadoNaoEncontradoException;
import com.armamentobelico.portalarmamentobelico.model.Aliado;
import com.armamentobelico.portalarmamentobelico.repository.AliadoRepository;
import com.armamentobelico.portalarmamentobelico.service.AliadoService;
import com.armamentobelico.portalarmamentobelico.service.FileUploadService;

@SpringBootTest
class AliadoServiceTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("aliado-service-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private AliadoService aliadoService;

    @Autowired
    private AliadoRepository aliadoRepository;

    @Autowired
    private FileUploadService fileUploadService;

    @BeforeEach
    void limparBanco() {
        aliadoRepository.deleteAll();
    }

    private MockMultipartFile criarPng(String nomeArquivo) throws IOException {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("logo", nomeArquivo, "image/png", baos.toByteArray());
    }

    private AliadoFormDTO formValido() {
        AliadoFormDTO dto = new AliadoFormDTO();
        dto.setNome("Extremely Rotten Productions");
        dto.setTipoPt("Selo / Distro");
        dto.setTipoEn("Label / Distro");
        dto.setLocalizacaoPt("Dinamarca");
        dto.setLocalizacaoEn("Denmark");
        dto.setDescricaoPt("Santuário do Rotten Death Metal mundial em vinil e cassete.");
        dto.setDescricaoEn("Sanctuary of Rotten Death Metal worldwide on vinyl and cassette.");
        dto.setUrlSite("https://extremelyrottenprod.com/");
        dto.setTextoLogo("EXTREMELY ROTTEN");
        dto.setOrdemExibicao(1);
        dto.setAtivo(true);
        return dto;
    }

    @Test
    void deveComporSubtituloEAplicarFallbackBilingueETipograficoNaPaginaPublica() {
        aliadoService.criar(formValido(), null);

        AliadoFormDTO somentePt = new AliadoFormDTO();
        somentePt.setNome("Irmandade dos Fanzines");
        somentePt.setTipoPt("Publicações Físicas Irmãs");
        somentePt.setDescricaoPt("Aliança de fanzines impressos ao redor do globo.");
        somentePt.setUrlSite("https://voicesfromthedarkside.de");
        somentePt.setOrdemExibicao(2);
        somentePt.setAtivo(true);
        aliadoService.criar(somentePt, null);

        List<AliadoPublicCardDTO> cards = aliadoService.listarParaPaginaPublica();

        assertThat(cards).hasSize(2);
        assertThat(cards.get(0).subtituloPt()).isEqualTo("Selo / Distro • Dinamarca");
        assertThat(cards.get(0).subtituloEn()).isEqualTo("Label / Distro • Denmark");
        assertThat(cards.get(0).descricaoEn()).isEqualTo("Sanctuary of Rotten Death Metal worldwide on vinyl and cassette.");
        assertThat(cards.get(0).textoLogoEfetivo()).isEqualTo("EXTREMELY ROTTEN");

        assertThat(cards.get(1).subtituloPt()).isEqualTo("Publicações Físicas Irmãs");
        assertThat(cards.get(1).subtituloEn()).isEqualTo("Publicações Físicas Irmãs");
        assertThat(cards.get(1).descricaoEn()).isEqualTo("Aliança de fanzines impressos ao redor do globo.");
        assertThat(cards.get(1).textoLogoEfetivo()).isEqualTo("Irmandade dos Fanzines");
    }

    @Test
    void deveRejeitarUrlComEsquemaInvalidoOuSemHost() {
        AliadoFormDTO formJavascript = formValido();
        formJavascript.setUrlSite("javascript:alert(1)");

        assertThatThrownBy(() -> aliadoService.criar(formJavascript, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("http");

        AliadoFormDTO formSemHost = formValido();
        formSemHost.setUrlSite("https:///sem-host");

        assertThatThrownBy(() -> aliadoService.criar(formSemHost, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("URL");
    }

    @Test
    void deveCriarComUploadDeLogoERemoverArquivoOrfaoSePersistenciaFalhar() throws IOException {
        AliadoRepository repoComFalha = (AliadoRepository) Proxy.newProxyInstance(
                AliadoRepository.class.getClassLoader(),
                new Class<?>[] { AliadoRepository.class },
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        throw new RuntimeException("Erro de banco simulado");
                    }
                    throw new UnsupportedOperationException(method.getName());
                });

        AliadoService serviceComFalha = new AliadoService(repoComFalha, fileUploadService);
        Path uploadsDir = tempDir.resolve("uploads");
        long arquivosAntes = Files.exists(uploadsDir) ? Files.list(uploadsDir).count() : 0;

        assertThatThrownBy(() -> serviceComFalha.criar(formValido(), criarPng("orfao.png")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Erro de banco simulado");

        long arquivosDepois = Files.exists(uploadsDir) ? Files.list(uploadsDir).count() : 0;
        assertThat(arquivosDepois).isEqualTo(arquivosAntes);
    }

    @Test
    void deveRejeitarLogoComContentTypeInvalido() {
        MockMultipartFile svg = new MockMultipartFile("logo", "logo.svg", "image/svg+xml", "<svg/>".getBytes());

        assertThatThrownBy(() -> aliadoService.criar(formValido(), svg))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("imagem");
    }

    @Test
    void deveSubstituirLogoERemoverAntigaNaAtualizacao() throws IOException {
        Aliado criado = aliadoService.criar(formValido(), criarPng("antiga.png"));
        String logoAntiga = criado.getLogoPath();
        assertThat(logoAntiga).endsWith(".webp");
        assertThat(fileUploadService.arquivoExiste(logoAntiga)).isTrue();

        AliadoFormDTO edicao = aliadoService.carregarParaEdicao(criado.getId());
        edicao.setNome("Extremely Rotten Atualizado");

        Aliado atualizado = aliadoService.atualizar(criado.getId(), edicao, criarPng("nova.png"));

        assertThat(atualizado.getLogoPath()).endsWith(".webp").isNotEqualTo(logoAntiga);
        assertThat(fileUploadService.arquivoExiste(logoAntiga)).isFalse();
        assertThat(fileUploadService.arquivoExiste(atualizado.getLogoPath())).isTrue();
    }

    @Test
    void deveRemoverLogoQuandoCheckboxRemoverLogoEstiverMarcado() throws IOException {
        Aliado criado = aliadoService.criar(formValido(), criarPng("remover.png"));
        String logoAntiga = criado.getLogoPath();
        assertThat(fileUploadService.arquivoExiste(logoAntiga)).isTrue();

        AliadoFormDTO edicao = aliadoService.carregarParaEdicao(criado.getId());
        edicao.setRemoverLogo(true);

        Aliado atualizado = aliadoService.atualizar(criado.getId(), edicao, null);

        assertThat(atualizado.getLogoPath()).isNull();
        assertThat(fileUploadService.arquivoExiste(logoAntiga)).isFalse();
    }

    @Test
    void deveAlternarStatusEExcluirRemovendoLogo() throws IOException {
        Aliado criado = aliadoService.criar(formValido(), criarPng("cogumelo.png"));
        String logoPath = criado.getLogoPath();
        assertThat(criado.getAtivo()).isTrue();
        assertThat(fileUploadService.arquivoExiste(logoPath)).isTrue();

        Aliado alternado = aliadoService.alternarStatus(criado.getId());
        assertThat(alternado.getAtivo()).isFalse();

        aliadoService.excluir(criado.getId());
        assertThat(aliadoRepository.findById(criado.getId())).isEmpty();
        assertThat(fileUploadService.arquivoExiste(logoPath)).isFalse();
    }

    @Test
    void deveLancar404QuandoAliadoNaoExiste() {
        assertThatThrownBy(() -> aliadoService.buscarPorId(UUID.randomUUID()))
                .isInstanceOf(AliadoNaoEncontradoException.class);
    }

    @Test
    void deveFiltrarPorStatusEBuscaTextualNoAdmin() {
        AliadoFormDTO a1 = formValido();
        a1.setNome("Cogumelo Records");
        a1.setTipoPt("Lenda Histórica");
        a1.setLocalizacaoPt("Belo Horizonte");
        a1.setAtivo(true);
        aliadoService.criar(a1, null);

        AliadoFormDTO a2 = formValido();
        a2.setNome("Nuclear War Now!");
        a2.setTipoPt("Selo Cult");
        a2.setLocalizacaoPt("EUA");
        a2.setAtivo(true);
        aliadoService.criar(a2, null);

        AliadoFormDTO a3 = formValido();
        a3.setNome("Selo Inativo");
        a3.setTipoPt("Distro");
        a3.setLocalizacaoPt("Belo Horizonte");
        a3.setAtivo(false);
        aliadoService.criar(a3, null);

        List<Aliado> filtrados = aliadoService.listarParaAdmin("ativos", "horizonte");

        assertThat(filtrados).extracting(Aliado::getNome).containsExactly("Cogumelo Records");
    }
}
