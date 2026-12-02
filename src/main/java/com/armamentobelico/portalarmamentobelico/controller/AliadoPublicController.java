package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.armamentobelico.portalarmamentobelico.service.AliadoService;

@Controller
public class AliadoPublicController {

    private final AliadoService aliadoService;

    public AliadoPublicController(AliadoService aliadoService) {
        this.aliadoService = aliadoService;
    }

    @GetMapping("/aliados")
    public String aliados(Model model) {
        model.addAttribute("aliados", aliadoService.listarParaPaginaPublica());
        return "aliados";
    }
}
