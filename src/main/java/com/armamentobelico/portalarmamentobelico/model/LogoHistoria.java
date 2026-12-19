package com.armamentobelico.portalarmamentobelico.model;

import java.util.UUID;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Table("logo_historia")
@Getter
@Setter
@NoArgsConstructor
public class LogoHistoria implements Persistable<UUID> {

    @Id
    @Column("id")
    private UUID id;

    @Column("titulo_pt")
    private String tituloPt;

    @Column("titulo_en")
    private String tituloEn;

    @Column("ano_inicio")
    private Integer anoInicio;

    @Column("ano_fim")
    private Integer anoFim;

    @Column("atual")
    private Boolean atual = Boolean.FALSE;

    @Column("edicoes_badge_pt")
    private String edicoesBadgePt;

    @Column("edicoes_badge_en")
    private String edicoesBadgeEn;

    @Column("edicoes_lancadas_pt")
    private String edicoesLancadasPt;

    @Column("edicoes_lancadas_en")
    private String edicoesLancadasEn;

    @Column("descricao_pt")
    private String descricaoPt;

    @Column("descricao_en")
    private String descricaoEn;

    @Column("imagem_path")
    private String imagemPath;

    @Column("ordem_exibicao")
    private Integer ordemExibicao = 0;

    @Column("ativo")
    private Boolean ativo = Boolean.TRUE;

    @Column("criado_em")
    private String criadoEm;

    @Column("atualizado_em")
    private String atualizadoEm;

    @Transient
    private boolean isNew = false;

    @Override
    public boolean isNew() {
        return isNew || id == null;
    }

    public void markAsNew() {
        this.isNew = true;
    }

    public String getPeriodoTagPt() {
        if (Boolean.TRUE.equals(atual)) {
            return anoInicio + " – Presente";
        }
        if (anoFim != null && !anoFim.equals(anoInicio)) {
            return anoInicio + " – " + anoFim;
        }
        return String.valueOf(anoInicio);
    }

    public String getStatusTraducaoEn() {
        boolean temTituloEn = tituloEn != null && !tituloEn.isBlank();
        boolean temBadgeEn = edicoesBadgeEn != null && !edicoesBadgeEn.isBlank();
        boolean temLancadasEn = edicoesLancadasEn != null && !edicoesLancadasEn.isBlank();
        boolean temDescricaoEn = descricaoEn != null && !descricaoEn.isBlank();

        boolean algumEn = temTituloEn || temBadgeEn || temLancadasEn || temDescricaoEn;
        if (!algumEn) {
            return "APENAS_PT";
        }
        boolean completo = temTituloEn && temBadgeEn && temLancadasEn && temDescricaoEn;
        return completo ? "COMPLETA" : "PARCIAL";
    }
}
