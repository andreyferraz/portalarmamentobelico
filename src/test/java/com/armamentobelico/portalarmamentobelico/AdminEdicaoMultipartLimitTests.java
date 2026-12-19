package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoEntrevistaRepository;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminEdicaoMultipartLimitTests {

    private static final Pattern CSRF_INPUT_PATTERN = Pattern.compile(
            "name=\"_csrf\"\\s+value=\"([^\"]+)\"");

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("multipart-limit-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
        registry.add("server.servlet.session.cookie.secure", () -> "false");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private EdicaoRepository edicaoRepository;

    @Autowired
    private EdicaoEntrevistaRepository entrevistaRepository;

    @Value("${app.security.admin.username}")
    private String adminUsername;

    @Value("${app.security.admin.password}")
    private String adminPassword;

    @BeforeEach
    void limparBanco() {
        edicaoRepository.deleteAll();
    }

    @Test
    void deveAceitarCadastroDeEdicaoComMaisDe50PartesNoFormularioMultipart() throws Exception {
        CookieManager cookieManager = new CookieManager();
        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        String baseUrl = "http://localhost:" + port;

        // 1. Obter CSRF da página inicial e autenticar como admin
        HttpResponse<String> homeResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        String loginCsrf = extrairCsrf(homeResp.body());

        String loginForm = "username=" + URLEncoder.encode(adminUsername, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(adminPassword, StandardCharsets.UTF_8)
                + "&_csrf=" + URLEncoder.encode(loginCsrf, StandardCharsets.UTF_8);
        HttpResponse<String> loginResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(loginForm))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(loginResp.statusCode()).isEqualTo(302);
        assertThat(loginResp.headers().firstValue("Location")).hasValueSatisfying(loc -> assertThat(loc).endsWith("/admin"));

        // 2. Obter CSRF autenticado do formulário de nova edição
        HttpResponse<String> formResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/admin/edicoes/nova")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(formResp.statusCode()).isEqualTo(200);
        String formCsrf = extrairCsrf(formResp.body());

        // 3. Montar payload multipart com > 50 partes (campos base + 12 entrevistas * 4 campos + 5 conteúdos extras + capa)
        String boundary = "----AbzBoundary" + UUID.randomUUID();
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        appendField(body, boundary, "_csrf", formCsrf);
        appendField(body, boundary, "idioma", "PT");
        appendField(body, boundary, "numeroEdicao", "59");
        appendField(body, boundary, "titulo", "Armamento Bélico #59");
        appendField(body, boundary, "subtitulo", "Edição Especial Subterrânea");
        appendField(body, boundary, "mesLancamento", "Dezembro");
        appendField(body, boundary, "anoLancamento", "2026");
        appendField(body, boundary, "anoRevista", "Ano 19");
        appendField(body, boundary, "paginas", "80");
        appendField(body, boundary, "publicado", "true");
        appendField(body, boundary, "_publicado", "on");
        appendField(body, boundary, "preco", "35.00");
        appendField(body, boundary, "statusEstoque", "AVAILABLE");
        appendField(body, boundary, "quantidadeEstoque", "100");
        appendField(body, boundary, "prazoPostagem", "3 dias úteis");
        appendField(body, boundary, "descricao", "Edição completa com 12 entrevistas.");
        appendField(body, boundary, "formato", "A5");
        appendField(body, boundary, "tiragem", "300 cópias");
        appendField(body, boundary, "papelImpressao", "Offset 90g");
        appendField(body, boundary, "youtubeUrl", "");
        appendFile(body, boundary, "capa", "capa-59.png", "image/png", criarPngBytes());

        int totalEntrevistas = 12;
        for (int i = 0; i < totalEntrevistas; i++) {
            appendField(body, boundary, "entrevistas[" + i + "].indicacaoBandaId", "");
            appendField(body, boundary, "entrevistas[" + i + "].banda", "Horda " + (i + 1));
            appendField(body, boundary, "entrevistas[" + i + "].pais", "Brasil");
            appendField(body, boundary, "entrevistas[" + i + "].estilo", "Death Metal");
            appendField(body, boundary, "entrevistas[" + i + "].linkOuvir",
                    "https://horda" + (i + 1) + ".bandcamp.com");
        }
        for (int i = 0; i < 5; i++) {
            appendField(body, boundary, "conteudosExtras[" + i + "]", "Conteúdo extra " + (i + 1));
        }
        body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpResponse<String> postResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/admin/edicoes"))
                        .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                        .build(),
                HttpResponse.BodyHandlers.ofString());

        assertThat(postResp.statusCode())
                .as("Esperava redirecionamento 302 ao cadastrar edição com >50 partes, mas recebeu %d: %s",
                        postResp.statusCode(), postResp.body())
                .isEqualTo(302);
        assertThat(postResp.headers().firstValue("Location"))
                .hasValueSatisfying(loc -> assertThat(loc).endsWith("/admin/edicoes"));

        Edicao criada = edicaoRepository.findByNumeroEdicaoAndIdioma(59, IdiomaEdicao.PT).orElseThrow();
        var salvas = entrevistaRepository.findByEdicaoIdOrderByOrdemAsc(criada.getId());
        assertThat(salvas).hasSize(totalEntrevistas);
        assertThat(salvas.get(0).getLinkOuvir()).isEqualTo("https://horda1.bandcamp.com");
    }

    private static String extrairCsrf(String html) {
        Matcher matcher = CSRF_INPUT_PATTERN.matcher(html);
        assertThat(matcher.find()).as("Token CSRF não encontrado no HTML").isTrue();
        return matcher.group(1);
    }

    private static void appendField(ByteArrayOutputStream out, String boundary, String name, String value)
            throws IOException {
        String part = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n"
                + value + "\r\n";
        out.write(part.getBytes(StandardCharsets.UTF_8));
    }

    private static void appendFile(ByteArrayOutputStream out, String boundary, String name, String filename,
            String contentType, byte[] data) throws IOException {
        String header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + filename + "\"\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.UTF_8));
        out.write(data);
        out.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] criarPngBytes() throws IOException {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 12, 12);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }
}
