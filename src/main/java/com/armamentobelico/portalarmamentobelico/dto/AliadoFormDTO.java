package com.armamentobelico.portalarmamentobelico.dto;

import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AliadoFormDTO {

    private UUID id;
    private String nome;
    private String tipoPt;
    private String tipoEn;
    private String localizacaoPt;
    private String localizacaoEn;
    private String descricaoPt;
    private String descricaoEn;
    private String urlSite;
    private String textoLogo;
    private Integer ordemExibicao = 0;
    private Boolean ativo = Boolean.TRUE;
    private boolean removerLogo = false;
    private String logoPathAtual;
}
