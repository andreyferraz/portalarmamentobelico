package com.armamentobelico.portalarmamentobelico.controller;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.armamentobelico.portalarmamentobelico.dto.BuscaEntrevistaEdicaoDTO;
import com.armamentobelico.portalarmamentobelico.dto.EdicaoCatalogoItemDTO;
import com.armamentobelico.portalarmamentobelico.service.ConfiguracaoPortalService;
import com.armamentobelico.portalarmamentobelico.service.EdicaoService;
import com.armamentobelico.portalarmamentobelico.service.LogoHistoriaService;
import com.armamentobelico.portalarmamentobelico.service.NoticiaService;
import com.armamentobelico.portalarmamentobelico.utils.PublicJsonUtils;

@Controller
public class PublicPagesController {

    private static final int LIMITE_DESTAQUES_HOME = 4;
    private static final int LIMITE_SLIDE_HISTORIA = 6;
    private static final LocalDate DATA_FUNDACAO_ZINE = LocalDate.of(2008, 6, 1);
    private static final ZoneId ZONA_PORTAL = ZoneId.of("America/Sao_Paulo");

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

    @GetMapping("/")
    public String index(Model model) {
        var urlsEdicaoAtual = edicaoService.resolverUrlsEdicaoAtualPorIdioma();
        model.addAttribute("bodyClass", "page-home");
        model.addAttribute("edicaoAtualUrlPt", urlsEdicaoAtual.get("pt"));
        model.addAttribute("edicaoAtualUrlEn", urlsEdicaoAtual.get("en"));
        model.addAttribute("catalogPageDataJson",
                PublicJsonUtils.serializarCatalogoPorIdioma(
                        edicaoService.listarDestaquesHomePorIdioma(LIMITE_DESTAQUES_HOME)));
        model.addAttribute("ultimasNoticias", noticiaService.listarUltimasPublicadasHome());
        model.addAttribute("videoDestaqueHome", configuracaoPortalService.resolverVideoDestaqueHome());
        return "index";
    }

    @GetMapping("/historia")
    public String historia(Model model) {
        LocalDate hoje = LocalDate.now(ZONA_PORTAL);
        model.addAttribute("bodyClass", "page-historia");
        model.addAttribute("anosDeAtividade", calcularAnosDeAtividade(hoje));
        model.addAttribute("anoAtual", hoje.getYear());
        model.addAttribute("ultimasEdicoes", edicaoService.listarUltimasPublicadas(LIMITE_SLIDE_HISTORIA));
        model.addAttribute("logosHistoria", logoHistoriaService.listarParaPaginaPublica());
        return "historia";
    }

    @GetMapping("/arquivo")
    public String arquivo(Model model) {
        var catalogoPorIdioma = edicaoService.listarCatalogoPublicoPorIdioma();
        List<EdicaoCatalogoItemDTO> catalogoPt = catalogoPorIdioma.getOrDefault("pt", List.of());
        EdicaoCatalogoItemDTO edicaoMaisRecentePt = catalogoPt.isEmpty() ? null : catalogoPt.get(0);
        long totalEsgotadasPt = catalogoPt.stream()
                .filter(item -> !item.inStock())
                .count();

        model.addAttribute("bodyClass", "page-arquivo");
        model.addAttribute("anosDeAtividade", calcularAnosDeAtividade(LocalDate.now(ZONA_PORTAL)));
        model.addAttribute("edicaoMaisRecentePt", edicaoMaisRecentePt);
        model.addAttribute("totalEsgotadasPt", totalEsgotadasPt);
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
        model.addAttribute("bodyClass", "page-noticias");
        model.addAttribute("feed", noticiaService.listarFeedPublico(tag, busca, pagina));
        return "noticias";
    }

    @GetMapping("/assinatura")
    public String assinatura() {
        return "assinatura";
    }

    @GetMapping("/privacidade")
    public String privacidade() {
        return "privacidade";
    }

    @GetMapping("/api/entrevistas/buscar")
    @ResponseBody
    public ResponseEntity<List<BuscaEntrevistaEdicaoDTO>> buscarEntrevistas(
            @RequestParam(name = "q", defaultValue = "") String q) {
        return ResponseEntity.ok(edicaoService.buscarEdicoesPorBandaEntrevistada(q));
    }

}
