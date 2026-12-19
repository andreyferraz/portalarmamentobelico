package com.armamentobelico.portalarmamentobelico.dto;

public record VideoDestaqueHomeDTO(
        String videoId,
        String url,
        String titulo,
        String legendaExibicao,
        Origem origem) {

    public enum Origem {
        MANUAL("Manual"),
        ULTIMA_EDICAO("Última edição publicada"),
        PADRAO("Padrão");

        private final String rotulo;

        Origem(String rotulo) {
            this.rotulo = rotulo;
        }

        public String getRotulo() {
            return rotulo;
        }
    }
}
