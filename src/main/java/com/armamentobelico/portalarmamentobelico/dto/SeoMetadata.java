package com.armamentobelico.portalarmamentobelico.dto;

import java.util.ArrayList;
import java.util.List;

import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.EdicaoEntrevista;
import com.armamentobelico.portalarmamentobelico.model.EdicaoFoto;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.Noticia;
import com.armamentobelico.portalarmamentobelico.model.NoticiaTag;
import com.armamentobelico.portalarmamentobelico.utils.PublicJsonUtils;

public record SeoMetadata(
        String lang,
        String title,
        String description,
        String canonicalUrl,
        String robots,
        String ogType,
        String ogLocale,
        String ogLocaleAlternate,
        String ogImage,
        String ogImageAlt,
        String twitterCard,
        List<AlternateLink> alternateLinks,
        List<String> jsonLdScripts) {

    public static final String DEFAULT_BASE_URL = "https://www.armamentobelicozine.com";
    public static final String SITE_NAME = "Armamento Bélico Zine";
    public static final String DEFAULT_OG_IMAGE_PATH = "/assets/og-default.webp";
    public static final String DEFAULT_DESCRIPTION = "Fanzine impresso e independente de Death Metal, Black Metal, Grindcore e Doom. Desde 2008 registrando o verdadeiro underground mundial.";
    public static final String ROBOTS_INDEX = "index, follow";
    public static final String ROBOTS_NOINDEX_FOLLOW = "noindex, follow";
    public static final String ROBOTS_NOINDEX_NOFOLLOW = "noindex, nofollow";

    public record AlternateLink(String hreflang, String href) {
    }

    public record BreadcrumbItem(String name, String path) {
    }

    public static String normalizeBaseUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_BASE_URL;
        }
        String trimmed = raw.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (!(trimmed.startsWith("https://") || trimmed.startsWith("http://"))) {
            return DEFAULT_BASE_URL;
        }
        return trimmed;
    }

    public static String absoluteUrl(String baseUrl, String path) {
        String base = normalizeBaseUrl(baseUrl);
        if (path == null || path.isBlank()) {
            return base + "/";
        }
        String trimmed = path.trim();
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed;
        }
        if (!trimmed.startsWith("/")) {
            trimmed = "/" + trimmed;
        }
        return base + trimmed;
    }

    public static String summarizeDescription(String raw, String fallback) {
        String source = (raw == null || raw.isBlank()) ? fallback : raw;
        if (source == null || source.isBlank()) {
            return DEFAULT_DESCRIPTION;
        }
        String clean = source.replaceAll("<[^>]*>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (clean.isEmpty()) {
            return fallback != null && !fallback.isBlank() ? fallback : DEFAULT_DESCRIPTION;
        }
        if (clean.length() <= 160) {
            return clean;
        }
        int cut = clean.lastIndexOf(' ', 157);
        if (cut < 100) {
            cut = 157;
        }
        return clean.substring(0, cut).replaceAll("[\\s.,;:-]+$", "") + "…";
    }

    public static SeoMetadata forHome(String baseUrl, boolean noindex) {
        String base = normalizeBaseUrl(baseUrl);
        String title = "Armamento Bélico Zine | Fanzine Impresso de Metal Extremo";
        String description = "Fanzine físico e impresso mais ativo do underground brasileiro desde 2008. Edições limitadas de Death Metal, Black Metal, Grindcore e Doom.";
        List<String> jsonLd = List.of(
                PublicJsonUtils.buildOrganizationJsonLd(base),
                PublicJsonUtils.buildWebSiteJsonLd(base));
        return new SeoMetadata(
                "pt-BR",
                title,
                description,
                base + "/",
                noindex ? ROBOTS_NOINDEX_FOLLOW : ROBOTS_INDEX,
                "website",
                "pt_BR",
                null,
                absoluteUrl(base, DEFAULT_OG_IMAGE_PATH),
                SITE_NAME,
                "summary_large_image",
                List.of(),
                jsonLd);
    }

    public static SeoMetadata forPage(
            String baseUrl,
            String path,
            String title,
            String description,
            String robots,
            String breadcrumbLabel) {
        String base = normalizeBaseUrl(baseUrl);
        String canonical = absoluteUrl(base, path);
        List<String> jsonLd = new ArrayList<>();
        jsonLd.add(PublicJsonUtils.buildOrganizationJsonLd(base));
        if (breadcrumbLabel != null && !breadcrumbLabel.isBlank()) {
            String crumbPath = path.contains("?") ? path.substring(0, path.indexOf('?')) : path;
            jsonLd.add(PublicJsonUtils.buildBreadcrumbJsonLd(base, List.of(
                    new BreadcrumbItem("Início", "/"),
                    new BreadcrumbItem(breadcrumbLabel, crumbPath))));
        }
        return new SeoMetadata(
                "pt-BR",
                title,
                summarizeDescription(description, DEFAULT_DESCRIPTION),
                canonical,
                robots != null ? robots : ROBOTS_INDEX,
                "website",
                "pt_BR",
                null,
                absoluteUrl(base, DEFAULT_OG_IMAGE_PATH),
                SITE_NAME,
                "summary_large_image",
                List.of(),
                List.copyOf(jsonLd));
    }

    public static SeoMetadata forEdicao(
            String baseUrl,
            Edicao edicao,
            List<EdicaoFoto> fotos,
            List<EdicaoEntrevista> entrevistas,
            String versaoAlternativaUrl) {
        String base = normalizeBaseUrl(baseUrl);
        boolean isPt = edicao.getIdioma() == IdiomaEdicao.PT;
        String lang = isPt ? "pt-BR" : "en";
        String title = edicao.getTitulo().toUpperCase() + " | " + SITE_NAME;

        StringBuilder descBuilder = new StringBuilder();
        if (edicao.getSubtitulo() != null && !edicao.getSubtitulo().isBlank()) {
            descBuilder.append(edicao.getSubtitulo().trim()).append(". ");
        }
        if (edicao.getDescricao() != null && !edicao.getDescricao().isBlank()) {
            descBuilder.append(edicao.getDescricao().trim());
        }
        if (entrevistas != null && !entrevistas.isEmpty() && descBuilder.length() < 110) {
            List<String> bandas = entrevistas.stream()
                    .map(EdicaoEntrevista::getBanda)
                    .filter(b -> b != null && !b.isBlank())
                    .limit(4)
                    .toList();
            if (!bandas.isEmpty()) {
                descBuilder.append(isPt ? " Entrevistas: " : " Interviews: ")
                        .append(String.join(", ", bandas))
                        .append('.');
            }
        }
        String fallbackDesc = isPt
                ? edicao.getTitulo() + " — Edição impressa do Armamento Bélico Zine (" + edicao.getPaginas() + " páginas)."
                : edicao.getTitulo() + " — Printed issue of Armamento Bélico Zine (" + edicao.getPaginas() + " pages).";

        String canonical = absoluteUrl(base, edicao.getUrlPublica());
        String ogImage = edicao.getCapaPath() != null && !edicao.getCapaPath().isBlank()
                ? absoluteUrl(base, "/uploads/" + edicao.getCapaPath())
                : absoluteUrl(base, DEFAULT_OG_IMAGE_PATH);

        List<AlternateLink> alternates = new ArrayList<>();
        String ogLocaleAlternate = null;
        if (versaoAlternativaUrl != null && !versaoAlternativaUrl.isBlank()) {
            String altAbsolute = absoluteUrl(base, versaoAlternativaUrl);
            String ptUrl = isPt ? canonical : altAbsolute;
            String enUrl = isPt ? altAbsolute : canonical;
            alternates.add(new AlternateLink("pt-BR", ptUrl));
            alternates.add(new AlternateLink("en", enUrl));
            alternates.add(new AlternateLink("x-default", ptUrl));
            ogLocaleAlternate = isPt ? "en_US" : "pt_BR";
        }

        List<String> jsonLd = List.of(
                PublicJsonUtils.buildOrganizationJsonLd(base),
                PublicJsonUtils.buildEdicaoProductJsonLd(base, edicao, fotos),
                PublicJsonUtils.buildBreadcrumbJsonLd(base, List.of(
                        new BreadcrumbItem(isPt ? "Início" : "Home", "/"),
                        new BreadcrumbItem(isPt ? "Edições e loja" : "Issues & Store", "/arquivo"),
                        new BreadcrumbItem(edicao.getTitulo(), edicao.getUrlPublica()))));

        return new SeoMetadata(
                lang,
                title,
                summarizeDescription(descBuilder.toString(), fallbackDesc),
                canonical,
                ROBOTS_INDEX,
                "product",
                isPt ? "pt_BR" : "en_US",
                ogLocaleAlternate,
                ogImage,
                (isPt ? "Capa oficial — " : "Official cover — ") + edicao.getTitulo(),
                "summary_large_image",
                List.copyOf(alternates),
                jsonLd);
    }

    public static SeoMetadata forNoticia(String baseUrl, Noticia noticia, List<NoticiaTag> tags) {
        String base = normalizeBaseUrl(baseUrl);
        String title = noticia.getTituloPt() + " | " + SITE_NAME;
        String canonical = absoluteUrl(base, noticia.getUrlPublica());
        String ogImage = noticia.getImagemDestaquePath() != null && !noticia.getImagemDestaquePath().isBlank()
                ? absoluteUrl(base, "/uploads/" + noticia.getImagemDestaquePath())
                : absoluteUrl(base, DEFAULT_OG_IMAGE_PATH);

        List<String> jsonLd = List.of(
                PublicJsonUtils.buildOrganizationJsonLd(base),
                PublicJsonUtils.buildNoticiaArticleJsonLd(base, noticia, tags),
                PublicJsonUtils.buildBreadcrumbJsonLd(base, List.of(
                        new BreadcrumbItem("Início", "/"),
                        new BreadcrumbItem("Notícias", "/noticias"),
                        new BreadcrumbItem(noticia.getTituloPt(), noticia.getUrlPublica()))));

        return new SeoMetadata(
                "pt-BR",
                title,
                summarizeDescription(noticia.getResumoPt(), DEFAULT_DESCRIPTION),
                canonical,
                ROBOTS_INDEX,
                "article",
                "pt_BR",
                null,
                ogImage,
                noticia.getTituloPt(),
                "summary_large_image",
                List.of(),
                jsonLd);
    }

    public static SeoMetadata forEventos(
            String baseUrl,
            boolean filtrado,
            List<EventoPublicCardDTO> eventos) {
        String base = normalizeBaseUrl(baseUrl);
        String title = "Eventos de Metal Extremo | " + SITE_NAME;
        String description = "Agenda underground de shows, festivais e rituais de Death Metal, Black Metal, Grindcore e Doom no Brasil.";
        List<String> jsonLd = new ArrayList<>();
        jsonLd.add(PublicJsonUtils.buildOrganizationJsonLd(base));
        jsonLd.add(PublicJsonUtils.buildBreadcrumbJsonLd(base, List.of(
                new BreadcrumbItem("Início", "/"),
                new BreadcrumbItem("Eventos", "/eventos"))));
        String eventosSchema = PublicJsonUtils.buildEventosJsonLd(base, eventos);
        if (eventosSchema != null) {
            jsonLd.add(eventosSchema);
        }
        return new SeoMetadata(
                "pt-BR",
                title,
                description,
                base + "/eventos",
                filtrado ? ROBOTS_NOINDEX_FOLLOW : ROBOTS_INDEX,
                "website",
                "pt_BR",
                null,
                absoluteUrl(base, DEFAULT_OG_IMAGE_PATH),
                SITE_NAME,
                "summary_large_image",
                List.of(),
                List.copyOf(jsonLd));
    }

    public static SeoMetadata forError(int status, String errorTitle) {
        String title = (errorTitle != null && !errorTitle.isBlank() ? errorTitle : "Erro " + status)
                + " | " + SITE_NAME;
        return new SeoMetadata(
                "pt-BR",
                title,
                "Página de erro do " + SITE_NAME + ".",
                null,
                ROBOTS_NOINDEX_NOFOLLOW,
                "website",
                "pt_BR",
                null,
                null,
                null,
                null,
                List.of(),
                List.of());
    }
}
