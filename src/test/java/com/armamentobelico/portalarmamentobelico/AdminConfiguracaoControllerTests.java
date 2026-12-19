package com.armamentobelico.portalarmamentobelico;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;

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

import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AdminConfiguracaoControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("admin-config-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @BeforeEach
    void limparBanco() {
        jdbcTemplate.update("DELETE FROM configuracao_portal");
        edicaoRepository.deleteAll();
    }

    @Test
    void deveExigirAutenticacaoECsrf() throws Exception {
        mockMvc.perform(get("/admin/configuracoes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?login=required"));

        mockMvc.perform(post("/admin/configuracoes/youtube-home")
                        .with(user("admin").roles("ADMIN"))
                        .param("youtubeVideoUrl", "https://youtu.be/aqz-KE-bpKQ"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRenderizarPaginaDeConfiguracoesComPreviewPadrao() throws Exception {
        mockMvc.perform(get("/admin/configuracoes").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Configurações")))
                .andExpect(content().string(containsString("youtubeVideoUrl")))
                .andExpect(content().string(containsString("youtubeVideoLegenda")))
                .andExpect(content().string(containsString("5J1o1DHkekE")))
                .andExpect(content().string(containsString("Padrão")));
    }

    @Test
    void deveSalvarVideoManualERefletirNaHomeEPermitirLimpar() throws Exception {
        mockMvc.perform(post("/admin/configuracoes/youtube-home")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("youtubeVideoUrl", "https://youtu.be/aqz-KE-bpKQ")
                        .param("youtubeVideoLegenda", "Edição Especial #60"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/configuracoes"))
                .andExpect(flash().attributeExists("mensagemSucesso"));

        mockMvc.perform(get("/admin/configuracoes").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aqz-KE-bpKQ")))
                .andExpect(content().string(containsString("Manual")));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-youtube-id=\"aqz-KE-bpKQ\"")))
                .andExpect(content().string(containsString("data-youtube-title=\"Edição Especial #60\"")))
                .andExpect(content().string(containsString("https://i.ytimg.com/vi/aqz-KE-bpKQ/hqdefault.jpg")))
                .andExpect(content().string(containsString("[EDIÇÃO ESPECIAL #60]")));

        mockMvc.perform(post("/admin/configuracoes/youtube-home")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("youtubeVideoUrl", "")
                        .param("youtubeVideoLegenda", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/configuracoes"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-youtube-id=\"5J1o1DHkekE\"")))
                .andExpect(content().string(containsString("[ARMAMENTO BÉLICO ZINE #58]")));
    }

    @Test
    void deveRetornarErroQuandoUrlForInvalidaSemAlterarValorSalvo() throws Exception {
        mockMvc.perform(post("/admin/configuracoes/youtube-home")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("youtubeVideoUrl", "https://youtu.be/aqz-KE-bpKQ")
                        .param("youtubeVideoLegenda", "Vídeo Original"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/admin/configuracoes/youtube-home")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("youtubeVideoUrl", "link-invalido")
                        .param("youtubeVideoLegenda", "Tentativa Inválida"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("URL do YouTube inválida")))
                .andExpect(content().string(containsString("link-invalido")))
                .andExpect(content().string(containsString("aqz-KE-bpKQ")));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-youtube-id=\"aqz-KE-bpKQ\"")));
    }
}
