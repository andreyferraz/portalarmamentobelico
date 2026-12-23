package com.armamentobelico.portalarmamentobelico.controller;

import java.net.URI;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.armamentobelico.portalarmamentobelico.dto.BuscaEntrevistaEdicaoDTO;
import com.armamentobelico.portalarmamentobelico.dto.EdicaoCatalogoItemDTO;
import com.armamentobelico.portalarmamentobelico.dto.SeoMetadata;
import com.armamentobelico.portalarmamentobelico.service.ConfiguracaoPortalService;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;
import com.armamentobelico.portalarmamentobelico.service.NoticiaService;
import com.armamentobelico.portalarmamentobelico.utils.PublicJsonUtils;

@Controller
public class PublicPagesController {

    private static final int LIMITE_DESTAQUES_HOME = 4;
    private static final int LIMITE_SLIDE_HISTORIA = 6;
    private static final int ITENS_POR_PAGINA_ARQUIVO = 12;
    private static final LocalDate DATA_FUNDACAO_ZINE = LocalDate.of(2008, 6, 1);
    private static final ZoneId ZONA_PORTAL = ZoneId.of("America/Sao_Paulo");
    private static final Pattern MAGAZINE_YEAR_NUM_PATTERN = Pattern.compile("(\\d+)");

    public static int calcularAnosDeAtividade(LocalDate dataReferencia) {
        return Math.max(0, Period.between(DATA_FUNDACAO_ZINE, dataReferencia).getYears());
    }

    private final EdicaoService edicaoService;
    private final NoticiaService noticiaService;
    private final ConfiguracaoPortalService configuracaoPortalService;
    private final LogoHistoriaService logoHistoriaService;

    public PublicPagesController(
            EdicaoService edicaoService,
            NoticiaService noticiaService,
            ConfiguracaoPortalService configuracaoPortalService,
            LogoHistoriaService logoHistoriaService) {
        this.edicaoService = edicaoService;
        this.noticiaService = noticiaService;
        this.configuracaoPortalService = configuracaoPortalService;
        this.logoHistoriaService = logoHistoriaService;
    }

    @GetMapping("/index")
    public ResponseEntity<Void> redirecionarIndex() {
        return ResponseEntity.status(HttpStatus.MOVED_PERMANENTLY)
                .location(URI.create("/"))
                .build();
    }

    @GetMapping("/")
    public String index(HttpServletRequest request, Model model) {
        var urlsEdicaoAtual = edicaoService.resolverUrlsEdicaoAtualPorIdioma();
        var destaquesHome = edicaoService.listarDestaquesHomePorIdioma(LIMITE_DESTAQUES_HOME);
        boolean hasLoginParam = request != null
                && (request.getParameter("login") != null || request.getParameter("loginError") != null);
        String baseUrl = (String) model.getAttribute("siteBaseUrl");

        model.addAttribute("seo", SeoMetadata.forHome(baseUrl, hasLoginParam));
        model.addAttribute("bodyClass", "page-home");
        model.addAttribute("edicaoAtualUrlPt", urlsEdicaoAtual.get("pt"));
        model.addAttribute("edicaoAtualUrlEn", urlsEdicaoAtual.get("en"));
        model.addAttribute("destaquesHomePt", destaquesHome.getOrDefault("pt", List.of()));
        model.addAttribute("catalogPageDataJson",
                PublicJsonUtils.serializarCatalogoPorIdioma(destaquesHome));
        model.addAttribute("ultimasNoticias", noticiaService.listarUltimasPublicadasHome());
        model.addAttribute("videoDestaqueHome", configuracaoPortalService.resolverVideoDestaqueHome());
        return "index";
    }

