package com.armamentobelico.portalarmamentobelico.model;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum PaginaMonitorada {

    INICIO("INICIO", "Início", "/", "/", 1),
    HISTORIA("HISTORIA", "História", "/historia", "/historia", 2),
    ARQUIVO("ARQUIVO", "Arquivo de Edições", "/arquivo", "/arquivo", 3),
    LEITURA_EDICOES("LEITURA_EDICOES", "Leitura de Edições", "/edicoes/{idioma}/{numero}", "/edicoes/{idioma}/{numero}", 4),
    NOTICIAS("NOTICIAS", "Notícias", "/noticias", "/noticias", 5),
    LEITURA_NOTICIAS("LEITURA_NOTICIAS", "Leitura de Notícias", "/noticias/{slug}", "/noticias/{slug}", 6),
    EVENTOS("EVENTOS", "Eventos", "/eventos", "/eventos", 7),
    ALIADOS("ALIADOS", "Aliados", "/aliados", "/aliados", 8),
    INDIQUE("INDIQUE", "Indique uma Banda", "/indique", "/indique", 9),
    ASSINATURA("ASSINATURA", "Assinatura", "/assinatura", "/assinatura", 10),
    PRIVACIDADE("PRIVACIDADE", "Privacidade", "/privacidade", "/privacidade", 11);

    private static final Map<String, PaginaMonitorada> POR_PADRAO_ROTA = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(PaginaMonitorada::getPadraoRota, Function.identity()));

    private final String chave;
    private final String rotulo;
    private final String rotaExibicao;
    private final String padraoRota;
    private final int ordemPadrao;

    PaginaMonitorada(String chave, String rotulo, String rotaExibicao, String padraoRota, int ordemPadrao) {
        this.chave = chave;
        this.rotulo = rotulo;
        this.rotaExibicao = rotaExibicao;
        this.padraoRota = padraoRota;
        this.ordemPadrao = ordemPadrao;
    }

    public String getChave() {
        return chave;
    }

    public String getRotulo() {
        return rotulo;
    }

    public String getRotaExibicao() {
        return rotaExibicao;
    }

    public String getPadraoRota() {
        return padraoRota;
    }

    public int getOrdemPadrao() {
        return ordemPadrao;
    }

    public static Optional<PaginaMonitorada> fromPadraoRota(String padrao) {
        if (padrao == null || padrao.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(POR_PADRAO_ROTA.get(padrao));
    }

    public static Optional<PaginaMonitorada> fromUriFallback(String uriNormalizada) {
        if (uriNormalizada == null || uriNormalizada.isBlank()) {
            return Optional.empty();
        }
        PaginaMonitorada direta = POR_PADRAO_ROTA.get(uriNormalizada);
        if (direta != null) {
            return Optional.of(direta);
        }
        if (uriNormalizada.startsWith("/noticias/") && uriNormalizada.indexOf('/', "/noticias/".length()) < 0) {
            return Optional.of(LEITURA_NOTICIAS);
        }
        if (uriNormalizada.startsWith("/edicoes/")) {
            String[] segmentos = uriNormalizada.substring("/edicoes/".length()).split("/");
            if (segmentos.length == 2 && !segmentos[0].isBlank() && !segmentos[1].isBlank()) {
                return Optional.of(LEITURA_EDICOES);
            }
        }
        return Optional.empty();
    }
}
