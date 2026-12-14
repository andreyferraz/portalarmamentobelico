package com.armamentobelico.portalarmamentobelico;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EventoFeatureFlagTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("evento-flag-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveEsconderLinkEventosNoMenuERodapePorPadrao() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("href=\"/eventos\""))))
                .andExpect(content().string(not(containsString("data-i18n=\"nav_events\""))));

        mockMvc.perform(get("/aliados"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("href=\"/eventos\""))));

        mockMvc.perform(get("/indique"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("href=\"/eventos\""))));
    }

    @Test
    void deveBloquearAcessoDiretoRotaEventosQuandoDesabilitada() throws Exception {
        mockMvc.perform(get("/eventos"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/eventos").with(csrf()))
                .andExpect(status().isNotFound());
    }
}
