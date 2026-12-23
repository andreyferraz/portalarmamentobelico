package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class EntryGateJsTests {

    @Test
    void devePassarNosTestesUnitariosDoEntryGateEmJs() throws Exception {
        Path script = Path.of("src/test/resources/js/entry-gate-test.mjs");
        Process process = new ProcessBuilder("node", script.toString())
                .redirectErrorStream(true)
                .start();

        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();

        assertThat(exitCode)
                .as("Saída do Node.js:\n%s", output)
                .isZero();
        assertThat(output).contains("ALL PASSED");
    }

    @Test
    void deveConfigurarEstilosAcessiveisEMotionSafeParaOEntryGate() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/static/css/style.css"), StandardCharsets.UTF_8);
        String js = Files.readString(Path.of("src/main/resources/static/js/script.js"), StandardCharsets.UTF_8);

        assertThat(css)
                .contains("html.entry-gate-pending")
                .contains(".entry-gate-dialog")
                .contains(".entry-gate-dialog:modal")
                .contains("overscroll-behavior: contain")
                .contains("transition-behavior: allow-discrete")
                .contains("overlay")
                .contains("data-closing")
                .contains("background: #000000")
                .contains(".entry-gate-artwork-stage")
                .contains("grid-area: 1 / 1")
                .contains(".entry-gate-artwork--denied")
                .contains(".entry-gate-artwork-stage[data-state=\"denied\"]")
                .contains(".entry-gate-artwork-stage[data-state=\"denied\"][data-denied-ready=\"true\"]")
                .contains(".entry-gate-content")
                .contains(".entry-gate-btn:focus-visible")
                .contains("prefers-reduced-motion: reduce")
                .containsPattern("\\.entry-gate-actions\\[hidden\\][^{]*\\{[^}]*display\\s*:\\s*none")
                .containsPattern("\\.entry-gate-question\\[hidden\\][^{]*\\{[^}]*display\\s*:\\s*none")
                .containsPattern("\\.entry-gate-denied\\[hidden\\][^{]*\\{[^}]*display\\s*:\\s*none");

        assertThat(js)
                .contains("ab_entry_gate_passed")
                .contains("initEntryGate")
                .contains("entry-gate-artwork-stage")
                .contains("entry-gate-artwork-denied")
                .contains("entry-gate-content")
                .contains("hasAdminLoginBypass")
                .contains("entry_gate_question")
                .contains("entry_gate_denied")
                .contains("data-closing");
    }
}
