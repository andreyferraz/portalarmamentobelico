package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class ArchiveCatalogJsTests {

    @Test
    void devePassarNosTestesUnitariosDeFiltroDeAnoEPaginacaoEmJs() throws Exception {
        Path script = Path.of("src/test/resources/js/archive-catalog-test.mjs");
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
    void deveConfigurarEstilosAcessiveisEMotionSafeParaFiltroEPaginacaoDoArquivo() throws Exception {
        String css = Files.readString(Path.of("src/main/resources/static/css/style.css"), StandardCharsets.UTF_8);
        String js = Files.readString(Path.of("src/main/resources/static/js/script.js"), StandardCharsets.UTF_8);

        assertThat(css)
                .contains(".archive-year-select")
                .contains("appearance: base-select")
                .contains("::picker(select)")
                .contains(".archive-pagination")
                .contains(".archive-page-btn")
                .contains("[aria-current=\"page\"]")
                .contains("[aria-disabled=\"true\"]")
                .contains("pointer: coarse");

        assertThat(js)
                .contains("prefers-reduced-motion: reduce")
                .contains("aria-current=\"page\"")
                .contains("aria-disabled")
                .contains("decoding=\"async\"")
                .contains("replaceState")
                .contains("archive_filter_year_all")
                .contains("<a href=");
    }
}
