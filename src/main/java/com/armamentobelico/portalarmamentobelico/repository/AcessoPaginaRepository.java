package com.armamentobelico.portalarmamentobelico.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;

@Repository
public class AcessoPaginaRepository {

    public record ContagemEdicaoBruta(
            int numeroEdicao,
            long acessosPt,
            long acessosEn,
            long total,
            String tituloPt,
            String tituloEn,
            boolean publicadaPt,
            boolean publicadaEn
    ) {}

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

    private static final String SQL_INCREMENTAR_EDICAO = """
            INSERT INTO acesso_edicao_diario (data_acesso, numero_edicao, idioma, quantidade, atualizado_em)
            VALUES (?, ?, ?, 1, ?)
            ON CONFLICT(data_acesso, numero_edicao, idioma)
            DO UPDATE SET
                quantidade = acesso_edicao_diario.quantidade + 1,
                atualizado_em = excluded.atualizado_em
            """;

    private static final String SQL_SOMAR_EDICOES_INTERVALO = """
            SELECT
                agg.numero_edicao,
                agg.total_pt,
                agg.total_en,
                agg.total,
                pt.titulo AS titulo_pt,
                en.titulo AS titulo_en,
                COALESCE(pt.publicado, 0) AS publicada_pt,
                COALESCE(en.publicado, 0) AS publicada_en
            FROM (
                SELECT
                    numero_edicao,
                    SUM(CASE WHEN idioma = 'PT' THEN quantidade ELSE 0 END) AS total_pt,
                    SUM(CASE WHEN idioma = 'EN' THEN quantidade ELSE 0 END) AS total_en,
                    SUM(quantidade) AS total
                FROM acesso_edicao_diario
                WHERE data_acesso >= ? AND data_acesso <= ?
                GROUP BY numero_edicao
                HAVING SUM(quantidade) > 0
            ) agg
            LEFT JOIN edicao pt ON pt.numero_edicao = agg.numero_edicao AND pt.idioma = 'PT'
            LEFT JOIN edicao en ON en.numero_edicao = agg.numero_edicao AND en.idioma = 'EN'
            ORDER BY agg.total DESC, agg.numero_edicao DESC
            """;

    private static final String SQL_SOMAR_EDICOES_TOTAL = """
            SELECT
                agg.numero_edicao,
                agg.total_pt,
                agg.total_en,
                agg.total,
                pt.titulo AS titulo_pt,
                en.titulo AS titulo_en,
                COALESCE(pt.publicado, 0) AS publicada_pt,
                COALESCE(en.publicado, 0) AS publicada_en
            FROM (
                SELECT
                    numero_edicao,
                    SUM(CASE WHEN idioma = 'PT' THEN quantidade ELSE 0 END) AS total_pt,
                    SUM(CASE WHEN idioma = 'EN' THEN quantidade ELSE 0 END) AS total_en,
                    SUM(quantidade) AS total
                FROM acesso_edicao_diario
                GROUP BY numero_edicao
                HAVING SUM(quantidade) > 0
            ) agg
            LEFT JOIN edicao pt ON pt.numero_edicao = agg.numero_edicao AND pt.idioma = 'PT'
            LEFT JOIN edicao en ON en.numero_edicao = agg.numero_edicao AND en.idioma = 'EN'
            ORDER BY agg.total DESC, agg.numero_edicao DESC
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

    public void incrementarAcessoEdicao(
            LocalDate dataAcesso,
            int numeroEdicao,
            IdiomaEdicao idioma,
            Instant atualizadoEm) {
        jdbcTemplate.update(
                SQL_INCREMENTAR_EDICAO,
                dataAcesso.toString(),
                numeroEdicao,
                idioma.name(),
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

    public List<ContagemEdicaoBruta> somarAcessosEdicoesPorIntervalo(
            LocalDate dataInicialInclusiva,
            LocalDate dataFinalInclusiva) {
        return jdbcTemplate.query(
                SQL_SOMAR_EDICOES_INTERVALO,
                (rs, rowNum) -> mapContagemEdicao(rs),
                dataInicialInclusiva.toString(),
                dataFinalInclusiva.toString());
    }

    public List<ContagemEdicaoBruta> somarAcessosEdicoesTotais() {
        return jdbcTemplate.query(
                SQL_SOMAR_EDICOES_TOTAL,
                (rs, rowNum) -> mapContagemEdicao(rs));
    }

    private ContagemEdicaoBruta mapContagemEdicao(ResultSet rs) throws SQLException {
        return new ContagemEdicaoBruta(
                rs.getInt("numero_edicao"),
                rs.getLong("total_pt"),
                rs.getLong("total_en"),
                rs.getLong("total"),
                rs.getString("titulo_pt"),
                rs.getString("titulo_en"),
                rs.getInt("publicada_pt") == 1,
                rs.getInt("publicada_en") == 1);
    }
}
