package com.armamentobelico.portalarmamentobelico.model;

public enum PeriodoAcesso {

    DIAS_7("7d", "Últimos 7 dias", 7),
    DIAS_30("30d", "Últimos 30 dias", 30),
    DIAS_90("90d", "Últimos 90 dias", 90),
    TOTAL("total", "Todo o período", null);

    private final String codigo;
    private final String rotulo;
    private final Integer dias;

    PeriodoAcesso(String codigo, String rotulo, Integer dias) {
        this.codigo = codigo;
        this.rotulo = rotulo;
        this.dias = dias;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getRotulo() {
        return rotulo;
    }

    public Integer getDias() {
        return dias;
    }

    public static PeriodoAcesso fromCodigoOuPadrao(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return DIAS_30;
        }
        String normalizado = codigo.trim().toLowerCase();
        for (PeriodoAcesso periodo : values()) {
            if (periodo.codigo.equals(normalizado)) {
                return periodo;
            }
        }
        return DIAS_30;
    }
}
