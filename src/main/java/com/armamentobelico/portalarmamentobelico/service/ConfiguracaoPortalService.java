package com.armamentobelico.portalarmamentobelico.service;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.armamentobelico.portalarmamentobelico.dto.ConfiguracaoHomeFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.VideoDestaqueHomeDTO;
import com.armamentobelico.portalarmamentobelico.dto.VideoDestaqueHomeDTO.Origem;
import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.repository.ConfiguracaoPortalRepository;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;

@Service
public class ConfiguracaoPortalService {

    public static final String CHAVE_HOME_YOUTUBE_URL = "home.youtube.url";
    public static final String CHAVE_HOME_YOUTUBE_LEGENDA = "home.youtube.legenda";

    public static final String YOUTUBE_ID_PADRAO = "5J1o1DHkekE";
    public static final String YOUTUBE_URL_PADRAO = "https://www.youtube.com/watch?v=" + YOUTUBE_ID_PADRAO;
    public static final String TITULO_PADRAO = "Armamento Bélico Zine #58";

    private static final int TAMANHO_MAXIMO_URL = 300;
    private static final int TAMANHO_MAXIMO_LEGENDA = 120;
    private static final Locale LOCALE_PT_BR = Locale.forLanguageTag("pt-BR");

    private final ConfiguracaoPortalRepository configuracaoPortalRepository;
    private final EdicaoRepository edicaoRepository;

    public ConfiguracaoPortalService(
            ConfiguracaoPortalRepository configuracaoPortalRepository,
            EdicaoRepository edicaoRepository) {
        this.configuracaoPortalRepository = configuracaoPortalRepository;
        this.edicaoRepository = edicaoRepository;
    }

    @Transactional(readOnly = true)
    public VideoDestaqueHomeDTO resolverVideoDestaqueHome() {
        Optional<String> urlManualOpt = configuracaoPortalRepository.buscarValor(CHAVE_HOME_YOUTUBE_URL)
                .map(ConfiguracaoPortalService::normalizarOpcional);

        if (urlManualOpt.isPresent()) {
            String urlManual = urlManualOpt.get();
            String videoIdManual = EdicaoService.extrairYoutubeVideoId(urlManual);
            if (videoIdManual != null) {
                String legendaManual = configuracaoPortalRepository.buscarValor(CHAVE_HOME_YOUTUBE_LEGENDA)
                        .map(ConfiguracaoPortalService::normalizarOpcional)
                        .orElse(null);
                String titulo = legendaManual != null ? limparColchetes(legendaManual) : TITULO_PADRAO;
                return new VideoDestaqueHomeDTO(
                        videoIdManual,
                        urlManual,
                        titulo,
                        formatarLegenda(titulo),
                        Origem.MANUAL);
            }
        }

        Optional<Edicao> ultimaEdicaoOpt = edicaoRepository.findMaisRecentePublicadaComYoutube();
        if (ultimaEdicaoOpt.isPresent()) {
            Edicao edicao = ultimaEdicaoOpt.get();
            String videoIdEdicao = EdicaoService.extrairYoutubeVideoId(edicao.getYoutubeUrl());
            if (videoIdEdicao != null) {
                String tituloEdicao = normalizarOpcional(edicao.getTitulo());
                String titulo = tituloEdicao != null ? limparColchetes(tituloEdicao) : TITULO_PADRAO;
                return new VideoDestaqueHomeDTO(
                        videoIdEdicao,
                        edicao.getYoutubeUrl().trim(),
                        titulo,
                        formatarLegenda(titulo),
                        Origem.ULTIMA_EDICAO);
            }
        }

        return new VideoDestaqueHomeDTO(
                YOUTUBE_ID_PADRAO,
                YOUTUBE_URL_PADRAO,
                TITULO_PADRAO,
                formatarLegenda(TITULO_PADRAO),
                Origem.PADRAO);
    }

    @Transactional(readOnly = true)
    public ConfiguracaoHomeFormDTO carregarFormularioHome() {
        ConfiguracaoHomeFormDTO form = new ConfiguracaoHomeFormDTO();
        form.setYoutubeVideoUrl(configuracaoPortalRepository.buscarValor(CHAVE_HOME_YOUTUBE_URL)
                .map(ConfiguracaoPortalService::normalizarOpcional)
                .orElse(null));
        form.setYoutubeVideoLegenda(configuracaoPortalRepository.buscarValor(CHAVE_HOME_YOUTUBE_LEGENDA)
                .map(ConfiguracaoPortalService::normalizarOpcional)
                .orElse(null));
        return form;
    }

    @Transactional
    public VideoDestaqueHomeDTO salvarVideoDestaqueHome(ConfiguracaoHomeFormDTO form) {
        String url = form != null ? normalizarOpcional(form.getYoutubeVideoUrl()) : null;
        String legenda = form != null ? normalizarOpcional(form.getYoutubeVideoLegenda()) : null;

        if (url != null && url.length() > TAMANHO_MAXIMO_URL) {
            throw new IllegalArgumentException(
                    "URL do YouTube deve ter no máximo " + TAMANHO_MAXIMO_URL + " caracteres.");
        }
        if (legenda != null && legenda.length() > TAMANHO_MAXIMO_LEGENDA) {
            throw new IllegalArgumentException(
                    "Legenda deve ter no máximo " + TAMANHO_MAXIMO_LEGENDA + " caracteres.");
        }
        if (url == null && legenda != null) {
            throw new IllegalArgumentException(
                    "Informe a URL do YouTube para definir uma legenda personalizada, ou limpe ambos os campos.");
        }
        if (url != null && EdicaoService.extrairYoutubeVideoId(url) == null) {
            throw new IllegalArgumentException("URL do YouTube inválida. Informe um link válido de vídeo.");
        }

        Instant agora = Instant.now();
        if (url == null) {
            configuracaoPortalRepository.remover(CHAVE_HOME_YOUTUBE_URL);
            configuracaoPortalRepository.remover(CHAVE_HOME_YOUTUBE_LEGENDA);
        } else {
            configuracaoPortalRepository.salvar(CHAVE_HOME_YOUTUBE_URL, url, agora);
            if (legenda == null) {
                configuracaoPortalRepository.remover(CHAVE_HOME_YOUTUBE_LEGENDA);
            } else {
                configuracaoPortalRepository.salvar(CHAVE_HOME_YOUTUBE_LEGENDA, legenda, agora);
            }
        }

        return resolverVideoDestaqueHome();
    }

    private static String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }

    private static String limparColchetes(String texto) {
        String resultado = texto.trim();
        if (resultado.startsWith("[") && resultado.endsWith("]") && resultado.length() > 2) {
            resultado = resultado.substring(1, resultado.length() - 1).trim();
        }
        return resultado.isEmpty() ? TITULO_PADRAO : resultado;
    }

    private static String formatarLegenda(String titulo) {
        return "[" + limparColchetes(titulo).toUpperCase(LOCALE_PT_BR) + "]";
    }
}
