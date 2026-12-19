package com.armamentobelico.portalarmamentobelico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AssinaturaPublicControllerTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("assinatura-ctrl-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveExibirApenasEtapaInicialEOcultarEtapasNaoLiberadas() throws Exception {
        mockMvc.perform(get("/assinatura"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"sub-step-1\"")))
                .andExpect(content().string(not(containsString("id=\"sub-step-1\" hidden"))))
                .andExpect(content().string(containsString("id=\"sub-next-1\"")))
                .andExpect(content().string(containsString("id=\"sub-step-2\" disabled hidden")))
                .andExpect(content().string(containsString("id=\"sub-prev-2\"")))
                .andExpect(content().string(containsString("id=\"sub-next-2\"")))
                .andExpect(content().string(containsString("id=\"sub-step-3\" disabled hidden")))
                .andExpect(content().string(containsString("id=\"sub-prev-3\"")))
                .andExpect(content().string(containsString("id=\"sub-submit-btn\"")));
    }

    @Test
    void deveExibirCardDeAssinaturaComValoresPixECartaoETextosFormatados() throws Exception {
        mockMvc.perform(get("/assinatura"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("R$ 20,00")))
                .andExpect(content().string(containsString("no Pix")))
                .andExpect(content().string(containsString("R$ 22,00")))
                .andExpect(content().string(containsString("Cartão de crédito")))
                .andExpect(content().string(containsString("<span><strong>12 meses</strong> de assinatura</span>")))
                .andExpect(content().string(containsString(
                        "<span><strong>4 edições</strong> no período — 1 edição a cada 3 meses de pagamento</span>")))
                .andExpect(content().string(containsString("<span>Brindes inclusos</span>")));
    }

    @Test
    void deveServirScriptComLogicaDasEtapasDeAssinatura() throws Exception {
        mockMvc.perform(get("/js/script.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("initSubscriptionPage")));
    }
}
