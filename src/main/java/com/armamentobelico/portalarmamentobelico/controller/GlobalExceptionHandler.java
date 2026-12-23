package com.armamentobelico.portalarmamentobelico.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;

import jakarta.servlet.http.HttpServletResponse;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NoResourceFoundException.class)
    public String handleNotFound(NoResourceFoundException ex, Model model, HttpServletResponse response) {
        return renderError(model, response, HttpStatus.NOT_FOUND.value(),
                "Página não encontrada",
                "O endereço solicitado não existe ou foi removido.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex, Model model,
            HttpServletResponse response) {
        LOGGER.warn("Upload rejeitado por exceder o limite configurado: {}", ex.getMessage());
        return renderError(model, response, HttpStatus.CONTENT_TOO_LARGE.value(),
                "Arquivo muito grande",
                "O arquivo enviado excede o tamanho máximo permitido.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public String handleResponseStatusException(ResponseStatusException ex, Model model,
            HttpServletResponse response) {
        int statusCode = ex.getStatusCode().value();
        if (statusCode >= 500) {
            LOGGER.error("Erro HTTP {} em requisição", statusCode, ex);
        }
        return renderError(model, response, statusCode, tituloParaStatus(statusCode), mensagemParaStatus(statusCode));
    }

    @ExceptionHandler(Exception.class)
    public String handleUnexpectedException(Exception ex, Model model, HttpServletResponse response) {
        LOGGER.error("Erro interno inesperado", ex);
        return renderError(model, response, HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Erro interno",
                "Ocorreu um erro interno inesperado. Tente novamente mais tarde.");
    }

    private String renderError(Model model, HttpServletResponse response, int status, String title, String message) {
        response.setStatus(status);
        model.addAttribute("seo", SeoMetadata.forError(status, title));
        model.addAttribute("status", status);
        model.addAttribute("errorTitle", title);
        model.addAttribute("errorMessage", message);
        return "error";
    }

    private String tituloParaStatus(int status) {
        return switch (status) {
            case 400 -> "Requisição inválida";
            case 403 -> "Acesso negado";
            case 404 -> "Página não encontrada";
            case 413 -> "Arquivo muito grande";
            default -> status >= 500 ? "Erro interno" : "Erro na requisição";
        };
    }

    private String mensagemParaStatus(int status) {
        return switch (status) {
            case 400 -> "Não foi possível processar a requisição enviada.";
            case 403 -> "Você não tem permissão para acessar este recurso.";
            case 404 -> "O endereço solicitado não existe ou foi removido.";
            case 413 -> "O arquivo enviado excede o tamanho máximo permitido.";
            default -> status >= 500
                    ? "Ocorreu um erro interno inesperado. Tente novamente mais tarde."
                    : "Não foi possível concluir a sua solicitação.";
        };
    }
}
