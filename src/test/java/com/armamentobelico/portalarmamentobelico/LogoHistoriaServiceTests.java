package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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

import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.LogoHistoriaNaoEncontradaException;
import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;
import com.armamentobelico.portalarmamentobelico.repository.LogoHistoriaRepository;
import com.armamentobelico.portalarmamentobelico.service.FileUploadService;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;

@SpringBootTest
class LogoHistoriaServiceTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("logo-historia-service-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private LogoHistoriaService logoHistoriaService;

    @Autowired
    private LogoHistoriaRepository logoHistoriaRepository;

    @Autowired
    private FileUploadService fileUploadService;

    @BeforeEach
    void limparBanco() {
        logoHistoriaRepository.deleteAll();
    }

    private MockMultipartFile criarPng(String nomeArquivo, Color cor) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(cor);
        g.fillRect(0, 0, 16, 16);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("imagem", nomeArquivo, "image/png", baos.toByteArray());
    }

    private LogoHistoriaFormDTO formValido() {
        LogoHistoriaFormDTO dto = new LogoHistoriaFormDTO();
        dto.setTituloPt("1ª Logo • Era Xerox & Cut-and-Paste");
        dto.setTituloEn("1st Logo • Xerox & Cut-and-Paste Era");
        dto.setAnoInicio(2008);
        dto.setAnoFim(2012);
        dto.setAtual(false);
        dto.setEdicoesBadgePt("Edições #01 a #15");
        dto.setEdicoesBadgeEn("Issues #01 to #15");
        dto.setEdicoesLancadasPt("#01 a #15");
        dto.setEdicoesLancadasEn("#01 through #15");
        dto.setDescricaoPt("Inaugurada nos primeiros exemplares xerocados e grampeados à mão.");
        dto.setDescricaoEn("Introduced in the very first hand-stapled xeroxed print runs.");
        dto.setOrdemExibicao(1);
        dto.setAtivo(true);
        return dto;
    }

    @Test
    void deveCriarLogoComImagemWebpEValidarCamposObrigatorios() throws IOException {
        assertThatThrownBy(() -> logoHistoriaService.criar(formValido(), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("imagem");

        MockMultipartFile arquivoInvalido = new MockMultipartFile(
                "imagem", "doc.txt", "text/plain", "nao-e-imagem".getBytes());
        assertThatThrownBy(() -> logoHistoriaService.criar(formValido(), arquivoInvalido))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("imagem");

        LogoHistoriaFormDTO anoInvalido = formValido();
        anoInvalido.setAnoInicio(2015);
        anoInvalido.setAnoFim(2012);
        assertThatThrownBy(() -> logoHistoriaService.criar(anoInvalido, criarPng("v1.png", Color.BLACK)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("final");

        LogoHistoria criada = logoHistoriaService.criar(formValido(), criarPng("v1.png", Color.BLACK));
        assertThat(criada.getImagemPath()).endsWith(".webp");
        assertThat(fileUploadService.arquivoExiste(criada.getImagemPath())).isTrue();
    }

    @Test
    void deveFormatarPeriodosEAplicarFallbackBilingueNaPaginaPublica() throws IOException {
        LogoHistoriaFormDTO intervalo = formValido();
        logoHistoriaService.criar(intervalo, criarPng("v1.png", Color.BLACK));

        LogoHistoriaFormDTO anoUnico = formValido();
        anoUnico.setTituloPt("Logo Especial 2015");
        anoUnico.setTituloEn(null);
        anoUnico.setAnoInicio(2015);
        anoUnico.setAnoFim(null);
        anoUnico.setEdicoesBadgePt("Edição #25");
        anoUnico.setEdicoesBadgeEn(null);
        anoUnico.setEdicoesLancadasPt("#25");
        anoUnico.setEdicoesLancadasEn(null);
        anoUnico.setDescricaoPt("Logo utilizada apenas no ano de 2015.");
        anoUnico.setDescricaoEn(null);
        anoUnico.setOrdemExibicao(2);
        logoHistoriaService.criar(anoUnico, criarPng("v2.png", Color.GRAY));

        LogoHistoriaFormDTO atual = formValido();
        atual.setTituloPt("Logo Atual");
        atual.setTituloEn("Current Logo");
        atual.setAnoInicio(2024);
        atual.setAnoFim(2030); // deve ser limpo pois atual=true
        atual.setAtual(true);
        atual.setOrdemExibicao(3);
        logoHistoriaService.criar(atual, criarPng("v3.png", Color.RED));

        List<LogoHistoriaPublicCardDTO> cards = logoHistoriaService.listarParaPaginaPublica();
        assertThat(cards).hasSize(3);

        LogoHistoriaPublicCardDTO c1 = cards.get(0);
        assertThat(c1.periodoTagPt()).isEqualTo("2008 – 2012");
        assertThat(c1.periodoTagEn()).isEqualTo("2008 – 2012");
        assertThat(c1.periodoUsoPt()).isEqualTo("2008 a 2012");
        assertThat(c1.periodoUsoEn()).isEqualTo("2008 to 2012");
        assertThat(c1.tituloEn()).isEqualTo("1st Logo • Xerox & Cut-and-Paste Era");

        LogoHistoriaPublicCardDTO c2 = cards.get(1);
        assertThat(c2.periodoTagPt()).isEqualTo("2015");
        assertThat(c2.periodoUsoPt()).isEqualTo("2015");
        assertThat(c2.periodoUsoEn()).isEqualTo("2015");
        assertThat(c2.tituloEn()).isEqualTo("Logo Especial 2015");
        assertThat(c2.edicoesBadgeEn()).isEqualTo("Edição #25");
        assertThat(c2.edicoesLancadasEn()).isEqualTo("#25");
        assertThat(c2.descricaoEn()).isEqualTo("Logo utilizada apenas no ano de 2015.");

        LogoHistoriaPublicCardDTO c3 = cards.get(2);
        assertThat(c3.atual()).isTrue();
        assertThat(c3.periodoTagPt()).isEqualTo("2024 – Presente");
        assertThat(c3.periodoTagEn()).isEqualTo("2024 – Present");
        assertThat(c3.periodoUsoPt()).isEqualTo("2024 até o presente");
        assertThat(c3.periodoUsoEn()).isEqualTo("2024 to present");
    }

    @Test
    void deveGarantirApenasUmaLogoAtualAoCriarEAtualizar() throws IOException {
        LogoHistoriaFormDTO primeira = formValido();
        primeira.setAtual(true);
        primeira.setAnoInicio(2020);
        primeira.setAnoFim(2025);
        LogoHistoria l1 = logoHistoriaService.criar(primeira, criarPng("v1.png", Color.BLACK));
        assertThat(l1.getAtual()).isTrue();
        assertThat(l1.getAnoFim()).isNull();

        LogoHistoriaFormDTO segunda = formValido();
        segunda.setTituloPt("2ª Logo Atual");
        segunda.setAtual(true);
        segunda.setAnoInicio(2024);
        LogoHistoria l2 = logoHistoriaService.criar(segunda, criarPng("v2.png", Color.RED));

        assertThat(logoHistoriaRepository.findById(l1.getId()).orElseThrow().getAtual()).isFalse();
        assertThat(logoHistoriaRepository.findById(l2.getId()).orElseThrow().getAtual()).isTrue();

        LogoHistoriaFormDTO promoverL1 = logoHistoriaService.carregarParaEdicao(l1.getId());
        promoverL1.setAtual(true);
        promoverL1.setAnoFim(2026);
        logoHistoriaService.atualizar(l1.getId(), promoverL1, null);

        LogoHistoria l1Atualizada = logoHistoriaRepository.findById(l1.getId()).orElseThrow();
        assertThat(l1Atualizada.getAtual()).isTrue();
        assertThat(l1Atualizada.getAnoFim()).isNull();
        assertThat(logoHistoriaRepository.findById(l2.getId()).orElseThrow().getAtual()).isFalse();
    }

    @Test
    void deveSubstituirImagemAlternarStatusEExcluirArquivoDoDisco() throws IOException {
        LogoHistoria criada = logoHistoriaService.criar(formValido(), criarPng("original.png", Color.BLUE));
        String imagemOriginal = criada.getImagemPath();
        assertThat(fileUploadService.arquivoExiste(imagemOriginal)).isTrue();

        LogoHistoriaFormDTO edicaoSemImagem = logoHistoriaService.carregarParaEdicao(criada.getId());
        edicaoSemImagem.setTituloPt("Título Atualizado");
        LogoHistoria mantida = logoHistoriaService.atualizar(criada.getId(), edicaoSemImagem, null);
        assertThat(mantida.getImagemPath()).isEqualTo(imagemOriginal);
        assertThat(fileUploadService.arquivoExiste(imagemOriginal)).isTrue();

        LogoHistoriaFormDTO edicaoComImagem = logoHistoriaService.carregarParaEdicao(criada.getId());
        LogoHistoria substituida = logoHistoriaService.atualizar(
                criada.getId(), edicaoComImagem, criarPng("nova.png", Color.GREEN));
        String imagemNova = substituida.getImagemPath();
        assertThat(imagemNova).isNotEqualTo(imagemOriginal).endsWith(".webp");
        assertThat(fileUploadService.arquivoExiste(imagemOriginal)).isFalse();
        assertThat(fileUploadService.arquivoExiste(imagemNova)).isTrue();

        LogoHistoria desativada = logoHistoriaService.alternarStatus(criada.getId());
        assertThat(desativada.getAtivo()).isFalse();

        logoHistoriaService.excluir(criada.getId());
        assertThat(logoHistoriaRepository.existsById(criada.getId())).isFalse();
        assertThat(fileUploadService.arquivoExiste(imagemNova)).isFalse();

        assertThatThrownBy(() -> logoHistoriaService.buscarPorId(UUID.randomUUID()))
                .isInstanceOf(LogoHistoriaNaoEncontradaException.class);
    }
}
