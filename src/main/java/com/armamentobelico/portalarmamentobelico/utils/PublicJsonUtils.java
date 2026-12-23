package com.armamentobelico.portalarmamentobelico.utils;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.armamentobelico.portalarmamentobelico.config.LojaProperties;
import com.armamentobelico.portalarmamentobelico.dto.EdicaoCatalogoItemDTO;
import com.armamentobelico.portalarmamentobelico.dto.EventoPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.model.Edicao;
import com.armamentobelico.portalarmamentobelico.model.EdicaoFoto;
import com.armamentobelico.portalarmamentobelico.model.IdiomaEdicao;
import com.armamentobelico.portalarmamentobelico.model.Noticia;
import com.armamentobelico.portalarmamentobelico.model.NoticiaTag;
import com.armamentobelico.portalarmamentobelico.model.StatusEstoque;

public final class PublicJsonUtils {

    private PublicJsonUtils() {
    }

    public static String jsonStringOrNull(String value) {
        return value == null ? "null" : jsonString(value);
    }

    public static String jsonString(String value) {
        if (value == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(value.length() + 2);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public static String jsonNumber(BigDecimal value) {
        return value != null ? value.toPlainString() : "0";
    }

    public static String serializarLojaConfig(LojaProperties props) {
        StringBuilder sb = new StringBuilder(256);
        sb.append('{');
        sb.append("\"shipping\":{");
        sb.append("\"R$\":{")
                .append("\"baseFee\":").append(jsonNumber(props.getFrete().getBrl().getBase())).append(',')
                .append("\"additionalFee\":").append(jsonNumber(props.getFrete().getBrl().getAdicional()))
                .append("},");
        sb.append("\"€\":{")
                .append("\"baseFee\":").append(jsonNumber(props.getFrete().getEur().getBase())).append(',')
                .append("\"additionalFee\":").append(jsonNumber(props.getFrete().getEur().getAdicional()))
                .append('}');
        sb.append("},");
        sb.append("\"whatsappNumber\":").append(jsonString(props.getWhatsapp().getNumero())).append(',');
        sb.append("\"paypal\":{")
                .append("\"email\":").append(jsonString(props.getPaypal().getEmail())).append(',')
                .append("\"feePercent\":").append(jsonNumber(props.getPaypal().getTaxaPercentual())).append(',')
                .append("\"fixedFeeEur\":").append(jsonNumber(props.getPaypal().getTaxaFixaEur()))
                .append('}');
        sb.append('}');
        return sb.toString();
    }

    public static String serializarCatalogoPorIdioma(Map<String, List<EdicaoCatalogoItemDTO>> catalogo) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"pt\":");
        appendListaCatalogo(sb, catalogo.getOrDefault("pt", List.of()));
        sb.append(",\"en\":");
        appendListaCatalogo(sb, catalogo.getOrDefault("en", List.of()));
        sb.append('}');
        return sb.toString();
    }

    private static void appendListaCatalogo(StringBuilder sb, List<EdicaoCatalogoItemDTO> itens) {
        sb.append('[');
        for (int i = 0; i < itens.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            EdicaoCatalogoItemDTO item = itens.get(i);
            sb.append('{');
            sb.append("\"id\":").append(jsonString(item.id().toString())).append(',');
            sb.append("\"editionNumber\":").append(item.editionNumber()).append(',');
            sb.append("\"editionLang\":").append(jsonString(item.editionLang())).append(',');
            sb.append("\"detailUrl\":").append(jsonString(item.detailUrl())).append(',');
            sb.append("\"title\":").append(jsonString(item.title())).append(',');
            sb.append("\"subtitle\":").append(jsonStringOrNull(item.subtitle())).append(',');
            sb.append("\"price\":").append(jsonNumber(item.price())).append(',');
            sb.append("\"currency\":").append(jsonString(item.currency())).append(',');
            sb.append("\"cover\":").append(jsonString(item.cover())).append(',');
            sb.append("\"date\":").append(jsonString(item.date())).append(',');
            sb.append("\"magazineYear\":").append(jsonStringOrNull(item.magazineYear())).append(',');
            sb.append("\"bands\":").append(jsonString(item.bands())).append(',');
            sb.append("\"inStock\":").append(item.inStock()).append(',');
            sb.append("\"stockStatus\":").append(jsonString(item.stockStatus())).append(',');
            sb.append("\"pages\":").append(item.pages() != null ? item.pages() : 0);
            sb.append('}');
        }
        sb.append(']');
    }

