package com.armamentobelico.portalarmamentobelico.dto;

import java.util.List;

import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.PeriodoAcesso;

public record PainelAcessosDTO(
        PeriodoAcesso periodoSelecionado,
        List<PeriodoAcesso> periodosDisponiveis,
        long totalAcessos,
        int paginasComAcesso,
        int totalPaginasMonitoradas,
        ItemRankingAcessoDTO paginaLider,
        List<ItemRankingAcessoDTO> ranking,
        RankingEdicoesDTO edicoes
) {
    public static final int LIMITE_TOP_EDICOES = 10;

    public record ItemRankingAcessoDTO(
            int posicao,
            PaginaMonitorada pagina,
            long quantidade,
            double percentualTotal,
            String percentualFormatado,
            String larguraBarraSvg
    ) {}

    public record RankingEdicoesDTO(
            long totalAcessos,
            int edicoesVisitadas,
            ItemRankingEdicaoDTO edicaoLider,
            List<ItemRankingEdicaoDTO> topEdicoes,
            List<ItemRankingEdicaoDTO> demaisEdicoes,
            List<ItemRankingEdicaoDTO> rankingCompleto
    ) {}

    public record ItemRankingEdicaoDTO(
            int posicao,
            int numeroEdicao,
            String rotuloExibicao,
            String urlPublica,
            boolean disponivelNoCatalogo,
            long acessosPt,
            long acessosEn,
            long quantidade,
            double percentualTotal,
            String percentualFormatado,
            String larguraBarraSvg
    ) {}
}
