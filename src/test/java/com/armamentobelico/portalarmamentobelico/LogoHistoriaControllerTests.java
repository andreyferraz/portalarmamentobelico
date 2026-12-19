package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;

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

import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaFormDTO;
import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;
import com.armamentobelico.portalarmamentobelico.repository.LogoHistoriaRepository;
import com.armamentobelico.portalarmamentobelico.service.FileUploadService;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;

@SpringBootTest
@AutoConfigureMockMvc
class LogoHistoriaControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("logo-historia-ctrl-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LogoHistoriaRepository logoHistoriaRepository;

    @Autowired
    private LogoHistoriaService logoHistoriaService;

    @Autowired
    private FileUploadService fileUploadService;

    @BeforeEach
    void limparBanco() {
        logoHistoriaRepository.deleteAll();
    }

    private MockMultipartFile criarPng(String nome, Color cor) throws IOException {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(cor);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("imagem", nome, "image/png", baos.toByteArray());
    }

    @Test
    void deveOcultarSecaoSemLogosAtivasEExibirApenasAtivasOrdenadasEmHistoria() throws Exception {
        mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("history-logos-section"))))
                .andExpect(content().string(not(containsString("assets/images/logo-armamento-belico.png"))));

        LogoHistoriaFormDTO atual = new LogoHistoriaFormDTO();
        atual.setTituloPt("2ª Logo Atual");
        atual.setTituloEn("2nd Current Logo");
        atual.setAnoInicio(2024);
        atual.setAtual(true);
        atual.setEdicoesBadgePt("Edições #50+");
        atual.setEdicoesBadgeEn("Issues #50+");
        atual.setEdicoesLancadasPt("#50, #51 e #52");
        atual.setEdicoesLancadasEn("#50, #51 and #52");
        atual.setDescricaoPt("Fase atual do Armamento Bélico em impressão offset.");
        atual.setDescricaoEn("Current offset printing phase of Armamento Bélico.");
        atual.setOrdemExibicao(2);
        atual.setAtivo(true);
        LogoHistoria logoAtual = logoHistoriaService.criar(atual, criarPng("v2.png", Color.RED));

        LogoHistoriaFormDTO antiga = new LogoHistoriaFormDTO();
        antiga.setTituloPt("1ª Logo Xerox");
        antiga.setAnoInicio(2008);
        antiga.setAnoFim(2012);
        antiga.setAtual(false);
        antiga.setEdicoesBadgePt("Edições #01 a #15");
        antiga.setEdicoesLancadasPt("#01 a #15");
        antiga.setDescricaoPt("Primeiros exemplares xerocados e grampeados à mão.");
        antiga.setOrdemExibicao(1);
        antiga.setAtivo(true);
        logoHistoriaService.criar(antiga, criarPng("v1.png", Color.BLACK));

        LogoHistoriaFormDTO inativa = new LogoHistoriaFormDTO();
        inativa.setTituloPt("Logo Inativa Oculta");
        inativa.setAnoInicio(2015);
        inativa.setAnoFim(2017);
        inativa.setEdicoesBadgePt("Edições #20 a #30");
        inativa.setEdicoesLancadasPt("#20 a #30");
        inativa.setDescricaoPt("Não deve aparecer na página pública enquanto inativa.");
        inativa.setOrdemExibicao(0);
        inativa.setAtivo(false);
        logoHistoriaService.criar(inativa, criarPng("v0.png", Color.GRAY));

        String html = mockMvc.perform(get("/historia"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("history-logos-section")))
                .andExpect(content().string(containsString("1ª Logo Xerox")))
                .andExpect(content().string(containsString("2ª Logo Atual")))
                .andExpect(content().string(containsString("logo-era-card is-current")))
                .andExpect(content().string(containsString("data-text-en=\"2024 – Present\"")))
                .andExpect(content().string(containsString("data-text-en=\"2nd Current Logo\"")))
                .andExpect(content().string(containsString("/uploads/" + logoAtual.getImagemPath())))
                .andExpect(content().string(not(containsString("Logo Inativa Oculta"))))
                .andExpect(content().string(not(containsString("logo-era-img-v1"))))
                .andExpect(content().string(not(containsString("logo-era-img-v2"))))
                .andExpect(content().string(not(containsString("logo-era-img-v3"))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html.indexOf("1ª Logo Xerox")).isLessThan(html.indexOf("2ª Logo Atual"));
    }

    @Test
    void deveExigirAutenticacaoECsrfNoModuloAdminLogos() throws Exception {
        mockMvc.perform(get("/admin/logos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?login=required"));

        mockMvc.perform(post("/admin/logos")
                        .with(user("admin").roles("ADMIN"))
                        .param("tituloPt", "Sem CSRF"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveExecutarFluxoCompletoDeCrudEAlternarStatusNoAdmin() throws Exception {
        mockMvc.perform(get("/admin/logos/novo").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nova Logo")));

        mockMvc.perform(multipart("/admin/logos")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("tituloPt", "Logo Sem Imagem")
                        .param("anoInicio", "2008")
                        .param("anoFim", "2012")
                        .param("edicoesBadgePt", "Edições #01 a #15")
                        .param("edicoesLancadasPt", "#01 a #15")
                        .param("descricaoPt", "Tentativa de criar logo sem enviar imagem."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("imagem")));

        mockMvc.perform(multipart("/admin/logos")
                        .file(criarPng("logo-v1.png", Color.BLACK))
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("tituloPt", "1ª Logo • Era Xerox")
                        .param("tituloEn", "1st Logo • Xerox Era")
                        .param("anoInicio", "2008")
                        .param("anoFim", "2012")
                        .param("atual", "false")
                        .param("edicoesBadgePt", "Edições #01 a #15")
                        .param("edicoesBadgeEn", "Issues #01 to #15")
                        .param("edicoesLancadasPt", "#01 a #15")
                        .param("edicoesLancadasEn", "#01 through #15")
                        .param("descricaoPt", "Inaugurada nos primeiros exemplares xerocados.")
                        .param("descricaoEn", "Introduced in the first xeroxed print runs.")
                        .param("ordemExibicao", "1")
                        .param("ativo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/logos"));

        LogoHistoria salva = logoHistoriaRepository.findAllOrdenadas().get(0);
        String imagemOriginal = salva.getImagemPath();
        assertThat(imagemOriginal).endsWith(".webp");
        assertThat(fileUploadService.arquivoExiste(imagemOriginal)).isTrue();

        mockMvc.perform(get("/admin/logos").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1ª Logo • Era Xerox")))
                .andExpect(content().string(containsString("2008 – 2012")));

        mockMvc.perform(get("/admin/logos").with(user("admin").roles("ADMIN")).param("q", "inexistente"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("1ª Logo • Era Xerox"))));

        mockMvc.perform(get("/admin/logos/" + salva.getId() + "/editar").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Logo")));

        mockMvc.perform(multipart("/admin/logos/" + salva.getId())
                        .file(criarPng("logo-v1-nova.png", Color.RED))
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("tituloPt", "1ª Logo • Era Xerox Atualizada")
                        .param("anoInicio", "2008")
                        .param("atual", "true")
                        .param("edicoesBadgePt", "Edições #01 a #16")
                        .param("edicoesLancadasPt", "#01 a #16")
                        .param("descricaoPt", "Descrição atualizada e marcada como logo atual.")
                        .param("ordemExibicao", "2")
                        .param("ativo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/logos"));

        LogoHistoria atualizada = logoHistoriaRepository.findById(salva.getId()).orElseThrow();
        assertThat(atualizada.getTituloPt()).isEqualTo("1ª Logo • Era Xerox Atualizada");
        assertThat(atualizada.getAtual()).isTrue();
        assertThat(atualizada.getAnoFim()).isNull();
        assertThat(atualizada.getImagemPath()).isNotEqualTo(imagemOriginal);
        assertThat(fileUploadService.arquivoExiste(imagemOriginal)).isFalse();
        assertThat(fileUploadService.arquivoExiste(atualizada.getImagemPath())).isTrue();

        mockMvc.perform(post("/admin/logos/" + salva.getId() + "/alternar-status")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/logos"));

        assertThat(logoHistoriaRepository.findById(salva.getId()).orElseThrow().getAtivo()).isFalse();

        mockMvc.perform(post("/admin/logos/" + salva.getId() + "/excluir")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/logos"));

        assertThat(logoHistoriaRepository.count()).isZero();
        assertThat(fileUploadService.arquivoExiste(atualizada.getImagemPath())).isFalse();
    }
}
