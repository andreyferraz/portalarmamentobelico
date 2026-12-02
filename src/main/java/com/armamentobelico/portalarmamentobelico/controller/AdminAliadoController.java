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

import com.armamentobelico.portalarmamentobelico.dto.AliadoFormDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.AliadoNaoEncontradoException;
import com.armamentobelico.portalarmamentobelico.exceptions.FileUploadException;
import com.armamentobelico.portalarmamentobelico.model.Aliado;
import com.armamentobelico.portalarmamentobelico.service.AliadoService;

@Controller
@RequestMapping("/admin/aliados")
public class AdminAliadoController {

    private final AliadoService aliadoService;

    public AdminAliadoController(AliadoService aliadoService) {
        this.aliadoService = aliadoService;
    }

    @GetMapping({ "", "/" })
    public String listar(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "q", required = false) String q,
            Model model) {
        String statusNormalizado = (status == null || status.isBlank()) ? "todos" : status.trim().toLowerCase();
        String busca = q != null ? q.trim() : "";

        List<Aliado> aliados = aliadoService.listarParaAdmin(statusNormalizado, busca);
        AliadoService.ResumoAdminAliados resumo = aliadoService.contarResumoAdmin();

        model.addAttribute("aliados", aliados);
        model.addAttribute("resumoAliados", resumo);
        model.addAttribute("statusFiltro", statusNormalizado);
        model.addAttribute("busca", busca);
        return "admin/aliados/lista";
    }

    @GetMapping("/novo")
    public String novo(Model model) {
        AliadoFormDTO form = new AliadoFormDTO();
        form.setOrdemExibicao(0);
        form.setAtivo(Boolean.TRUE);
        popularModeloFormulario(model, form, false);
        return "admin/aliados/form";
    }

    @PostMapping
    public String criar(
            @ModelAttribute("aliadoForm") AliadoFormDTO form,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Aliado criado = aliadoService.criar(form, logo);
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Aliado \"" + criado.getNome() + "\" cadastrado com sucesso!");
            return "redirect:/admin/aliados";
        } catch (IllegalArgumentException | FileUploadException ex) {
            model.addAttribute("mensagemErro", ex.getMessage());
            popularModeloFormulario(model, form, false);
            return "admin/aliados/form";
        }
    }

    @GetMapping("/{id}/editar")
    public String editar(
            @PathVariable UUID id,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            AliadoFormDTO form = aliadoService.carregarParaEdicao(id);
            popularModeloFormulario(model, form, true);
            return "admin/aliados/form";
        } catch (AliadoNaoEncontradoException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/admin/aliados";
        }
    }

    @PostMapping("/{id}")
    public String atualizar(
            @PathVariable UUID id,
            @ModelAttribute("aliadoForm") AliadoFormDTO form,
            @RequestParam(value = "logo", required = false) MultipartFile logo,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Aliado atualizado = aliadoService.atualizar(id, form, logo);
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Aliado \"" + atualizado.getNome() + "\" atualizado com sucesso!");
            return "redirect:/admin/aliados";
        } catch (AliadoNaoEncontradoException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
            return "redirect:/admin/aliados";
        } catch (IllegalArgumentException | FileUploadException ex) {
            form.setId(id);
            try {
                Aliado atual = aliadoService.buscarPorId(id);
                form.setLogoPathAtual(atual.getLogoPath());
            } catch (AliadoNaoEncontradoException ignored) {
                // Mantém o estado do formulário
            }
            model.addAttribute("mensagemErro", ex.getMessage());
            popularModeloFormulario(model, form, true);
            return "admin/aliados/form";
        }
    }

    @PostMapping("/{id}/alternar-status")
    public String alternarStatus(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            Aliado atualizado = aliadoService.alternarStatus(id);
            String estado = Boolean.TRUE.equals(atualizado.getAtivo()) ? "ativado" : "desativado";
            redirectAttributes.addFlashAttribute(
                    "mensagemSucesso",
                    "Aliado \"" + atualizado.getNome() + "\" " + estado + " com sucesso.");
        } catch (AliadoNaoEncontradoException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/admin/aliados";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            aliadoService.excluir(id);
            redirectAttributes.addFlashAttribute("mensagemSucesso", "Aliado excluído com sucesso.");
        } catch (AliadoNaoEncontradoException | FileUploadException ex) {
            redirectAttributes.addFlashAttribute("mensagemErro", ex.getMessage());
        }
        return "redirect:/admin/aliados";
    }

    private void popularModeloFormulario(Model model, AliadoFormDTO form, boolean modoEdicao) {
        model.addAttribute("aliadoForm", form);
        model.addAttribute("modoEdicao", modoEdicao);
    }
}
