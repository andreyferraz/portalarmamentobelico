package com.armamentobelico.portalarmamentobelico.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO;
import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO.ItemRankingAcessoDTO;
import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO.ItemRankingEdicaoDTO;
import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO.RankingEdicoesDTO;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.PeriodoAcesso;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository.ContagemEdicaoBruta;

@Service
public class AcessoPaginaService {

    public static final ZoneId ZONA_PORTAL = ZoneId.of("America/Sao_Paulo");

    private static final Locale LOCALE_PT_BR = Locale.forLanguageTag("pt-BR");

    private static final List<String> ASSINATURAS_BOT = List.of(
            "bot",
            "crawl",
            "spider",
            "slurp",
            "mediapartners",
            "facebookexternalhit",
            "whatsapp",
            "preview",
            "curl/",
            "wget/",
            "python-",
            "go-http-client",
            "java/",
            "apache-httpclient",
            "okhttp",
            "headless",
            "lighthouse",
            "pagespeed",
            "uptimerobot",
            "pingdom",
            "datadog",
            "statuscake");

    private final AcessoPaginaRepository acessoPaginaRepository;
    private final Clock clock;

    @Autowired
    public AcessoPaginaService(AcessoPaginaRepository acessoPaginaRepository) {
        this(acessoPaginaRepository, Clock.system(ZONA_PORTAL));
    }

    public AcessoPaginaService(AcessoPaginaRepository acessoPaginaRepository, Clock clock) {
        this.acessoPaginaRepository = acessoPaginaRepository;
        this.clock = clock;
    }

    public void registrarAcesso(PaginaMonitorada pagina) {
        if (pagina == null) {
            return;
        }
        Instant agora = Instant.now(clock);
        LocalDate hoje = LocalDate.now(clock.withZone(ZONA_PORTAL));
        acessoPaginaRepository.incrementarAcesso(hoje, pagina, agora);
    }

    public void registrarAcessoEdicao(int numeroEdicao, IdiomaEdicao idioma) {
        if (numeroEdicao <= 0 || idioma == null) {
            return;
        }
        Instant agora = Instant.now(clock);
        LocalDate hoje = LocalDate.now(clock.withZone(ZONA_PORTAL));
        acessoPaginaRepository.incrementarAcessoEdicao(hoje, numeroEdicao, idioma, agora);
    }

