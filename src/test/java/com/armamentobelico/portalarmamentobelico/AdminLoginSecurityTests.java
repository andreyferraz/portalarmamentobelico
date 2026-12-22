package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.armamentobelico.portalarmamentobelico.config.SecurityConfig;
import com.armamentobelico.portalarmamentobelico.model.Admin;
import com.armamentobelico.portalarmamentobelico.repository.AdminRepository;

@SpringBootTest
@AutoConfigureMockMvc
class AdminLoginSecurityTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("admin-security-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.security.admin.username}")
    private String adminUsername;

    @Value("${app.security.admin.password}")
    private String adminPassword;

    @Test
    void publicPageShowsRestrictedAccessButtonAndLoginModalWhenAnonymous() throws Exception {
        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Acesso Restrito")))
                .andExpect(content().string(containsString("id=\"admin-login-dialog\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("id=\"admin-username\"")))
                .andExpect(content().string(containsString("id=\"admin-password\"")))
                .andExpect(content().string(containsString("Entrar no Painel")))
                .andExpect(content().string(containsString("/js/script.js")))
                .andExpect(content().string(containsString("</html>")))
                .andExpect(content().string(not(containsString("Inferno Aberto"))))
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNotNull();
    }

    @Test
    void staticAssetRequestDoesNotCreateSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void unauthenticatedAdminRequestRedirectsToHomeWithLoginPrompt() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?login=required"));
    }

    @Test
    void validLoginRedirectsToAdminPanel() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", adminUsername)
                        .param("password", adminPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"));
    }

    @Test
    void defaultAdminPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?loginError=true"));
    }

    @Test
    void sincronizarAdminRejeitaCredenciaisAusentesOuFracasSemVazarSenha() {
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "", "SenhaForte@2026!"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "ab", "SenhaForte@2026!"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "editor", ""))
                .isInstanceOf(IllegalStateException.class);

        String senhaCurta = "Curta@123";
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "editor", senhaCurta))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(senhaCurta);

        String senhaCurtaComEspacos = "   abc      ";
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "editor", senhaCurtaComEspacos))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("abc");

        String senhaComQuebraDeLinha = "SenhaForte@2026!\n";
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "editor", senhaComQuebraDeLinha))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("SenhaForte@2026!");

        String senhaProibida = "admin12345678";
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "editor", senhaProibida))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(senhaProibida);

        String usuarioComoSenha = "editor-underground";
        assertThatThrownBy(() -> SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, usuarioComoSenha, usuarioComoSenha))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining(usuarioComoSenha);
    }

    @Test
    void sincronizarAdminRotacionaSenhaERemoveContaLegadaInsegura() {
        try {
            // Simula conta legada "admin" com senha "admin"
            Admin legado = adminRepository.findByUsername("admin").orElseGet(() -> {
                Admin novo = new Admin();
                novo.setId(UUID.randomUUID());
                novo.setUsername("admin");
                novo.setNew(true);
                return novo;
            });
            legado.setPassword(passwordEncoder.encode("admin"));
            if (legado.getId() != null && adminRepository.existsById(legado.getId())) {
                legado.setNew(false);
            }
            adminRepository.save(legado);

            String novaSenha = "Rotacionada#2026!Forte";
            SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "admin", novaSenha);

            Admin atualizado = adminRepository.findByUsername("admin").orElseThrow();
            assertThat(passwordEncoder.matches(novaSenha, atualizado.getPassword())).isTrue();
            assertThat(passwordEncoder.matches("admin", atualizado.getPassword())).isFalse();

            // Simula troca de username mantendo contas legadas com senha "admin" e senha igual ao próprio username
            Admin legadoParaRemover = new Admin();
            legadoParaRemover.setId(UUID.randomUUID());
            legadoParaRemover.setUsername("admin-legado");
            legadoParaRemover.setPassword(passwordEncoder.encode("admin"));
            legadoParaRemover.setNew(true);
            adminRepository.save(legadoParaRemover);

            Admin legadoUsuarioIgualSenha = new Admin();
            legadoUsuarioIgualSenha.setId(UUID.randomUUID());
            legadoUsuarioIgualSenha.setUsername("editor-antigo");
            legadoUsuarioIgualSenha.setPassword(passwordEncoder.encode("editor-antigo"));
            legadoUsuarioIgualSenha.setNew(true);
            adminRepository.save(legadoUsuarioIgualSenha);

            SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, "admin", novaSenha);
            assertThat(adminRepository.findByUsername("admin-legado")).isEmpty();
            assertThat(adminRepository.findByUsername("editor-antigo")).isEmpty();
            assertThat(adminRepository.findByUsername("admin")).isPresent();
        } finally {
            // Restaura credencial padrão de teste
            SecurityConfig.sincronizarAdmin(adminRepository, passwordEncoder, adminUsername, adminPassword);
        }
    }

    @Test
    void invalidLoginRedirectsToHomeWithLoginError() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?loginError=true"));
    }

    @Test
    void authenticatedUserAccessesAdminAndSeesInfernoAbertoInFooter() throws Exception {
        mockMvc.perform(get("/admin").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Painel Administrativo")))
                .andExpect(content().string(containsString("Visão Geral")))
                .andExpect(content().string(containsString("/css/admin.css")))
                .andExpect(content().string(containsString("/js/admin.js")))
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("/admin/edicoes")))
                .andExpect(content().string(containsString("/admin/noticias")))
                .andExpect(content().string(containsString("/admin/eventos")))
                .andExpect(content().string(containsString("/admin/indicacoes")))
                .andExpect(content().string(containsString("/admin/aliados")))
                .andExpect(content().string(containsString("/admin/logos")));

        mockMvc.perform(get("/").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inferno Aberto")))
                .andExpect(content().string(containsString("href=\"/admin\"")))
                .andExpect(content().string(not(containsString("id=\"admin-login-dialog\""))))
                .andExpect(content().string(not(containsString("id=\"entry-gate-dialog\""))))
                .andExpect(content().string(not(containsString("entry-gate-pending"))));
    }

    @Test
    void adminStaticAssetsAreAccessibleWithoutCreatingSession() throws Exception {
        MvcResult cssResult = mockMvc.perform(get("/css/admin.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(".admin-shell")))
                .andReturn();
        assertThat(cssResult.getRequest().getSession(false)).isNull();

        MvcResult jsResult = mockMvc.perform(get("/js/admin.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("abz-admin-sidebar-collapsed")))
                .andReturn();
        assertThat(jsResult.getRequest().getSession(false)).isNull();
    }

    @Test
    void allPublicPagesAndAssetsAreAccessibleWhenAnonymous() throws Exception {
        for (String path : new String[] { "/historia", "/arquivo", "/assinatura", "/privacidade", "/aliados" }) {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }

        MvcResult assetResult = mockMvc.perform(get("/assets/logo-armamento-belico.webp"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(assetResult.getRequest().getSession(false)).isNull();

        MvcResult faviconResult = mockMvc.perform(get("/assets/favicon.png"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(faviconResult.getRequest().getSession(false)).isNull();
    }

    @Test
    void unknownRoutesAreDeniedByDefault() throws Exception {
        mockMvc.perform(get("/rota-nao-permitida").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rota-secreta").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/rota-nao-permitida"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/?login=required"));
    }

    @Test
    void nonAdminUserIsForbiddenFromAdminPanel() throws Exception {
        mockMvc.perform(get("/admin").with(user("leitor").roles("USER")))
                .andExpect(status().isForbidden());
    }
}
