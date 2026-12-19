package com.armamentobelico.portalarmamentobelico.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.armamentobelico.portalarmamentobelico.dto.ConfiguracaoHomeFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.VideoDestaqueHomeDTO;
import com.armamentobelico.portalarmamentobelico.service.ConfiguracaoPortalService;

@Controller
@RequestMapping("/admin/configuracoes")
public class AdminConfiguracaoController {

    private final ConfiguracaoPortalService configuracaoPortalService;

    public AdminConfiguracaoController(ConfiguracaoPortalService configuracaoPortalService) {
        this.configuracaoPortalService = configuracaoPortalService;
    }

    @GetMapping({ "", "/" })
    public String index(Model model) {
        model.addAttribute("configForm", configuracaoPortalService.carregarFormularioHome());
        model.addAttribute("videoAtivo", configuracaoPortalService.resolverVideoDestaqueHome());
        return "admin/configuracoes/form";
    }

    @PostMapping("/youtube-home")
    public String salvarYoutubeHome(
            @ModelAttribute("configForm") ConfiguracaoHomeFormDTO form,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            VideoDestaqueHomeDTO salvo = configuracaoPortalService.salvarVideoDestaqueHome(form);
            String mensagem = salvo.origem() == VideoDestaqueHomeDTO.Origem.MANUAL
                    ? "Vídeo em destaque da home salvo com sucesso!"
                    : "Configuração manual removida. A home voltou a usar o fallback automático ("
                            + salvo.origem().getRotulo() + ").";
            redirectAttributes.addFlashAttribute("mensagemSucesso", mensagem);
            return "redirect:/admin/configuracoes";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("mensagemErro", ex.getMessage());
            model.addAttribute("configForm", form);
            model.addAttribute("videoAtivo", configuracaoPortalService.resolverVideoDestaqueHome());
            return "admin/configuracoes/form";
        }
    }
}