    public boolean ehUserAgentBot(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return false;
        }
        String uaNormalizado = userAgent.toLowerCase(Locale.ROOT);
        for (String assinatura : ASSINATURAS_BOT) {
            if (uaNormalizado.contains(assinatura)) {
                return true;
            }
        }
        return false;
    }

    public PainelAcessosDTO consultarPainel(String codigoPeriodo) {
        PeriodoAcesso periodo = PeriodoAcesso.fromCodigoOuPadrao(codigoPeriodo);
        Map<String, Long> contagensPorChave = consultarContagensPorPeriodo(periodo);

        record ContagemBruta(PaginaMonitorada pagina, long quantidade) {}

        List<ContagemBruta> contagensOrdenadas = Arrays.stream(PaginaMonitorada.values())
                .map(pagina -> new ContagemBruta(pagina, contagensPorChave.getOrDefault(pagina.getChave(), 0L)))
                .sorted(Comparator.comparingLong(ContagemBruta::quantidade).reversed()
                        .thenComparingInt(item -> item.pagina().getOrdemPadrao()))
                .toList();

        long totalAcessos = 0L;
        long maxAcessos = 0L;
        int paginasComAcesso = 0;
        for (ContagemBruta item : contagensOrdenadas) {
            totalAcessos += item.quantidade();
            if (item.quantidade() > maxAcessos) {
                maxAcessos = item.quantidade();
            }
            if (item.quantidade() > 0L) {
                paginasComAcesso++;
            }
        }

        List<ItemRankingAcessoDTO> ranking = new ArrayList<>(contagensOrdenadas.size());
        for (int i = 0; i < contagensOrdenadas.size(); i++) {
            ContagemBruta item = contagensOrdenadas.get(i);
            double percentualTotal = totalAcessos > 0L ? (item.quantidade() * 100.0) / totalAcessos : 0.0;
            String percentualFormatado = String.format(LOCALE_PT_BR, "%.1f%%", percentualTotal);
            String larguraBarraSvg = calcularLarguraBarraSvg(item.quantidade(), maxAcessos);

            ranking.add(new ItemRankingAcessoDTO(
                    i + 1,
                    item.pagina(),
                    item.quantidade(),
                    percentualTotal,
                    percentualFormatado,
                    larguraBarraSvg));
        }

        ItemRankingAcessoDTO paginaLider = (totalAcessos > 0L && !ranking.isEmpty()) ? ranking.get(0) : null;
        RankingEdicoesDTO rankingEdicoes = montarRankingEdicoes(periodo);

        return new PainelAcessosDTO(
                periodo,
                List.of(PeriodoAcesso.values()),
                totalAcessos,
                paginasComAcesso,
                PaginaMonitorada.values().length,
                paginaLider,
                List.copyOf(ranking),
                rankingEdicoes);
    }

    private RankingEdicoesDTO montarRankingEdicoes(PeriodoAcesso periodo) {
        List<ContagemEdicaoBruta> contagens = consultarContagensEdicoesPorPeriodo(periodo);
        long totalAcessos = 0L;
        long maxAcessos = 0L;
        for (ContagemEdicaoBruta item : contagens) {
            totalAcessos += item.total();
            if (item.total() > maxAcessos) {
                maxAcessos = item.total();
            }
        }

        List<ItemRankingEdicaoDTO> rankingCompleto = new ArrayList<>(contagens.size());
        for (int i = 0; i < contagens.size(); i++) {
            ContagemEdicaoBruta item = contagens.get(i);
            double percentualTotal = totalAcessos > 0L ? (item.total() * 100.0) / totalAcessos : 0.0;
            String percentualFormatado = String.format(LOCALE_PT_BR, "%.1f%%", percentualTotal);
            String larguraBarraSvg = calcularLarguraBarraSvg(item.total(), maxAcessos);
            String urlPublica = resolverUrlPublicaEdicao(item);

            rankingCompleto.add(new ItemRankingEdicaoDTO(
                    i + 1,
                    item.numeroEdicao(),
                    formatarRotuloEdicao(item),
                    urlPublica,
                    urlPublica != null,
                    item.acessosPt(),
                    item.acessosEn(),
                    item.total(),
                    percentualTotal,
                    percentualFormatado,
                    larguraBarraSvg));
        }

        int corte = Math.min(PainelAcessosDTO.LIMITE_TOP_EDICOES, rankingCompleto.size());
        List<ItemRankingEdicaoDTO> topEdicoes = List.copyOf(rankingCompleto.subList(0, corte));
        List<ItemRankingEdicaoDTO> demaisEdicoes = corte < rankingCompleto.size()
                ? List.copyOf(rankingCompleto.subList(corte, rankingCompleto.size()))
                : List.of();
        ItemRankingEdicaoDTO edicaoLider = (totalAcessos > 0L && !rankingCompleto.isEmpty())
                ? rankingCompleto.get(0)
                : null;

        return new RankingEdicoesDTO(
                totalAcessos,
                rankingCompleto.size(),
                edicaoLider,
                topEdicoes,
                demaisEdicoes,
                List.copyOf(rankingCompleto));
    }

    private List<ContagemEdicaoBruta> consultarContagensEdicoesPorPeriodo(PeriodoAcesso periodo) {
        if (periodo.getDias() == null) {
            return acessoPaginaRepository.somarAcessosEdicoesTotais();
        }
        LocalDate hoje = LocalDate.now(clock.withZone(ZONA_PORTAL));
        LocalDate dataInicial = hoje.minusDays(periodo.getDias() - 1L);
        return acessoPaginaRepository.somarAcessosEdicoesPorIntervalo(dataInicial, hoje);
    }

    private String formatarRotuloEdicao(ContagemEdicaoBruta item) {
        String titulo = primeiroNaoVazio(item.tituloPt(), item.tituloEn());
        String prefixo = "Edição #" + item.numeroEdicao();
        if (titulo == null) {
            return prefixo;
        }
        Pattern padraoNumero = Pattern.compile("#0*" + item.numeroEdicao() + "\\b");
        if (padraoNumero.matcher(titulo).find()) {
            return titulo;
        }
        return prefixo + " — " + titulo;
    }

    private String resolverUrlPublicaEdicao(ContagemEdicaoBruta item) {
        if (item.publicadaPt()) {
            return "/edicoes/pt/" + item.numeroEdicao();
        }
        if (item.publicadaEn()) {
            return "/edicoes/en/" + item.numeroEdicao();
        }
        return null;
    }

    private String primeiroNaoVazio(String primeiro, String segundo) {
        if (primeiro != null && !primeiro.isBlank()) {
            return primeiro.trim();
        }
        if (segundo != null && !segundo.isBlank()) {
            return segundo.trim();
        }
        return null;
    }

    private Map<String, Long> consultarContagensPorPeriodo(PeriodoAcesso periodo) {
        if (periodo.getDias() == null) {
            return acessoPaginaRepository.somarAcessosTotais();
        }
        LocalDate hoje = LocalDate.now(clock.withZone(ZONA_PORTAL));
        LocalDate dataInicial = hoje.minusDays(periodo.getDias() - 1L);
        return acessoPaginaRepository.somarAcessosPorIntervalo(dataInicial, hoje);
    }

    private String calcularLarguraBarraSvg(long quantidade, long maxAcessos) {
        if (quantidade <= 0L || maxAcessos <= 0L) {
            return "0";
        }
        double proporcao = (quantidade * 100.0) / maxAcessos;
        return String.format(Locale.US, "%.2f", proporcao);
    }
}
