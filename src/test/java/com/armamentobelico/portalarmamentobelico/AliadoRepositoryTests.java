package com.armamentobelico.portalarmamentobelico;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.armamentobelico.portalarmamentobelico.model.Aliado;
import com.armamentobelico.portalarmamentobelico.repository.AliadoRepository;

@SpringBootTest
class AliadoRepositoryTests {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + tempDir.resolve("aliado-repo-test.db"));
        registry.add("upload.dir", () -> tempDir.resolve("uploads").toString());
    }

    @Autowired
    private AliadoRepository aliadoRepository;

    @BeforeEach
    void limparBanco() {
        aliadoRepository.deleteAll();
    }

    private Aliado novoAliado(String nome, int ordemExibicao, boolean ativo) {
        Aliado aliado = new Aliado();
        aliado.setId(UUID.randomUUID());
        aliado.setNome(nome);
        aliado.setTipoPt("Selo / Distro");
        aliado.setLocalizacaoPt("Brasil");
        aliado.setDescricaoPt("Descrição de teste para aliado do underground extremo.");
        aliado.setUrlSite("https://example.org/" + nome.toLowerCase().replace(" ", "-"));
        aliado.setOrdemExibicao(ordemExibicao);
        aliado.setAtivo(ativo);
        String agora = Instant.now().toString();
        aliado.setCriadoEm(agora);
        aliado.setAtualizadoEm(agora);
        aliado.markAsNew();
        return aliado;
    }

    @Test
    void deveInserirEOrdenarApenasAtivosPorOrdemENomeCaseInsensitive() {
        aliadoRepository.save(novoAliado("Mutilation Productions", 2, true));
        aliadoRepository.save(novoAliado("black hole productions", 2, true));
        aliadoRepository.save(novoAliado("Extremely Rotten Productions", 1, true));
        aliadoRepository.save(novoAliado("Aliado Oculto", 0, false));

        List<Aliado> ativos = aliadoRepository.findAllAtivosOrdenados();

        assertThat(ativos)
                .extracting(Aliado::getNome)
                .containsExactly(
                        "Extremely Rotten Productions",
                        "black hole productions",
                        "Mutilation Productions");
    }

    @Test
    void deveFiltrarPorStatusEContarAtivosEInativos() {
        aliadoRepository.save(novoAliado("Cogumelo Records", 1, true));
        aliadoRepository.save(novoAliado("Nuclear War Now!", 2, true));
        aliadoRepository.save(novoAliado("Selo Pausado", 0, false));

        assertThat(aliadoRepository.findAllOrdenados())
                .extracting(Aliado::getNome)
                .containsExactly("Selo Pausado", "Cogumelo Records", "Nuclear War Now!");

        assertThat(aliadoRepository.findByAtivoOrdenados(1))
                .extracting(Aliado::getNome)
                .containsExactly("Cogumelo Records", "Nuclear War Now!");

        assertThat(aliadoRepository.findByAtivoOrdenados(0))
                .extracting(Aliado::getNome)
                .containsExactly("Selo Pausado");

        assertThat(aliadoRepository.countAtivos()).isEqualTo(2L);
        assertThat(aliadoRepository.countInativos()).isEqualTo(1L);
    }
}
