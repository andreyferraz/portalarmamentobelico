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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO;
import com.armamentobelico.portalarmamentobelico.dto.PainelAcessosDTO.ItemRankingAcessoDTO;
import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.model.PeriodoAcesso;
import com.armamentobelico.portalarmamentobelico.repository.AcessoPaginaRepository;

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

        return new PainelAcessosDTO(
                periodo,
                List.of(PeriodoAcesso.values()),
                totalAcessos,
                paginasComAcesso,
                PaginaMonitorada.values().length,
                paginaLider,
                List.copyOf(ranking));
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
