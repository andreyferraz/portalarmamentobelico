package com.armamentobelico.portalarmamentobelico.dto;

import java.util.UUID;

public record AliadoPublicCardDTO(
        UUID id,
        String nome,
        String subtituloPt,
        String subtituloEn,
        String descricaoPt,
        String descricaoEn,
        String urlSite,
        String logoPath,
        String textoLogoEfetivo) {
}
