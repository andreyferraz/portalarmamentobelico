package com.armamentobelico.portalarmamentobelico.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;

@Repository
public class AcessoPaginaRepository {

    private static final String SQL_INCREMENTAR = """
            INSERT INTO acesso_pagina_diario (data_acesso, pagina_chave, quantidade, atualizado_em)
            VALUES (?, ?, 1, ?)
            ON CONFLICT(data_acesso, pagina_chave)
            DO UPDATE SET
                quantidade = acesso_pagina_diario.quantidade + 1,
                atualizado_em = excluded.atualizado_em
            """;

    private static final String SQL_SOMAR_INTERVALO = """
            SELECT pagina_chave, SUM(quantidade) AS total
            FROM acesso_pagina_diario
            WHERE data_acesso >= ? AND data_acesso <= ?
            GROUP BY pagina_chave
            """;

    private static final String SQL_SOMAR_TOTAL = """
            SELECT pagina_chave, SUM(quantidade) AS total
            FROM acesso_pagina_diario
            GROUP BY pagina_chave
            """;

    private final JdbcTemplate jdbcTemplate;

    public AcessoPaginaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void incrementarAcesso(LocalDate dataAcesso, PaginaMonitorada pagina, Instant atualizadoEm) {
        jdbcTemplate.update(
                SQL_INCREMENTAR,
                dataAcesso.toString(),
                pagina.getChave(),
                atualizadoEm.toString());
    }

    public Map<String, Long> somarAcessosPorIntervalo(LocalDate dataInicialInclusiva, LocalDate dataFinalInclusiva) {
        return jdbcTemplate.query(
                SQL_SOMAR_INTERVALO,
                rs -> {
                    Map<String, Long> resultado = new LinkedHashMap<>();
                    while (rs.next()) {
                        resultado.put(rs.getString("pagina_chave"), rs.getLong("total"));
                    }
                    return resultado;
                },
                dataInicialInclusiva.toString(),
                dataFinalInclusiva.toString());
    }

    public Map<String, Long> somarAcessosTotais() {
        return jdbcTemplate.query(
                SQL_SOMAR_TOTAL,
                rs -> {
                    Map<String, Long> resultado = new LinkedHashMap<>();
                    while (rs.next()) {
                        resultado.put(rs.getString("pagina_chave"), rs.getLong("total"));
                    }
                    return resultado;
                });
    }
}
