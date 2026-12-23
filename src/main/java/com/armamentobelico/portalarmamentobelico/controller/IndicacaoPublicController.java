package com.armamentobelico.portalarmamentobelico.controller;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.armamentobelico.portalarmamentobelico.dto.IndicacaoPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.dto.IndicacaoPublicFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.dto.VerificacaoBandaResponseDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.ConflitoIndicacaoBandaException;
import com.armamentobelico.portalarmamentobelico.model.IndicacaoBanda;
import com.armamentobelico.portalarmamentobelico.service.IndicacaoBandaService;

@Controller
public class IndicacaoPublicController {

    private final IndicacaoBandaService indicacaoService;

    public IndicacaoPublicController(IndicacaoBandaService indicacaoService) {
        this.indicacaoService = indicacaoService;
    }

    @GetMapping("/indique")
    public String paginaIndique(
            @RequestParam(name = "banda", required = false) String banda,
            @RequestParam(name = "enviado", required = false) String enviado,
            Model model) {
        popularModeloPagina(model, banda != null || enviado != null);
        if (!model.containsAttribute("indicacaoForm")) {
            IndicacaoPublicFormDTO form = new IndicacaoPublicFormDTO();
            if (banda != null) {
                String limpa = banda.trim();
                if (!limpa.isEmpty()) {
                    form.setBandName(limpa.length() > 120 ? limpa.substring(0, 120) : limpa);
                }
            }
            model.addAttribute("indicacaoForm", form);
        }
        return "indique";
    }

    @PostMapping("/indique")
    public String submeterIndicacao(
            @ModelAttribute("indicacaoForm") IndicacaoPublicFormDTO form,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {
        // Honeypot anti-bot: descarta silenciosamente sem tocar no banco
        if (form.getWebsite() != null && !form.getWebsite().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "indicacaoSucesso",
                    "☠ Indicação recebida! Ela passará pela avaliação da curadoria antes de aparecer na lista pública.");
            return "redirect:/indique?enviado=true#indicar-banda";
        }

        try {
            indicacaoService.verificarERegistrarLimiteIp(request.getRemoteAddr());
            IndicacaoBanda salva = indicacaoService.cadastrarPublico(form);
            redirectAttributes.addFlashAttribute(
                    "indicacaoSucesso",
                    "☠ Indicação recebida! A horda \"" + salva.getNomeBanda() + "\" (" + salva.getPais()
                            + ") foi registrada e passará pela avaliação da curadoria antes de aparecer na lista pública.");
            return "redirect:/indique?enviado=true#indicar-banda";
        } catch (ConflitoIndicacaoBandaException ex) {
            popularModeloPagina(model, true);
            model.addAttribute("indicacaoForm", form);
            model.addAttribute("verificacaoConflito", ex.getVerificacao());
            model.addAttribute("indicacaoErro", ex.getMessage());
            return "indique";
        } catch (IllegalArgumentException ex) {
            popularModeloPagina(model, true);
            model.addAttribute("indicacaoForm", form);
            model.addAttribute("indicacaoErro", ex.getMessage());
            return "indique";
        }
    }

    @GetMapping("/api/indicacoes/verificar")
    @ResponseBody
    public ResponseEntity<VerificacaoBandaResponseDTO> verificarBanda(
            @RequestParam(defaultValue = "") String nome,
            @RequestParam(defaultValue = "") String pais) {
        return ResponseEntity.ok()
                .header("X-Robots-Tag", "noindex")
                .body(indicacaoService.verificarBanda(nome, pais));
    }

    private void popularModeloPagina(Model model, boolean noindex) {
        String baseUrl = (String) model.getAttribute("siteBaseUrl");
        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                "/indique",
                "Indique uma Horda | Armamento Bélico Zine",
                "Indique bandas de Death Metal, Black Metal, Grindcore e Doom com material físico lançado para entrevista no Armamento Bélico Zine.",
                noindex ? SeoMetadata.ROBOTS_NOINDEX_FOLLOW : SeoMetadata.ROBOTS_INDEX,
                "Indique uma Horda"));
        List<IndicacaoPublicCardDTO> indicacoesPublicas = indicacaoService.listarPublicas();
        model.addAttribute("bodyClass", "page-indique");
        model.addAttribute("indicacoesPublicas", indicacoesPublicas);
        model.addAttribute("totalIndicacoesPublicas", indicacoesPublicas.size());
    }
}
