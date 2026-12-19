package com.armamentobelico.portalarmamentobelico.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaFormDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.FileUploadException;
import com.armamentobelico.portalarmamentobelico.exceptions.LogoHistoriaNaoEncontradaException;
import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;

@Controller
@RequestMapping("/admin/logos")
public class AdminLogoHistoriaController {

    private final LogoHistoriaService logoHistoriaService;

    public AdminLogoHistoriaController(LogoHistoriaService logoHistoriaService) {
        this.logoHistoriaService = logoHistoriaService;
    }

    @GetMapping({ "", "/" })
    public String listar(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "q", required = false) String q,
            Model model) {
        String statusNormalizado = (status == null || status.isBlank()) ? "todos" : status.trim().toLowerCase();
        String busca = q != null ? q.trim() : "";

        List<LogoHistoria> logos = logoHistoriaService.listarParaAdmin(statusNormalizado, busca);
        LogoHistoriaService.ResumoAdminLogos resumo = logoHistoriaService.contarResumoAdmin();

        model.addAttribute("logos", logos);
        model.addAttribute("resumoLogos", resumo);
        model.addAttribute("statusFiltro", statusNormalizado);
        model.addAttribute("busca", busca);
        return "admin/logos/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        LogoHistoriaFormDTO form = new LogoHistoriaFormDTO();
        form.setOrdemExibicao(0);
        form.setAtivo(Boolean.TRUE);
        form.setAtual(Boolean.FALSE);
        popularModeloFormulario(model, form, false);
        return "admin/logos/form";
    }

    @PostMapping
    public String criar(
            @ModelAttribute("logoForm") LogoHistoriaFormDTO form,
            @RequestParam(value = "imagem", required = false) MultipartFile imagem,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            LogoHistoria criada = logoHistoriaService.criar(form, imagem);
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Logo \"" + criada.getTituloPt() + "\" cadastrada com sucesso!");
            return "redirect:/admin/logos";
        } catch (IllegalArgumentException | FileUploadException ex) {
            model.addAttribute("mensagemErro", ex.getMessage());
            popularModeloFormulario(model, form, false);
            return "admin/logos/form";
        }
    }

    @GetMapping("/{id}/editar")
    public String editar(
            @PathVariable UUID id,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            LogoHistoriaFormDTO form = logoHistoriaService.carregarParaEdicao(id);
            popularModeloFormulario(model, form, true);
            return "admin/logos/form";
        } catch (LogoHistoriaNaoEncontradaException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/admin/logos";
        }
    }

    @PostMapping("/{id}")
    public String atualizar(
            @PathVariable UUID id,
            @ModelAttribute("logoForm") LogoHistoriaFormDTO form,
            @RequestParam(value = "imagem", required = false) MultipartFile imagem,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            LogoHistoria atualizada = logoHistoriaService.atualizar(id, form, imagem);
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Logo \"" + atualizada.getTituloPt() + "\" atualizada com sucesso!");
            return "redirect:/admin/logos";
        } catch (LogoHistoriaNaoEncontradaException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/admin/logos";
        } catch (IllegalArgumentException | FileUploadException ex) {
            form.setId(id);
            try {
                LogoHistoria atual = logoHistoriaService.buscarPorId(id);
                form.setImagemPathAtual(atual.getImagemPath());
            } catch (LogoHistoriaNaoEncontradaException ignored) {
                // Mantém o estado do formulário
            }
            model.addAttribute("mensagemErro", ex.getMessage());
            popularModeloFormulario(model, form, true);
            return "admin/logos/form";
        }
    }

    @PostMapping("/{id}/alternar-status")
    public String alternarStatus(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            LogoHistoria atualizada = logoHistoriaService.alternarStatus(id);
            String estado = Boolean.TRUE.equals(atualizada.getAtivo()) ? "ativada" : "desativada";
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Logo \"" + atualizada.getTituloPt() + "\" " + estado + " com sucesso.");
        } catch (LogoHistoriaNaoEncontradaException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/admin/logos";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            logoHistoriaService.excluir(id);
            redirectAttributes.addFlashAttribute("mensagemSucesso", "Logo excluída com sucesso.");
        } catch (LogoHistoriaNaoEncontradaException | FileUploadException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/admin/logos";
    }

    private void popularModeloFormulario(Model model, LogoHistoriaFormDTO form, boolean modoEdicao) {
        model.addAttribute("logoForm", form);
        model.addAttribute("modoEdicao", modoEdicao);
    }
}
