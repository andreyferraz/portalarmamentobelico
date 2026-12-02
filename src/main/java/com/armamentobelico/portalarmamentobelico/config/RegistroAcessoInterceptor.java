package com.armamentobelico.portalarmamentobelico.config;

import java.util.Locale;
import java.util.Optional;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import com.armamentobelico.portalarmamentobelico.model.PaginaMonitorada;
import com.armamentobelico.portalarmamentobelico.service.AcessoPaginaService;

@Component
public class RegistroAcessoInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RegistroAcessoInterceptor.class);

    private final AcessoPaginaService acessoPaginaService;

    public RegistroAcessoInterceptor(AcessoPaginaService acessoPaginaService) {
        this.acessoPaginaService = acessoPaginaService;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex) {
        if (request.getDispatcherType() != DispatcherType.REQUEST) {
            return;
        }
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return;
        }
        if (ex != null || response.getStatus() != HttpServletResponse.SC_OK) {
            return;
        }
        if (ehPrefetch(request)) {
            return;
        }

        Optional<PaginaMonitorada> paginaOpt = resolverPagina(request);
        if (paginaOpt.isEmpty()) {
            return;
        }

        PaginaMonitorada pagina = paginaOpt.get();
        if (pagina == PaginaMonitorada.INICIO && ehRedirecionamentoLogin(request)) {
            return;
        }
        if (ehUsuarioAutenticado()) {
            return;
        }
        if (acessoPaginaService.ehUserAgentBot(request.getHeader("User-Agent"))) {
            return;
        }

        try {
            acessoPaginaService.registrarAcesso(pagina);
        } catch (RuntimeException erro) {
            log.warn("Falha ao registrar acesso da página {}: {}", pagina.getChave(), erro.getMessage());
        }
    }

    private Optional<PaginaMonitorada> resolverPagina(HttpServletRequest request) {
        Object padraoAttr = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (padraoAttr != null) {
            return PaginaMonitorada.fromPadraoRota(padraoAttr.toString());
        }
        return PaginaMonitorada.fromUriFallback(normalizarUri(request));
    }

    private String normalizarUri(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return "";
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (uri.length() > 1 && uri.endsWith("/")) {
            uri = uri.substring(0, uri.length() - 1);
        }
        return uri;
    }

    private boolean ehPrefetch(HttpServletRequest request) {
        String secPurpose = request.getHeader("Sec-Purpose");
        if (secPurpose != null && secPurpose.toLowerCase(Locale.ROOT).contains("prefetch")) {
            return true;
        }
        String purpose = request.getHeader("Purpose");
        return purpose != null && purpose.toLowerCase(Locale.ROOT).contains("prefetch");
    }

    private boolean ehRedirecionamentoLogin(HttpServletRequest request) {
        return request.getParameter("login") != null || request.getParameter("loginError") != null;
    }

    private boolean ehUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken);
    }
}
