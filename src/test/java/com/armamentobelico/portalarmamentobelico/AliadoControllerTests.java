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

import com.armamentobelico.portalarmamentobelico.dto.AliadoFormDTO;
import com.armamentobelico.portalarmamentobelico.model.Aliado;
import com.armamentobelico.portalarmamentobelico.repository.AliadoRepository;
import com.armamentobelico.portalarmamentobelico.service.AliadoService;
import com.armamentobelico.portalarmamentobelico.service.FileUploadService;

@SpringBootTest
@AutoConfigureMockMvc
class AliadoControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("aliado-controller-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AliadoRepository aliadoRepository;

    @Autowired
    private AliadoService aliadoService;

    @Autowired
    private FileUploadService fileUploadService;

    @BeforeEach
    void limparBanco() {
        aliadoRepository.deleteAll();
    }

    private MockMultipartFile criarPng() throws IOException {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("logo", "aliado-logo.png", "image/png", baos.toByteArray());
    }

    @Test
    void deveRenderizarEstadoVazioEApenasAliadosAtivosOrdenadosNaPaginaPublica() throws Exception {
        mockMvc.perform(get("/aliados"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<span class=\"tape-tag blood\">CONFRARIA SUBTERRÂNEA</span>")))
                .andExpect(content().string(containsString("Nenhum aliado cadastrado no momento.")));

        AliadoFormDTO segundo = new AliadoFormDTO();
        segundo.setNome("Black Hole Productions");
        segundo.setTipoPt("Selo Independente");
        segundo.setTipoEn("Independent Label");
        segundo.setLocalizacaoPt("Brasil");
        segundo.setLocalizacaoEn("Brazil");
        segundo.setDescricaoPt("Um dos selos mais ativos do underground brasileiro.");
        segundo.setDescricaoEn("One of the most active labels in the Brazilian underground.");
        segundo.setUrlSite("https://blackholeproductions.com.br");
        segundo.setTextoLogo("BLACK HOLE");
        segundo.setOrdemExibicao(2);
        segundo.setAtivo(true);
        aliadoService.criar(segundo, null);

        AliadoFormDTO primeiro = new AliadoFormDTO();
        primeiro.setNome("Extremely Rotten Productions");
        primeiro.setTipoPt("Selo / Distro");
        primeiro.setLocalizacaoPt("Dinamarca");
        primeiro.setDescricaoPt("Santuário do Rotten Death Metal mundial em vinil e cassete.");
        primeiro.setUrlSite("https://extremelyrottenprod.com/");
        primeiro.setOrdemExibicao(1);
        primeiro.setAtivo(true);
        aliadoService.criar(primeiro, null);

        AliadoFormDTO inativo = new AliadoFormDTO();
        inativo.setNome("Parceiro Inativo");
        inativo.setTipoPt("Distro");
        inativo.setDescricaoPt("Não deve aparecer na página pública enquanto inativo.");
        inativo.setUrlSite("https://inativo.example.org");
        inativo.setOrdemExibicao(0);
        inativo.setAtivo(false);
        aliadoService.criar(inativo, null);

        String html = mockMvc.perform(get("/aliados"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Extremely Rotten Productions")))
                .andExpect(content().string(containsString("Black Hole Productions")))
                .andExpect(content().string(containsString("BLACK HOLE")))
                .andExpect(content().string(containsString("data-text-en=\"Independent Label • Brazil\"")))
                .andExpect(content().string(not(containsString("Parceiro Inativo"))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(html.indexOf("Extremely Rotten Productions"))
                .isLessThan(html.indexOf("Black Hole Productions"));
    }

    @Test
    void deveExigirAutenticacaoECsrfNoModuloAdminAliados() throws Exception {
        mockMvc.perform(get("/admin/aliados"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?login=required"));

        mockMvc.perform(post("/admin/aliados")
                        .with(user("admin").roles("ADMIN"))
                        .param("nome", "Sem CSRF"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveExecutarFluxoCompletoDeCrudEAlternarStatusNoAdmin() throws Exception {
        mockMvc.perform(get("/admin/aliados/novo").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Novo Aliado")));

        mockMvc.perform(multipart("/admin/aliados")
                        .file(criarPng())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("nome", "Cogumelo Records")
                        .param("tipoPt", "Lenda Histórica")
                        .param("tipoEn", "Historical Legend")
                        .param("localizacaoPt", "Belo Horizonte")
                        .param("localizacaoEn", "Belo Horizonte, Brazil")
                        .param("descricaoPt", "O berço de ouro do Metal extremo brasileiro.")
                        .param("descricaoEn", "The golden cradle of Brazilian extreme metal.")
                        .param("urlSite", "https://cogumelorecords.loja2.com.br/")
                        .param("textoLogo", "COGUMELO REC")
                        .param("ordemExibicao", "1")
                        .param("ativo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/aliados"));

        Aliado salvo = aliadoRepository.findAllOrdenados().get(0);
        String logoPath = salvo.getLogoPath();
        assertThat(logoPath).endsWith(".webp");
        assertThat(fileUploadService.arquivoExiste(logoPath)).isTrue();

        mockMvc.perform(get("/admin/aliados").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cogumelo Records")));

        mockMvc.perform(get("/admin/aliados/" + salvo.getId() + "/editar").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar Aliado")));

        mockMvc.perform(multipart("/admin/aliados/" + salvo.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("nome", "Cogumelo Records Oficial")
                        .param("tipoPt", "Lenda Histórica")
                        .param("localizacaoPt", "Belo Horizonte")
                        .param("descricaoPt", "O berço de ouro do Metal extremo brasileiro desde 1980.")
                        .param("urlSite", "https://cogumelorecords.loja2.com.br/")
                        .param("ordemExibicao", "3")
                        .param("ativo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/aliados"));

        Aliado atualizado = aliadoRepository.findById(salvo.getId()).orElseThrow();
        assertThat(atualizado.getNome()).isEqualTo("Cogumelo Records Oficial");
        assertThat(atualizado.getOrdemExibicao()).isEqualTo(3);

        mockMvc.perform(post("/admin/aliados/" + salvo.getId() + "/alternar-status")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/aliados"));

        assertThat(aliadoRepository.findById(salvo.getId()).orElseThrow().getAtivo()).isFalse();

        mockMvc.perform(post("/admin/aliados/" + salvo.getId() + "/excluir")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/aliados"));

        assertThat(aliadoRepository.count()).isZero();
        assertThat(fileUploadService.arquivoExiste(logoPath)).isFalse();
    }
}
