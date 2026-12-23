package com.armamentobelico.portalarmamentobelico.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.armamentobelico.portalarmamentobelico.dto.EventoPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.dto.EventoPublicFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.exceptions.FileUploadException;
import com.armamentobelico.portalarmamentobelico.model.EstadoBrasil;
import com.armamentobelico.portalarmamentobelico.model.Evento;
import com.armamentobelico.portalarmamentobelico.service.EventoService;

@Controller
public class EventoPublicController {

    private final EventoService eventoService;
    private final boolean eventosEnabled;

    public EventoPublicController(
            EventoService eventoService,
            @Value("${app.features.eventos-enabled:false}") boolean eventosEnabled) {
        this.eventoService = eventoService;
        this.eventosEnabled = eventosEnabled;
    }

    @GetMapping("/eventos")
    public String listarEventos(
            @RequestParam(defaultValue = "all") String estado,
            @RequestParam(defaultValue = "all") String status,
            Model model) {
        validarEventosHabilitados();
        String estadoSelecionado = eventoService.normalizarFiltroEstadoPublico(estado);
        String statusSelecionado = eventoService.normalizarFiltroTemporalPublico(status);
        List<EventoPublicCardDTO> eventos = eventoService.listarAprovadosPublico(estadoSelecionado, statusSelecionado);

        boolean filtrado = !"all".equals(estadoSelecionado) || !"all".equals(statusSelecionado);
        String baseUrl = (String) model.getAttribute("siteBaseUrl");
        model.addAttribute("seo", SeoMetadata.forEventos(baseUrl, filtrado, eventos));
        model.addAttribute("bodyClass", "page-eventos");
        model.addAttribute("eventos", eventos);
        model.addAttribute("estados", EstadoBrasil.values());
        model.addAttribute("estadoSelecionado", estadoSelecionado);
        model.addAttribute("statusSelecionado", statusSelecionado);
        model.addAttribute("totalEventos", eventos.size());
        model.addAttribute("hojeIso", eventoService.hojePortal().toString());
        if (!model.containsAttribute("eventoForm")) {
            model.addAttribute("eventoForm", new EventoPublicFormDTO());
        }
        return "eventos";
    }

    @PostMapping("/eventos")
    public String submeterEvento(
            @ModelAttribute("eventoForm") EventoPublicFormDTO form,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        validarEventosHabilitados();
        // Honeypot anti-bot: descarta silenciosamente sem tocar em disco ou banco
        if (form.getWebsite() != null && !form.getWebsite().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "eventoSucesso",
                    "☠ Evento enviado com sucesso! Ele está aguardando análise e aprovação manual do editor antes de ser publicado na agenda.");
            return "redirect:/eventos#cadastrar-evento";
        }

        try {
            eventoService.verificarERegistrarLimiteIp(request.getRemoteAddr());
            Evento salvo = eventoService.submeterEventoPublico(form);
            redirectAttributes.addFlashAttribute(
                    "eventoSucesso",
                    "☠ Evento \"" + salvo.getTitulo() + "\" (" + salvo.getCidade() + "/" + salvo.getEstado().name()
                            + ") enviado com sucesso! Ele está aguardando análise e aprovação manual do editor antes de ser publicado na agenda.");
        } catch (IllegalArgumentException | FileUploadException ex) {
            form.setFlyer(null);
            redirectAttributes.addFlashAttribute("eventoErro", ex.getMessage());
            redirectAttributes.addFlashAttribute("eventoForm", form);
        }
        return "redirect:/eventos#cadastrar-evento";
    }

    private void validarEventosHabilitados() {
        if (!eventosEnabled) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
