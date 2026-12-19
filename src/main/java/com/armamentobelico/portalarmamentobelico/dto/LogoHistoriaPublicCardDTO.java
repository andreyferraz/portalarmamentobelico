package com.armamentobelico.portalarmamentobelico.dto;

import java.util.UUID;

public record LogoHistoriaPublicCardDTO(
        UUID id,
        boolean atual,
        String periodoTagPt,
        String periodoTagEn,
        String periodoUsoPt,
        String periodoUsoEn,
        String edicoesBadgePt,
        String edicoesBadgeEn,
        String edicoesLancadasPt,
        String edicoesLancadasEn,
        String tituloPt,
        String tituloEn,
        String descricaoPt,
        String descricaoEn,
        String imagemPath) {
}
