package com.armamentobelico.portalarmamentobelico;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AdminThemeToggleTests {

    private static final Path ADMIN_TEMPLATES_DIR = Path.of("src/main/resources/templates/admin");
    private static final Path ADMIN_JS = Path.of("src/main/resources/static/js/admin.js");
    private static final Path ADMIN_CSS = Path.of("src/main/resources/static/css/admin.css");

    @Test
    void todosTemplatesAdminDevemConterBotaoTemaComIconesSolLuaEBootstrapTema() throws IOException {
        List<Path> templates;
        try (Stream<Path> walk = Files.walk(ADMIN_TEMPLATES_DIR)) {
            templates = walk
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".html"))
                    .sorted()
                    .toList();
        }

        assertThat(templates).hasSize(11);

        for (Path template : templates) {
            String html = Files.readString(template, StandardCharsets.UTF_8);
            String label = ADMIN_TEMPLATES_DIR.relativize(template).toString();

            assertThat(html)
                    .as("Meta color-scheme em %s", label)
                    .contains("<meta name=\"color-scheme\" content=\"light dark\">");

            assertThat(html)
                    .as("Script inicial de hidratacao de tema em %s", label)
                    .contains("document.documentElement.dataset.theme = savedScheme;")
                    .contains("document.documentElement.style.colorScheme = savedScheme;");

            assertThat(html)
                    .as("Botao de tema com icone de sol completo e lua em %s", label)
                    .contains("id=\"theme-toggle-btn\"")
                    .contains("class=\"nav-icon theme-icon-sun\"")
                    .contains("class=\"nav-icon theme-icon-moon\"")
                    .contains("id=\"theme-toggle-label\"")
                    .contains("<path d=\"m19.07 4.93-1.41 1.41\"></path>");

            int footerStart = html.indexOf("<div class=\"sidebar-footer\">");
            int footerEnd = html.indexOf("</aside>", footerStart);
            assertThat(footerStart).as("sidebar-footer em %s", label).isGreaterThan(-1);
            assertThat(footerEnd).as("fechamento aside em %s", label).isGreaterThan(footerStart);

            String sidebarFooter = html.substring(footerStart, footerEnd);
            assertThat(sidebarFooter)
                    .as("Icone do link publico no sidebar-footer em %s", label)
                    .contains("<polyline points=\"15 3 21 3 21 9\"></polyline>");

            assertThat(html)
                    .as("Carregamento de admin.js em %s", label)
                    .contains("th:src=\"@{/js/admin.js}\"");
        }
    }

    @Test
    void adminJsECssDevemSuportarAlternanciaConfiavelDeTemaEIcones() throws IOException {
        String js = Files.readString(ADMIN_JS, StandardCharsets.UTF_8);
        String css = Files.readString(ADMIN_CSS, StandardCharsets.UTF_8);

        assertThat(js)
                .contains("document.documentElement.style.colorScheme")
                .contains("document.documentElement.dataset.theme")
                .contains(".theme-icon-sun")
                .contains(".theme-icon-moon")
                .contains("aria-pressed");

        assertThat(css)
                .contains(":root[data-theme=\"dark\"]")
                .contains(":root[data-theme=\"light\"]")
                .contains("#theme-toggle-btn .theme-icon-sun")
                .contains("#theme-toggle-btn .theme-icon-moon");
    }
}
