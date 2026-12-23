package com.armamentobelico.portalarmamentobelico.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;

@ControllerAdvice(assignableTypes = {
        PublicPagesController.class,
        EdicaoPublicController.class,
        NoticiaPublicController.class,
        EventoPublicController.class,
        AliadoPublicController.class,
        IndicacaoPublicController.class
})
public class PublicSeoModelAdvice {

    private final String siteBaseUrl;

    public PublicSeoModelAdvice(
            @Value("${app.site.base-url:https://www.armamentobelicozine.com}") String siteBaseUrl) {
        this.siteBaseUrl = SeoMetadata.normalizeBaseUrl(siteBaseUrl);
    }

    @ModelAttribute("siteBaseUrl")
    public String siteBaseUrl() {
        return siteBaseUrl;
    }

    @ModelAttribute("seo")
    public SeoMetadata defaultSeo(HttpServletRequest request) {
        String path = request != null && request.getRequestURI() != null ? request.getRequestURI() : "/";
        return SeoMetadata.forPage(
                siteBaseUrl,
                path,
                SeoMetadata.SITE_NAME + " | Fanzine Impresso de Metal Extremo",
                SeoMetadata.DEFAULT_DESCRIPTION,
                SeoMetadata.ROBOTS_INDEX,
                null);
    }
}
