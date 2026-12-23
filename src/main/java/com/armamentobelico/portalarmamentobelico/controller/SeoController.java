package com.armamentobelico.portalarmamentobelico.controller;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.Noticia;
import com.armamentobelico.portalarmamentobelico.repository.EdicaoRepository;
import com.armamentobelico.portalarmamentobelico.repository.NoticiaRepository;

@RestController
public class SeoController {

    private static final CacheControl CACHE_SEO = CacheControl.maxAge(Duration.ofHours(1)).cachePublic();
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;

    private final EdicaoRepository edicaoRepository;
    private final NoticiaRepository noticiaRepository;
    private final String siteBaseUrl;
    private final boolean eventosEnabled;

    public SeoController(
            EdicaoRepository edicaoRepository,
            NoticiaRepository noticiaRepository,
            @Value("${app.site.base-url:https://www.armamentobelicozine.com}") String siteBaseUrl,
            @Value("${app.features.eventos-enabled:false}") boolean eventosEnabled) {
        this.edicaoRepository = edicaoRepository;
        this.noticiaRepository = noticiaRepository;
        this.siteBaseUrl = SeoMetadata.normalizeBaseUrl(siteBaseUrl);
        this.eventosEnabled = eventosEnabled;
    }

    @GetMapping(value = "/robots.txt", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> robotsTxt() {
        String body = """
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /admin/
                Disallow: /api/
                Disallow: /login
                Disallow: /logout

                Sitemap: %s/sitemap.xml
                """.formatted(siteBaseUrl);
        return ResponseEntity.ok()
                .cacheControl(CACHE_SEO)
                .contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                .body(body);
    }

    @GetMapping(value = "/sitemap.xml", produces = "application/xml;charset=UTF-8")
    public ResponseEntity<String> sitemapXml() {
        List<Edicao> edicoes = edicaoRepository.findByPublicadoTrueOrderByNumeroEdicaoDesc();
        List<Noticia> noticias = noticiaRepository.findByPublicadoTrueOrderByDataPublicacaoDescCriadoEmDesc();

        Map<Integer, Map<IdiomaEdicao, Edicao>> edicoesPorNumero = new LinkedHashMap<>();
        for (Edicao edicao : edicoes) {
            edicoesPorNumero
                    .computeIfAbsent(edicao.getNumeroEdicao(), ignored -> new LinkedHashMap<>())
                    .put(edicao.getIdioma(), edicao);
        }

        StringBuilder xml = new StringBuilder(2048);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\" ")
                .append("xmlns:xhtml=\"http://www.w3.org/1999/xhtml\">\n");

        List<String> rotasEstaticas = new ArrayList<>(List.of(
                "/",
                "/historia",
                "/arquivo",
                "/noticias",
                "/indique",
                "/aliados",
                "/assinatura",
                "/privacidade"));
        if (eventosEnabled) {
            rotasEstaticas.add("/eventos");
        }
        for (String rota : rotasEstaticas) {
            appendUrlEntry(xml, SeoMetadata.absoluteUrl(siteBaseUrl, rota), null, List.of());
        }

        for (Edicao edicao : edicoes) {
            String loc = SeoMetadata.absoluteUrl(siteBaseUrl, edicao.getUrlPublica());
            String lastmod = formatInstantDate(edicao.getAtualizadoEm() != null ? edicao.getAtualizadoEm() : edicao.getCriadoEm());
            Map<IdiomaEdicao, Edicao> grupo = edicoesPorNumero.get(edicao.getNumeroEdicao());
            List<SeoMetadata.AlternateLink> alternates = List.of();
            if (grupo != null && grupo.containsKey(IdiomaEdicao.PT) && grupo.containsKey(IdiomaEdicao.EN)) {
                String ptUrl = SeoMetadata.absoluteUrl(siteBaseUrl, grupo.get(IdiomaEdicao.PT).getUrlPublica());
                String enUrl = SeoMetadata.absoluteUrl(siteBaseUrl, grupo.get(IdiomaEdicao.EN).getUrlPublica());
                alternates = List.of(
                        new SeoMetadata.AlternateLink("pt-BR", ptUrl),
                        new SeoMetadata.AlternateLink("en", enUrl),
                        new SeoMetadata.AlternateLink("x-default", ptUrl));
            }
            appendUrlEntry(xml, loc, lastmod, alternates);
        }

        for (Noticia noticia : noticias) {
            String loc = SeoMetadata.absoluteUrl(siteBaseUrl, noticia.getUrlPublica());
            String lastmod = resolveNoticiaLastmod(noticia);
            appendUrlEntry(xml, loc, lastmod, List.of());
        }

        xml.append("</urlset>\n");

        return ResponseEntity.ok()
                .cacheControl(CACHE_SEO)
                .contentType(MediaType.parseMediaType("application/xml;charset=UTF-8"))
                .body(xml.toString());
    }

    private void appendUrlEntry(
            StringBuilder xml,
            String loc,
            String lastmod,
            List<SeoMetadata.AlternateLink> alternates) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(loc)).append("</loc>\n");
        if (lastmod != null && !lastmod.isBlank()) {
            xml.append("    <lastmod>").append(escapeXml(lastmod)).append("</lastmod>\n");
        }
        for (SeoMetadata.AlternateLink alt : alternates) {
            xml.append("    <xhtml:link rel=\"alternate\" hreflang=\"")
                    .append(escapeXml(alt.hreflang()))
                    .append("\" href=\"")
                    .append(escapeXml(alt.href()))
                    .append("\"/>\n");
        }
        xml.append("  </url>\n");
    }

    private String resolveNoticiaLastmod(Noticia noticia) {
        LocalDate dataPub = noticia.getDataPublicacao();
        LocalDate dataAtualizacao = noticia.getAtualizadoEm() != null
                ? noticia.getAtualizadoEm().atZone(ZoneOffset.UTC).toLocalDate()
                : null;
        if (dataAtualizacao != null && dataPub != null) {
            return ISO_DATE.format(dataAtualizacao.isAfter(dataPub) ? dataAtualizacao : dataPub);
        }
        if (dataAtualizacao != null) {
            return ISO_DATE.format(dataAtualizacao);
        }
        return dataPub != null ? ISO_DATE.format(dataPub) : null;
    }

    private String formatInstantDate(Instant instant) {
        if (instant == null) {
            return null;
        }
        return ISO_DATE.format(instant.atZone(ZoneOffset.UTC).toLocalDate());
    }

    private static String escapeXml(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&apos;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
