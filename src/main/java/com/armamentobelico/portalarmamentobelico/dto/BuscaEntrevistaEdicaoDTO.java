package com.armamentobelico.portalarmamentobelico.dto;

import java.util.List;

public record BuscaEntrevistaEdicaoDTO(
        EdicaoCatalogoItemDTO edicao,
        List<String> bandasEncontradas) {
}
