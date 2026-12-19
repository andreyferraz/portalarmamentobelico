package com.armamentobelico.portalarmamentobelico.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ConfiguracaoPortalRepository {

    private static final String SQL_BUSCAR = "SELECT valor FROM configuracao_portal WHERE chave = ?";

    private static final String SQL_SALVAR = """
            INSERT INTO configuracao_portal (chave, valor, atualizado_em)
            VALUES (?, ?, ?)
            ON CONFLICT(chave)
            DO UPDATE SET
                valor = excluded.valor,
                atualizado_em = excluded.atualizado_em
            """;

    private static final String SQL_REMOVER = "DELETE FROM configuracao_portal WHERE chave = ?";

    private final JdbcTemplate jdbcTemplate;

    public ConfiguracaoPortalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<String> buscarValor(String chave) {
        List<String> valores = jdbcTemplate.query(
                SQL_BUSCAR,
                (rs, rowNum) -> rs.getString("valor"),
                chave);
        return valores.isEmpty() ? Optional.empty() : Optional.ofNullable(valores.get(0));
    }

    public void salvar(String chave, String valor, Instant atualizadoEm) {
        jdbcTemplate.update(SQL_SALVAR, chave, valor, atualizadoEm.toString());
    }

    public void remover(String chave) {
        jdbcTemplate.update(SQL_REMOVER, chave);
    }
}
