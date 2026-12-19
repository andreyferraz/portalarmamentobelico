package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.armamentobelico.portalarmamentobelico.service.AliadoService;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;
import com.armamentobelico.portalarmamentobelico.service.EventoService;
import com.armamentobelico.portalarmamentobelico.service.IndicacaoBandaService;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;
import com.armamentobelico.portalarmamentobelico.service.NoticiaService;

@ControllerAdvice(assignableTypes = {
        AdminPagesController.class,
        AdminEdicaoController.class,
        AdminNoticiaController.class,
        AdminEventoController.class,
        AdminIndicacaoController.class,
        AdminAliadoController.class,
        AdminLogoHistoriaController.class,
        AdminConfiguracaoController.class
})
public class AdminNavigationModelAdvice {

    private final EdicaoService edicaoService;
    private final NoticiaService noticiaService;
    private final EventoService eventoService;
    private final IndicacaoBandaService indicacaoBandaService;
    private final AliadoService aliadoService;
    private final LogoHistoriaService logoHistoriaService;

    public AdminNavigationModelAdvice(
            EdicaoService edicaoService,
            NoticiaService noticiaService,
            EventoService eventoService,
            IndicacaoBandaService indicacaoBandaService,
            AliadoService aliadoService,
            LogoHistoriaService logoHistoriaService) {
        this.edicaoService = edicaoService;
        this.noticiaService = noticiaService;
        this.eventoService = eventoService;
        this.indicacaoBandaService = indicacaoBandaService;
        this.aliadoService = aliadoService;
        this.logoHistoriaService = logoHistoriaService;
    }

    @ModelAttribute("totalEdicoes")
    public long totalEdicoes() {
        return edicaoService.contarResumoAdmin().total();
    }

    @ModelAttribute("totalNoticias")
    public long totalNoticias() {
        return noticiaService.contarResumoAdmin().total();
    }

    @ModelAttribute("totalAliados")
    public long totalAliados() {
        return aliadoService.contarResumoAdmin().total();
    }

    @ModelAttribute("totalLogosHistoria")
    public long totalLogosHistoria() {
        return logoHistoriaService.contarResumoAdmin().total();
    }

    @ModelAttribute("eventosPendentes")
    public long eventosPendentes() {
        return eventoService.contarResumoAdmin().pendentes();
    }

    @ModelAttribute("indicacoesPendentes")
    public long indicacoesPendentes() {
        return indicacaoBandaService.contarResumoAdmin().pendentes();
    }
}
