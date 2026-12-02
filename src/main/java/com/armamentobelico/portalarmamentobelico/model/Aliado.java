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

@Table("aliado")
@Getter
@Setter
@NoArgsConstructor
public class Aliado implements Persistable<UUID> {

    @Id
    @Column("id")
    private UUID id;

    @Column("nome")
    private String nome;

    @Column("tipo_pt")
    private String tipoPt;

    @Column("tipo_en")
    private String tipoEn;

    @Column("localizacao_pt")
    private String localizacaoPt;

    @Column("localizacao_en")
    private String localizacaoEn;

    @Column("descricao_pt")
    private String descricaoPt;

    @Column("descricao_en")
    private String descricaoEn;

    @Column("url_site")
    private String urlSite;

    @Column("logo_path")
    private String logoPath;

    @Column("texto_logo")
    private String textoLogo;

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

    public String getSubtituloPt() {
        if (localizacaoPt != null && !localizacaoPt.isBlank()) {
            return tipoPt + " • " + localizacaoPt;
        }
        return tipoPt;
    }

    public String getTextoLogoEfetivo() {
        if (textoLogo != null && !textoLogo.isBlank()) {
            return textoLogo;
        }
        return nome;
    }

    public String getStatusTraducaoEn() {
        boolean temTipoEn = tipoEn != null && !tipoEn.isBlank();
        boolean temDescricaoEn = descricaoEn != null && !descricaoEn.isBlank();
        boolean temLocPt = localizacaoPt != null && !localizacaoPt.isBlank();
        boolean temLocEn = localizacaoEn != null && !localizacaoEn.isBlank();

        boolean algumEn = temTipoEn || temDescricaoEn || temLocEn;
        if (!algumEn) {
            return "APENAS_PT";
        }
        boolean completa = temTipoEn && temDescricaoEn && (!temLocPt || temLocEn);
        return completa ? "COMPLETA" : "PARCIAL";
    }
}
