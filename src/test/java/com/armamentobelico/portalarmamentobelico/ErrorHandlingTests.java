package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import com.armamentobelico.portalarmamentobelico.controller.GlobalExceptionHandler;

@SpringBootTest
@AutoConfigureMockMvc
class ErrorHandlingTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("error-handling-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveRenderizarPaginaCustomizadaEmNotFound() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("404")))
                .andExpect(content().string(containsString("Voltar para o início")))
                .andExpect(content().string(not(containsString("Whitelabel Error Page"))));
    }

    @Test
    void deveRenderizarPaginaCustomizadaEmRotaInexistente() throws Exception {
        mockMvc.perform(get("/admin/rota-inexistente-abc-123").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("404")))
                .andExpect(content().string(containsString("Voltar para o início")))
                .andExpect(content().string(not(containsString("Whitelabel Error Page"))))
                .andExpect(content().string(not(containsString("NoResourceFoundException"))));
    }

    @Test
    void deveTratarUploadAcimaDoLimiteComStatus413() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ExtendedModelMap model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        String view = handler.handleMaxUploadSizeExceeded(
                new MaxUploadSizeExceededException(5_242_880L), model, response);

        assertThat(view).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE.value());
        assertThat(model.get("status")).isEqualTo(HttpStatus.CONTENT_TOO_LARGE.value());
        assertThat((String) model.get("errorMessage")).contains("tamanho máximo");
    }

    @Test
    void deveTratarResponseStatusExceptionSemVazarMotivoInternoEm5xx() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ExtendedModelMap model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        String view = handler.handleResponseStatusException(
                new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "SELECT * FROM secrets"),
                model, response);

        assertThat(view).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(model.get("status")).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat((String) model.get("errorMessage")).doesNotContain("SELECT * FROM secrets");
    }

    @Test
    void deveTratarExcecaoInesperadaSemVazarDetalhesInternos() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ExtendedModelMap model = new ExtendedModelMap();
        MockHttpServletResponse response = new MockHttpServletResponse();

        String view = handler.handleUnexpectedException(
                new RuntimeException("Credencial invalida do banco: senha123"), model, response);

        assertThat(view).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(model.get("status")).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat((String) model.get("errorMessage"))
                .doesNotContain("senha123")
                .doesNotContain("RuntimeException");
    }
}
