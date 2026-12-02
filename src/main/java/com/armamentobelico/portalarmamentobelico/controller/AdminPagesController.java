package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.armamentobelico.portalarmamentobelico.service.AcessoPaginaService;
import com.armamentobelico.portalarmamentobelico.service.AliadoService;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;
import com.armamentobelico.portalarmamentobelico.service.EventoService;
import com.armamentobelico.portalarmamentobelico.service.IndicacaoBandaService;
import com.armamentobelico.portalarmamentobelico.service.NoticiaService;

@Controller
@RequestMapping("/admin")
public class AdminPagesController {

    private final EdicaoService edicaoService;
    private final NoticiaService noticiaService;
    private final EventoService eventoService;
    private final IndicacaoBandaService indicacaoBandaService;
    private final AliadoService aliadoService;
    private final AcessoPaginaService acessoPaginaService;

    public AdminPagesController(
            EdicaoService edicaoService,
            NoticiaService noticiaService,
            EventoService eventoService,
            IndicacaoBandaService indicacaoBandaService,
            AliadoService aliadoService,
            AcessoPaginaService acessoPaginaService) {
        this.edicaoService = edicaoService;
        this.noticiaService = noticiaService;
        this.eventoService = eventoService;
        this.indicacaoBandaService = indicacaoBandaService;
        this.aliadoService = aliadoService;
        this.acessoPaginaService = acessoPaginaService;
    }

    @GetMapping({ "", "/" })
    public String index(
            @RequestParam(name = "periodo", defaultValue = "30d") String periodo,
            Model model) {
        EdicaoService.ResumoAdminEdicoes resumoEdicoes = edicaoService.contarResumoAdmin();
        NoticiaService.ResumoAdminNoticias resumoNoticias = noticiaService.contarResumoAdmin();
        EventoService.ResumoAdminEventos resumoEventos = eventoService.contarResumoAdmin();
        IndicacaoBandaService.ResumoAdminIndicacoes resumoIndicacoes = indicacaoBandaService.contarResumoAdmin();
        AliadoService.ResumoAdminAliados resumoAliados = aliadoService.contarResumoAdmin();
        model.addAttribute("resumoEdicoes", resumoEdicoes);
        model.addAttribute("totalEdicoesPublicadas", resumoEdicoes.totalPublicadas());
        model.addAttribute("resumoNoticias", resumoNoticias);
        model.addAttribute("totalNoticiasPublicadas", resumoNoticias.totalPublicadas());
        model.addAttribute("resumoEventos", resumoEventos);
        model.addAttribute("resumoIndicacoes", resumoIndicacoes);
        model.addAttribute("resumoAliados", resumoAliados);
        model.addAttribute("painelAcessos", acessoPaginaService.consultarPainel(periodo));
        return "admin/index";
    }
}
