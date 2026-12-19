package com.armamentobelico.portalarmamentobelico.dto;

import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LogoHistoriaFormDTO {

    private UUID id;
    private String tituloPt;
    private String tituloEn;
    private Integer anoInicio;
    private Integer anoFim;
    private Boolean atual = Boolean.FALSE;
    private String edicoesBadgePt;
    private String edicoesBadgeEn;
    private String edicoesLancadasPt;
    private String edicoesLancadasEn;
    private String descricaoPt;
    private String descricaoEn;
    private Integer ordemExibicao = 0;
    private Boolean ativo = Boolean.TRUE;
    private String imagemPathAtual;
}
