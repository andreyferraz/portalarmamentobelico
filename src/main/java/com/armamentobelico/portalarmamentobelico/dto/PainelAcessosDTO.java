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
        List<ItemRankingAcessoDTO> ranking
) {
    public record ItemRankingAcessoDTO(
            int posicao,
            PaginaMonitorada pagina,
            long quantidade,
            double percentualTotal,
            String percentualFormatado,
            String larguraBarraSvg
    ) {}
}
