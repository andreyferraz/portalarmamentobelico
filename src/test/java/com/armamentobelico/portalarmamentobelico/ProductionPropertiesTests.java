package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class ProductionPropertiesTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("prod-props-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private Environment environment;

    @Test
    void sessionCookiesAreHardenedByDefault() {
        assertThat(environment.getProperty("server.servlet.session.cookie.http-only")).isEqualTo("true");
        assertThat(environment.getProperty("server.servlet.session.cookie.same-site")).isEqualTo("lax");
        assertThat(environment.getProperty("server.servlet.session.cookie.secure")).isEqualTo("true");
    }

    @Test
    void errorResponsesDoNotExposeInternalDetails() {
        assertThat(environment.getProperty("server.error.include-stacktrace")).isEqualTo("never");
        assertThat(environment.getProperty("server.error.include-message")).isEqualTo("never");
        assertThat(environment.getProperty("server.error.include-binding-errors")).isEqualTo("never");
        assertThat(environment.getProperty("server.error.include-exception")).isEqualTo("false");
    }

    @Test
    void thymeleafCacheIsEnabledByDefault() throws IOException {
        Properties raw = loadRawApplicationProperties();
        assertThat(raw.getProperty("spring.thymeleaf.cache")).isEqualTo("${APP_THYMELEAF_CACHE:true}");
        assertThat(environment.getProperty("spring.thymeleaf.cache")).isEqualTo("true");
    }

    @Test
    void datasourceAndUploadPathsAllowEnvironmentOverridesWithoutPublicHtml() throws IOException {
        Properties raw = loadRawApplicationProperties();
        String datasourceUrl = raw.getProperty("spring.datasource.url");
        String uploadDir = raw.getProperty("upload.dir");

        assertThat(datasourceUrl).isEqualTo("${SPRING_DATASOURCE_URL:jdbc:sqlite:armamentobelico.db}");
        assertThat(uploadDir).isEqualTo("${UPLOAD_DIR:${user.dir}/armamentobelico-uploads}");
        assertThat(datasourceUrl).doesNotContain("public_html");
        assertThat(uploadDir).doesNotContain("public_html");
    }

    @Test
    void adminPasswordIsNotHardcodedAndForwardedHeadersAreSafeByDefault() throws IOException {
        Properties raw = loadRawApplicationProperties();
        assertThat(raw.getProperty("app.security.admin.password")).isEqualTo("${APP_SECURITY_ADMIN_PASSWORD:}");
        assertThat(raw.getProperty("server.request.header.forwarded.strategy"))
                .isEqualTo("${APP_FORWARD_HEADERS_STRATEGY:none}");
        assertThat(raw.getProperty("server.tomcat.remoteip.internal-proxies"))
                .isEqualTo("${APP_TRUSTED_PROXIES:127.0.0.0/8, ::1/128}");
    }

    private Properties loadRawApplicationProperties() throws IOException {
        Properties raw = new Properties();
        try (InputStream in = new ClassPathResource("application.properties").getInputStream()) {
            raw.load(in);
        }
        return raw;
    }
}