    public static String buildOrganizationJsonLd(String baseUrl) {
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"Organization\",");
        sb.append("\"name\":").append(jsonString(SeoMetadata.SITE_NAME)).append(',');
        sb.append("\"url\":").append(jsonString(base + "/")).append(',');
        sb.append("\"logo\":").append(jsonString(SeoMetadata.absoluteUrl(base, "/assets/logo-armamento-belico.webp"))).append(',');
        sb.append("\"foundingDate\":\"2008\",");
        sb.append("\"email\":\"armamento.belico.zine@gmail.com\",");
        sb.append("\"sameAs\":[")
                .append(jsonString("https://www.youtube.com/@armamentobelicozine")).append(',')
                .append(jsonString("https://www.instagram.com/revistadeathmetal/")).append(',')
                .append(jsonString("https://www.facebook.com/zinedeathmetal")).append(',')
                .append(jsonString("https://nascemosmortos.bandcamp.com/"))
                .append("]}");
        return sb.toString();
    }

    public static String buildWebSiteJsonLd(String baseUrl) {
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"WebSite\",");
        sb.append("\"name\":").append(jsonString(SeoMetadata.SITE_NAME)).append(',');
        sb.append("\"url\":").append(jsonString(base + "/")).append(',');
        sb.append("\"inLanguage\":\"pt-BR\"}");
        return sb.toString();
    }

    public static String buildBreadcrumbJsonLd(String baseUrl, List<SeoMetadata.BreadcrumbItem> itens) {
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        StringBuilder sb = new StringBuilder(384);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"BreadcrumbList\",\"itemListElement\":[");
        for (int i = 0; i < itens.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            SeoMetadata.BreadcrumbItem item = itens.get(i);
            sb.append("{\"@type\":\"ListItem\",\"position\":").append(i + 1).append(',');
            sb.append("\"name\":").append(jsonString(item.name())).append(',');
            sb.append("\"item\":").append(jsonString(SeoMetadata.absoluteUrl(base, item.path()))).append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    public static String buildEdicaoProductJsonLd(String baseUrl, Edicao edicao, List<EdicaoFoto> fotos) {
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        String url = SeoMetadata.absoluteUrl(base, edicao.getUrlPublica());
        boolean isPt = edicao.getIdioma() == IdiomaEdicao.PT;
        String sku = "ABZ-" + edicao.getIdioma().name() + "-" + edicao.getNumeroEdicao();
        String availability = switch (edicao.getStatusEstoque() != null ? edicao.getStatusEstoque() : StatusEstoque.AVAILABLE) {
            case AVAILABLE -> "https://schema.org/InStock";
            case LOW -> "https://schema.org/LimitedAvailability";
            case SOLDOUT -> "https://schema.org/OutOfStock";
        };
        String currency = edicao.getMoeda() != null
                ? edicao.getMoeda().name()
                : (isPt ? "BRL" : "EUR");

        List<String> images = new ArrayList<>();
        if (edicao.getCapaPath() != null && !edicao.getCapaPath().isBlank()) {
            images.add(SeoMetadata.absoluteUrl(base, "/uploads/" + edicao.getCapaPath()));
        }
        if (fotos != null) {
            for (EdicaoFoto foto : fotos) {
                if (foto.getArquivoPath() != null && !foto.getArquivoPath().isBlank()) {
                    images.add(SeoMetadata.absoluteUrl(base, "/uploads/" + foto.getArquivoPath()));
                }
            }
        }
        if (images.isEmpty()) {
            images.add(SeoMetadata.absoluteUrl(base, SeoMetadata.DEFAULT_OG_IMAGE_PATH));
        }

        StringBuilder sb = new StringBuilder(640);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"Product\",");
        sb.append("\"name\":").append(jsonString(edicao.getTitulo())).append(',');
        sb.append("\"description\":").append(jsonString(SeoMetadata.summarizeDescription(
                edicao.getDescricao(), edicao.getTitulo()))).append(',');
        sb.append("\"sku\":").append(jsonString(sku)).append(',');
        sb.append("\"inLanguage\":").append(jsonString(isPt ? "pt-BR" : "en")).append(',');
        sb.append("\"brand\":{\"@type\":\"Brand\",\"name\":").append(jsonString(SeoMetadata.SITE_NAME)).append("},");
        sb.append("\"image\":[");
        for (int i = 0; i < images.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(jsonString(images.get(i)));
        }
        sb.append("],");
        sb.append("\"offers\":{\"@type\":\"Offer\",");
        sb.append("\"url\":").append(jsonString(url)).append(',');
        sb.append("\"priceCurrency\":").append(jsonString(currency)).append(',');
        sb.append("\"price\":").append(jsonString(jsonNumber(edicao.getPreco()))).append(',');
        sb.append("\"availability\":").append(jsonString(availability)).append(',');
        sb.append("\"itemCondition\":\"https://schema.org/NewCondition\"}}");
        return sb.toString();
    }

    public static String buildNoticiaArticleJsonLd(String baseUrl, Noticia noticia, List<NoticiaTag> tags) {
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        String url = SeoMetadata.absoluteUrl(base, noticia.getUrlPublica());
        String image = noticia.getImagemDestaquePath() != null && !noticia.getImagemDestaquePath().isBlank()
                ? SeoMetadata.absoluteUrl(base, "/uploads/" + noticia.getImagemDestaquePath())
                : SeoMetadata.absoluteUrl(base, SeoMetadata.DEFAULT_OG_IMAGE_PATH);
        String datePublished = noticia.getDataPublicacao() != null ? noticia.getDataPublicacao().toString() : "";
        String dateModified = noticia.getAtualizadoEm() != null
                ? DateTimeFormatter.ISO_INSTANT.format(noticia.getAtualizadoEm().atOffset(ZoneOffset.UTC))
                : datePublished;
        String autor = noticia.getAutor() != null && !noticia.getAutor().isBlank()
                ? noticia.getAutor()
                : "Editoria Armamento Bélico";
        String authorType = autor.toLowerCase(java.util.Locale.ROOT).contains("armamento") ? "Organization" : "Person";

        StringBuilder sb = new StringBuilder(640);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"NewsArticle\",");
        sb.append("\"headline\":").append(jsonString(noticia.getTituloPt())).append(',');
        sb.append("\"description\":").append(jsonString(SeoMetadata.summarizeDescription(
                noticia.getResumoPt(), SeoMetadata.DEFAULT_DESCRIPTION))).append(',');
        sb.append("\"image\":[").append(jsonString(image)).append("],");
        if (!datePublished.isEmpty()) {
            sb.append("\"datePublished\":").append(jsonString(datePublished)).append(',');
        }
        if (!dateModified.isEmpty()) {
            sb.append("\"dateModified\":").append(jsonString(dateModified)).append(',');
        }
        sb.append("\"inLanguage\":\"pt-BR\",");
        if (noticia.getCategoriaPt() != null && !noticia.getCategoriaPt().isBlank()) {
            sb.append("\"articleSection\":").append(jsonString(noticia.getCategoriaPt())).append(',');
        }
        if (tags != null && !tags.isEmpty()) {
            String keywords = tags.stream()
                    .map(NoticiaTag::getNome)
                    .filter(n -> n != null && !n.isBlank())
                    .collect(java.util.stream.Collectors.joining(", "));
            if (!keywords.isEmpty()) {
                sb.append("\"keywords\":").append(jsonString(keywords)).append(',');
            }
        }
        sb.append("\"author\":{\"@type\":").append(jsonString(authorType)).append(",\"name\":")
                .append(jsonString(autor)).append("},");
        sb.append("\"publisher\":{\"@type\":\"Organization\",\"name\":")
                .append(jsonString(SeoMetadata.SITE_NAME))
                .append(",\"url\":").append(jsonString(base + "/"))
                .append(",\"logo\":{\"@type\":\"ImageObject\",\"url\":")
                .append(jsonString(SeoMetadata.absoluteUrl(base, "/assets/logo-armamento-belico.webp")))
                .append("}},");
        sb.append("\"mainEntityOfPage\":{\"@type\":\"WebPage\",\"@id\":").append(jsonString(url)).append("}}");
        return sb.toString();
    }

    public static String buildEventosJsonLd(String baseUrl, List<EventoPublicCardDTO> eventos) {
        if (eventos == null || eventos.isEmpty()) {
            return null;
        }
        List<EventoPublicCardDTO> futuros = eventos.stream()
                .filter(ev -> !ev.passado())
                .toList();
        if (futuros.isEmpty()) {
            return null;
        }
        String base = SeoMetadata.normalizeBaseUrl(baseUrl);
        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"@context\":\"https://schema.org\",\"@type\":\"ItemList\",\"itemListElement\":[");
        for (int i = 0; i < futuros.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            EventoPublicCardDTO ev = futuros.get(i);
            String startDate = ev.dataEvento() != null
                    ? (ev.horario() != null && !ev.horario().isBlank()
                            ? ev.dataEvento() + "T" + ev.horario() + ":00-03:00"
                            : ev.dataEvento().toString())
                    : "";
            sb.append("{\"@type\":\"ListItem\",\"position\":").append(i + 1).append(",\"item\":{");
            sb.append("\"@type\":\"MusicEvent\",");
            sb.append("\"name\":").append(jsonString(ev.titulo())).append(',');
            if (!startDate.isEmpty()) {
                sb.append("\"startDate\":").append(jsonString(startDate)).append(',');
            }
            if (ev.flyerUrl() != null && !ev.flyerUrl().isBlank()) {
                sb.append("\"image\":").append(jsonString(SeoMetadata.absoluteUrl(base, ev.flyerUrl()))).append(',');
            }
            sb.append("\"eventStatus\":\"https://schema.org/EventScheduled\",");
            sb.append("\"eventAttendanceMode\":\"https://schema.org/OfflineEventAttendanceMode\",");
            sb.append("\"location\":{\"@type\":\"Place\",\"name\":")
                    .append(jsonString(ev.cidade() + " / " + ev.estado()))
                    .append(",\"address\":{\"@type\":\"PostalAddress\",\"addressLocality\":")
                    .append(jsonString(ev.cidade()))
                    .append(",\"addressRegion\":").append(jsonString(ev.estado()))
                    .append(",\"addressCountry\":\"BR\"}}}}");
        }
        sb.append("]}");
        return sb.toString();
    }
}
