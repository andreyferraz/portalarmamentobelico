package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.service.AliadoService;

@Controller
public class AliadoPublicController {

    private final AliadoService aliadoService;

    public AliadoPublicController(AliadoService aliadoService) {
        this.aliadoService = aliadoService;
    }

    @GetMapping("/aliados")
    public String aliados(Model model) {
        String baseUrl = (String) model.getAttribute("siteBaseUrl");
        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                "/aliados",
                "Aliados | Armamento Bélico Zine",
                "Selos, gravadoras, distros e fanzines irmãos que apoiam o formato físico e o verdadeiro underground do Metal Extremo.",
                SeoMetadata.ROBOTS_INDEX,
                "Aliados"));
        model.addAttribute("bodyClass", "page-aliados");
        model.addAttribute("aliados", aliadoService.listarParaPaginaPublica());
        return "aliados";
    }
}
