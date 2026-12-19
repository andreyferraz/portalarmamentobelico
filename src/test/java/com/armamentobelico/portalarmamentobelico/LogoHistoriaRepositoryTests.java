package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;
import com.armamentobelico.portalarmamentobelico.repository.LogoHistoriaRepository;

@SpringBootTest
class LogoHistoriaRepositoryTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("logo-historia-repo-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private LogoHistoriaRepository logoHistoriaRepository;

    @BeforeEach
    void limparBanco() {
        logoHistoriaRepository.deleteAll();
    }

    private LogoHistoria novaLogo(String tituloPt, int anoInicio, Integer anoFim, boolean atual, int ordemExibicao,
            boolean ativo) {
        LogoHistoria logo = new LogoHistoria();
        logo.setId(UUID.randomUUID());
        logo.setTituloPt(tituloPt);
        logo.setAnoInicio(anoInicio);
        logo.setAnoFim(atual ? null : anoFim);
        logo.setAtual(atual);
        logo.setEdicoesBadgePt("Edições #01 a #15");
        logo.setEdicoesLancadasPt("#01 a #15");
        logo.setDescricaoPt("Descrição de teste da evolução da logo do Armamento Bélico.");
        logo.setImagemPath(UUID.randomUUID() + ".webp");
        logo.setOrdemExibicao(ordemExibicao);
        logo.setAtivo(ativo);
        String agora = Instant.now().toString();
        logo.setCriadoEm(agora);
        logo.setAtualizadoEm(agora);
        logo.markAsNew();
        return logo;
    }

    @Test
    void deveOrdenarAtivasPorOrdemAnoInicioETituloCaseInsensitive() {
        logoHistoriaRepository.save(novaLogo("beta fase", 2018, 2023, false, 2, true));
        logoHistoriaRepository.save(novaLogo("Alfa Fase", 2018, 2023, false, 2, true));
        logoHistoriaRepository.save(novaLogo("Fase Anterior", 2013, 2017, false, 2, true));
        logoHistoriaRepository.save(novaLogo("Primeira Logo", 2008, 2012, false, 1, true));
        logoHistoriaRepository.save(novaLogo("Logo Oculta", 2000, 2007, false, 0, false));

        List<LogoHistoria> ativas = logoHistoriaRepository.findAllAtivasOrdenadas();

        assertThat(ativas)
                .extracting(LogoHistoria::getTituloPt)
                .containsExactly("Primeira Logo", "Fase Anterior", "Alfa Fase", "beta fase");
    }

    @Test
    void deveFiltrarPorStatusEContarAtivasEInativas() {
        logoHistoriaRepository.save(novaLogo("Logo 1", 2008, 2012, false, 1, true));
        logoHistoriaRepository.save(novaLogo("Logo 2", 2024, null, true, 2, true));
        logoHistoriaRepository.save(novaLogo("Logo Rascunho", 2015, 2017, false, 0, false));

        assertThat(logoHistoriaRepository.findAllOrdenadas())
                .extracting(LogoHistoria::getTituloPt)
                .containsExactly("Logo Rascunho", "Logo 1", "Logo 2");

        assertThat(logoHistoriaRepository.findByAtivoOrdenadas(1))
                .extracting(LogoHistoria::getTituloPt)
                .containsExactly("Logo 1", "Logo 2");

        assertThat(logoHistoriaRepository.findByAtivoOrdenadas(0))
                .extracting(LogoHistoria::getTituloPt)
                .containsExactly("Logo Rascunho");

        assertThat(logoHistoriaRepository.countAtivas()).isEqualTo(2L);
        assertThat(logoHistoriaRepository.countInativas()).isEqualTo(1L);
    }

    @Test
    void deveGarantirApenasUmaLogoAtualViaIndiceUnicoParcialEDesmarcarTodasAtuais() {
        LogoHistoria primeiraAtual = logoHistoriaRepository.save(novaLogo("Logo Atual", 2024, null, true, 2, true));

        assertThatThrownBy(() -> logoHistoriaRepository.save(novaLogo("Outra Atual", 2026, null, true, 3, true)))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("UNIQUE constraint failed: logo_historia.atual");

        logoHistoriaRepository.desmarcarTodasAtuais(Instant.now().toString());
        assertThat(logoHistoriaRepository.findById(primeiraAtual.getId()).orElseThrow().getAtual()).isFalse();

        LogoHistoria novaAtual = logoHistoriaRepository.save(novaLogo("Outra Atual", 2026, null, true, 3, true));
        assertThat(novaAtual.getAtual()).isTrue();
    }
}