    @GetMapping("/historia")
    public String historia(Model model) {
        LocalDate hoje = LocalDate.now(ZONA_PORTAL);
        int anos = calcularAnosDeAtividade(hoje);
        String baseUrl = (String) model.getAttribute("siteBaseUrl");

        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                "/historia",
                "História | Armamento Bélico Zine",
                "A trajetória do Armamento Bélico Zine desde 2008: " + anos
                        + " anos de resistência física no Death Metal, Black Metal e evolução das logos do fanzine.",
                SeoMetadata.ROBOTS_INDEX,
                "História"));
        model.addAttribute("bodyClass", "page-historia");
        model.addAttribute("anosDeAtividade", anos);
        model.addAttribute("anoAtual", hoje.getYear());
        model.addAttribute("ultimasEdicoes", edicaoService.listarUltimasPublicadas(LIMITE_SLIDE_HISTORIA));
        model.addAttribute("logosHistoria", logoHistoriaService.listarParaPaginaPublica());
        return "historia";
    }

    @GetMapping("/arquivo")
    public String arquivo(
            @RequestParam(required = false) String estoque,
            @RequestParam(required = false) String ano,
            @RequestParam(defaultValue = "1") int pagina,
            Model model) {
        var catalogoPorIdioma = edicaoService.listarCatalogoPublicoPorIdioma();
        List<EdicaoCatalogoItemDTO> catalogoPt = catalogoPorIdioma.getOrDefault("pt", List.of());
        EdicaoCatalogoItemDTO edicaoMaisRecentePt = catalogoPt.isEmpty() ? null : catalogoPt.get(0);
        long totalEsgotadasPt = catalogoPt.stream()
                .filter(item -> !item.inStock())
                .count();
        int anos = calcularAnosDeAtividade(LocalDate.now(ZONA_PORTAL));

        String estoqueNorm = normalizarFiltroEstoque(estoque);
        String anoNorm = normalizarFiltroAno(ano);
        List<EdicaoCatalogoItemDTO> filtrados = filtrarCatalogoArquivo(catalogoPt, estoqueNorm, anoNorm);

        int totalItens = filtrados.size();
        int totalPaginas = Math.max(1, (int) Math.ceil((double) totalItens / ITENS_POR_PAGINA_ARQUIVO));
        int paginaAtual = Math.min(Math.max(pagina, 1), totalPaginas);
        int startOffset = (paginaAtual - 1) * ITENS_POR_PAGINA_ARQUIVO;
        List<EdicaoCatalogoItemDTO> itensPagina = totalItens == 0
                ? List.of()
                : filtrados.subList(startOffset, Math.min(startOffset + ITENS_POR_PAGINA_ARQUIVO, totalItens));
        int inicioItem = totalItens == 0 ? 0 : startOffset + 1;
        int fimItem = totalItens == 0 ? 0 : startOffset + itensPagina.size();

        boolean temFiltro = !"all".equals(estoqueNorm) || !"all".equals(anoNorm);
        String canonicalPath = (!temFiltro && paginaAtual > 1) ? "/arquivo?pagina=" + paginaAtual : "/arquivo";
        String baseUrl = (String) model.getAttribute("siteBaseUrl");

        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                canonicalPath,
                "Edições e Loja | Armamento Bélico Zine",
                "Catálogo completo com " + anos + " anos de edições impressas do Armamento Bélico Zine. Consulte edições em estoque e arquivo histórico esgotado.",
                temFiltro ? SeoMetadata.ROBOTS_NOINDEX_FOLLOW : SeoMetadata.ROBOTS_INDEX,
                "Edições e loja"));
        model.addAttribute("bodyClass", "page-arquivo");
        model.addAttribute("anosDeAtividade", anos);
        model.addAttribute("edicaoMaisRecentePt", edicaoMaisRecentePt);
        model.addAttribute("totalEsgotadasPt", totalEsgotadasPt);
        model.addAttribute("arquivoItensPaginaPt", itensPagina);
        model.addAttribute("arquivoTotalItens", totalItens);
        model.addAttribute("arquivoTotalPaginas", totalPaginas);
        model.addAttribute("arquivoPaginaAtual", paginaAtual);
        model.addAttribute("arquivoInicioItem", inicioItem);
        model.addAttribute("arquivoFimItem", fimItem);
        model.addAttribute("arquivoPaginasTokens", construirTokensPaginacao(paginaAtual, totalPaginas));
        model.addAttribute("catalogPageDataJson",
                PublicJsonUtils.serializarCatalogoPorIdioma(catalogoPorIdioma));
        return "arquivo";
    }

    @GetMapping("/noticias")
    public String noticias(
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "1") int pagina,
            Model model) {
        var feed = noticiaService.listarFeedPublico(tag, busca, pagina);
        boolean temFiltros = feed.temFiltrosAtivos();
        String canonicalPath = (!temFiltros && feed.paginaAtual() > 1)
                ? "/noticias?pagina=" + feed.paginaAtual()
                : "/noticias";
        String baseUrl = (String) model.getAttribute("siteBaseUrl");

        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                canonicalPath,
                "Notícias | Armamento Bélico Zine",
                "Últimas manifestações do underground: resenhas, comunicados de selos, lançamentos físicos e notícias do Armamento Bélico Zine.",
                temFiltros ? SeoMetadata.ROBOTS_NOINDEX_FOLLOW : SeoMetadata.ROBOTS_INDEX,
                "Notícias"));
        model.addAttribute("bodyClass", "page-noticias");
        model.addAttribute("feed", feed);
        return "noticias";
    }

    @GetMapping("/assinatura")
    public String assinatura(Model model) {
        String baseUrl = (String) model.getAttribute("siteBaseUrl");
        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                "/assinatura",
                "Assinatura | Armamento Bélico Zine",
                "Assine o Armamento Bélico Zine por 12 meses e receba 4 edições físicas impressas pelos Correios com brindes inclusos.",
                SeoMetadata.ROBOTS_INDEX,
                "Assinatura"));
        model.addAttribute("bodyClass", "page-assinatura");
        return "assinatura";
    }

    @GetMapping("/privacidade")
    public String privacidade(Model model) {
        String baseUrl = (String) model.getAttribute("siteBaseUrl");
        model.addAttribute("seo", SeoMetadata.forPage(
                baseUrl,
                "/privacidade",
                "Privacidade e Cookies | Armamento Bélico Zine",
                "Manifesto de privacidade do Armamento Bélico Zine: zero rastreadores de terceiros, uso mínimo de localStorage e respeito ao leitor.",
                SeoMetadata.ROBOTS_INDEX,
                "Privacidade e Cookies"));
        model.addAttribute("bodyClass", "page-privacidade");
        return "privacidade";
    }

    @GetMapping("/api/entrevistas/buscar")
    @ResponseBody
    public ResponseEntity<List<BuscaEntrevistaEdicaoDTO>> buscarEntrevistas(
            @RequestParam(name = "q", defaultValue = "") String q) {
        return ResponseEntity.ok()
                .header("X-Robots-Tag", "noindex")
                .body(edicaoService.buscarEdicoesPorBandaEntrevistada(q));
    }

    private static String normalizarFiltroEstoque(String estoque) {
        if (estoque == null) {
            return "all";
        }
        String norm = estoque.trim().toLowerCase(Locale.ROOT);
        return ("instock".equals(norm) || "soldout".equals(norm)) ? norm : "all";
    }

    private static String normalizarFiltroAno(String ano) {
        if (ano == null || ano.trim().isEmpty()) {
            return "all";
        }
        return ano.trim();
    }

    private static List<EdicaoCatalogoItemDTO> filtrarCatalogoArquivo(
            List<EdicaoCatalogoItemDTO> itens,
            String estoque,
            String ano) {
        return itens.stream()
                .filter(item -> switch (estoque) {
                    case "instock" -> item.inStock();
                    case "soldout" -> !item.inStock();
                    default -> true;
                })
                .filter(item -> "all".equals(ano) || ano.equals(extrairChaveAnoRevista(item.magazineYear())))
                .toList();
    }

    private static String extrairChaveAnoRevista(String magazineYear) {
        if (magazineYear == null || magazineYear.trim().isEmpty()) {
            return "";
        }
        String trimmed = magazineYear.trim();
        Matcher m = MAGAZINE_YEAR_NUM_PATTERN.matcher(trimmed);
        if (m.find()) {
            return String.valueOf(Integer.parseInt(m.group(1)));
        }
        return "raw:" + trimmed.toLowerCase(Locale.ROOT);
    }

    private static List<String> construirTokensPaginacao(int currentPage, int totalPages) {
        List<String> tokens = new ArrayList<>();
        if (totalPages <= 7) {
            for (int i = 1; i <= totalPages; i++) {
                tokens.add(String.valueOf(i));
            }
            return tokens;
        }
        tokens.add("1");
        if (currentPage <= 3) {
            tokens.add("2");
            tokens.add("3");
            tokens.add("4");
            tokens.add("ellipsis");
            tokens.add(String.valueOf(totalPages));
        } else if (currentPage >= totalPages - 2) {
            tokens.add("ellipsis");
            tokens.add(String.valueOf(totalPages - 3));
            tokens.add(String.valueOf(totalPages - 2));
            tokens.add(String.valueOf(totalPages - 1));
            tokens.add(String.valueOf(totalPages));
        } else {
            tokens.add("ellipsis");
            tokens.add(String.valueOf(currentPage - 1));
            tokens.add(String.valueOf(currentPage));
            tokens.add(String.valueOf(currentPage + 1));
            tokens.add("ellipsis");
            tokens.add(String.valueOf(totalPages));
        }
        return tokens;
    }

}
