package com.armamentobelico.portalarmamentobelico.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.LogoHistoriaPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.LogoHistoriaNaoEncontradaException;
import com.armamentobelico.portalarmamentobelico.model.LogoHistoria;
import com.armamentobelico.portalarmamentobelico.repository.LogoHistoriaRepository;

@Service
public class LogoHistoriaService {

    public static final long MAX_IMAGEM_BYTES = 10L * 1024L * 1024L;
    private static final int ANO_MINIMO = 1980;
    private static final int ANO_MAXIMO = 2100;

    private static final Set<String> MIME_IMAGENS_PERMITIDOS = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif");

    private final LogoHistoriaRepository logoHistoriaRepository;
    private final FileUploadService fileUploadService;

    public LogoHistoriaService(
            LogoHistoriaRepository logoHistoriaRepository,
            FileUploadService fileUploadService) {
        this.logoHistoriaRepository = logoHistoriaRepository;
        this.fileUploadService = fileUploadService;
    }

    public record ResumoAdminLogos(long total, long ativas, long inativas) {
    }

    public ResumoAdminLogos contarResumoAdmin() {
        long ativas = logoHistoriaRepository.countAtivas();
        long inativas = logoHistoriaRepository.countInativas();
        return new ResumoAdminLogos(ativas + inativas, ativas, inativas);
    }

    public List<LogoHistoriaPublicCardDTO> listarParaPaginaPublica() {
        return logoHistoriaRepository.findAllAtivasOrdenadas().stream()
                .map(this::mapearParaCardPublico)
                .toList();
    }

    public List<LogoHistoria> listarParaAdmin(String statusFiltro, String termoBusca) {
        List<LogoHistoria> base = buscarPorFiltroStatus(statusFiltro);
        String termo = normalizarOpcional(termoBusca);
        if (termo == null) {
            return base;
        }
        String termoLower = termo.toLowerCase(Locale.ROOT);
        return base.stream()
                .filter(logo -> contemTermo(logo.getTituloPt(), termoLower)
                        || contemTermo(logo.getTituloEn(), termoLower)
                        || contemTermo(logo.getEdicoesBadgePt(), termoLower)
                        || contemTermo(logo.getEdicoesLancadasPt(), termoLower)
                        || contemTermo(logo.getPeriodoTagPt(), termoLower))
                .toList();
    }

    public LogoHistoria buscarPorId(UUID id) {
        if (id == null) {
            throw new LogoHistoriaNaoEncontradaException("Logo não encontrada.");
        }
        return logoHistoriaRepository.findById(id)
                .orElseThrow(() -> new LogoHistoriaNaoEncontradaException("Logo não encontrada."));
    }

    public LogoHistoriaFormDTO carregarParaEdicao(UUID id) {
        LogoHistoria logo = buscarPorId(id);
        LogoHistoriaFormDTO dto = new LogoHistoriaFormDTO();
        dto.setId(logo.getId());
        dto.setTituloPt(logo.getTituloPt());
        dto.setTituloEn(logo.getTituloEn());
        dto.setAnoInicio(logo.getAnoInicio());
        dto.setAnoFim(logo.getAnoFim());
        dto.setAtual(Boolean.TRUE.equals(logo.getAtual()));
        dto.setEdicoesBadgePt(logo.getEdicoesBadgePt());
        dto.setEdicoesBadgeEn(logo.getEdicoesBadgeEn());
        dto.setEdicoesLancadasPt(logo.getEdicoesLancadasPt());
        dto.setEdicoesLancadasEn(logo.getEdicoesLancadasEn());
        dto.setDescricaoPt(logo.getDescricaoPt());
        dto.setDescricaoEn(logo.getDescricaoEn());
        dto.setOrdemExibicao(logo.getOrdemExibicao() != null ? logo.getOrdemExibicao() : 0);
        dto.setAtivo(Boolean.TRUE.equals(logo.getAtivo()));
        dto.setImagemPathAtual(logo.getImagemPath());
        return dto;
    }

    @Transactional
    public LogoHistoria criar(LogoHistoriaFormDTO dto, MultipartFile imagemFile) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados da logo são obrigatórios.");
        }

        LogoHistoria logo = new LogoHistoria();
        preencherEValidarCampos(logo, dto);

        String novaImagemPath = processarUploadObrigatorio(imagemFile);
        logo.setImagemPath(novaImagemPath);

        String agora = Instant.now().toString();
        logo.setId(UUID.randomUUID());
        logo.setCriadoEm(agora);
        logo.setAtualizadoEm(agora);
        logo.markAsNew();

        try {
            if (Boolean.TRUE.equals(logo.getAtual())) {
                logoHistoriaRepository.desmarcarTodasAtuais(agora);
            }
            return logoHistoriaRepository.save(logo);
        } catch (RuntimeException ex) {
            removerImagemSilenciosamente(novaImagemPath);
            throw ex;
        }
    }

    @Transactional
    public LogoHistoria atualizar(UUID id, LogoHistoriaFormDTO dto, MultipartFile imagemFile) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados da logo são obrigatórios.");
        }

        LogoHistoria existente = buscarPorId(id);
        String imagemAntiga = existente.getImagemPath();

        preencherEValidarCampos(existente, dto);

        boolean temNovoArquivo = imagemFile != null && !imagemFile.isEmpty();
        String novaImagemPath = null;
        if (temNovoArquivo) {
            novaImagemPath = processarUploadValidado(imagemFile);
            existente.setImagemPath(novaImagemPath);
        }

        String agora = Instant.now().toString();
        existente.setAtualizadoEm(agora);

        LogoHistoria salva;
        try {
            if (Boolean.TRUE.equals(existente.getAtual())) {
                logoHistoriaRepository.desmarcarTodasAtuais(agora);
            }
            salva = logoHistoriaRepository.save(existente);
        } catch (RuntimeException ex) {
            removerImagemSilenciosamente(novaImagemPath);
            throw ex;
        }

        if (temNovoArquivo && imagemAntiga != null && !imagemAntiga.isBlank()) {
            fileUploadService.removerImagem(imagemAntiga);
        }

        return salva;
    }

    @Transactional
    public LogoHistoria alternarStatus(UUID id) {
        LogoHistoria existente = buscarPorId(id);
        existente.setAtivo(!Boolean.TRUE.equals(existente.getAtivo()));
        existente.setAtualizadoEm(Instant.now().toString());
        return logoHistoriaRepository.save(existente);
    }

    @Transactional
    public void excluir(UUID id) {
        LogoHistoria existente = buscarPorId(id);
        String imagemPath = existente.getImagemPath();
        logoHistoriaRepository.deleteById(id);
        if (imagemPath != null && !imagemPath.isBlank()) {
            fileUploadService.removerImagem(imagemPath);
        }
    }

    private List<LogoHistoria> buscarPorFiltroStatus(String statusFiltro) {
        if (statusFiltro == null || statusFiltro.isBlank() || "todos".equalsIgnoreCase(statusFiltro.trim())) {
            return logoHistoriaRepository.findAllOrdenadas();
        }
        String normalizado = statusFiltro.trim().toLowerCase(Locale.ROOT);
        if ("ativas".equals(normalizado) || "ativa".equals(normalizado)
                || "ativos".equals(normalizado) || "ativo".equals(normalizado)) {
            return logoHistoriaRepository.findByAtivoOrdenadas(1);
        }
        if ("inativas".equals(normalizado) || "inativa".equals(normalizado)
                || "inativos".equals(normalizado) || "inativo".equals(normalizado)) {
            return logoHistoriaRepository.findByAtivoOrdenadas(0);
        }
        return logoHistoriaRepository.findAllOrdenadas();
    }

    private LogoHistoriaPublicCardDTO mapearParaCardPublico(LogoHistoria logo) {
        boolean isAtual = Boolean.TRUE.equals(logo.getAtual());
        int inicio = logo.getAnoInicio();
        Integer fim = logo.getAnoFim();

        String periodoTagPt;
        String periodoTagEn;
        String periodoUsoPt;
        String periodoUsoEn;

        if (isAtual) {
            periodoTagPt = inicio + " – Presente";
            periodoTagEn = inicio + " – Present";
            periodoUsoPt = inicio + " até o presente";
            periodoUsoEn = inicio + " to present";
        } else if (fim != null && !fim.equals(inicio)) {
            periodoTagPt = inicio + " – " + fim;
            periodoTagEn = inicio + " – " + fim;
            periodoUsoPt = inicio + " a " + fim;
            periodoUsoEn = inicio + " to " + fim;
        } else {
            String anoUnico = String.valueOf(inicio);
            periodoTagPt = anoUnico;
            periodoTagEn = anoUnico;
            periodoUsoPt = anoUnico;
            periodoUsoEn = anoUnico;
        }

        String edicoesBadgeEn = fallback(logo.getEdicoesBadgeEn(), logo.getEdicoesBadgePt());
        String edicoesLancadasEn = fallback(logo.getEdicoesLancadasEn(), logo.getEdicoesLancadasPt());
        String tituloEn = fallback(logo.getTituloEn(), logo.getTituloPt());
        String descricaoEn = fallback(logo.getDescricaoEn(), logo.getDescricaoPt());

        return new LogoHistoriaPublicCardDTO(
                logo.getId(),
                isAtual,
                periodoTagPt,
                periodoTagEn,
                periodoUsoPt,
                periodoUsoEn,
                logo.getEdicoesBadgePt(),
                edicoesBadgeEn,
                logo.getEdicoesLancadasPt(),
                edicoesLancadasEn,
                logo.getTituloPt(),
                tituloEn,
                logo.getDescricaoPt(),
                descricaoEn,
                logo.getImagemPath());
    }

    private void preencherEValidarCampos(LogoHistoria alvo, LogoHistoriaFormDTO dto) {
        String tituloPt = validarObrigatorio(dto.getTituloPt(), "Título (PT)", 2, 120);
        String tituloEn = validarOpcional(dto.getTituloEn(), "Título (EN)", 2, 120);

        Integer anoInicio = dto.getAnoInicio();
        if (anoInicio == null || anoInicio < ANO_MINIMO || anoInicio > ANO_MAXIMO) {
            throw new IllegalArgumentException(
                    "Ano de início deve estar entre " + ANO_MINIMO + " e " + ANO_MAXIMO + ".");
        }

        boolean atual = Boolean.TRUE.equals(dto.getAtual());
        Integer anoFim = atual ? null : dto.getAnoFim();
        if (anoFim != null) {
            if (anoFim < ANO_MINIMO || anoFim > ANO_MAXIMO) {
                throw new IllegalArgumentException(
                        "Ano final deve estar entre " + ANO_MINIMO + " e " + ANO_MAXIMO + ".");
            }
            if (anoFim < anoInicio) {
                throw new IllegalArgumentException("Ano final deve ser maior ou igual ao ano de início.");
            }
        }

        String edicoesBadgePt = validarObrigatorio(dto.getEdicoesBadgePt(), "Badge de edições (PT)", 2, 60);
        String edicoesBadgeEn = validarOpcional(dto.getEdicoesBadgeEn(), "Badge de edições (EN)", 2, 60);
        String edicoesLancadasPt = validarObrigatorio(dto.getEdicoesLancadasPt(), "Edições lançadas (PT)", 2, 300);
        String edicoesLancadasEn = validarOpcional(dto.getEdicoesLancadasEn(), "Edições lançadas (EN)", 2, 300);
        String descricaoPt = validarObrigatorio(dto.getDescricaoPt(), "Descrição (PT)", 10, 600);
        String descricaoEn = validarOpcional(dto.getDescricaoEn(), "Descrição (EN)", 10, 600);

        Integer ordem = dto.getOrdemExibicao() != null ? dto.getOrdemExibicao() : 0;
        if (ordem < 0 || ordem > 9999) {
            throw new IllegalArgumentException("Ordem de exibição deve estar entre 0 e 9999.");
        }

        Boolean ativo = dto.getAtivo() != null ? dto.getAtivo() : Boolean.TRUE;

        alvo.setTituloPt(tituloPt);
        alvo.setTituloEn(tituloEn);
        alvo.setAnoInicio(anoInicio);
        alvo.setAnoFim(anoFim);
        alvo.setAtual(atual);
        alvo.setEdicoesBadgePt(edicoesBadgePt);
        alvo.setEdicoesBadgeEn(edicoesBadgeEn);
        alvo.setEdicoesLancadasPt(edicoesLancadasPt);
        alvo.setEdicoesLancadasEn(edicoesLancadasEn);
        alvo.setDescricaoPt(descricaoPt);
        alvo.setDescricaoEn(descricaoEn);
        alvo.setOrdemExibicao(ordem);
        alvo.setAtivo(ativo);
    }

    private String processarUploadObrigatorio(MultipartFile imagemFile) {
        if (imagemFile == null || imagemFile.isEmpty()) {
            throw new IllegalArgumentException("A imagem da logo é obrigatória.");
        }
        return processarUploadValidado(imagemFile);
    }

    private String processarUploadValidado(MultipartFile imagemFile) {
        String contentType = imagemFile.getContentType();
        if (contentType == null || !MIME_IMAGENS_PERMITIDOS.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Arquivo de imagem deve ser válido (JPG, PNG, WebP ou GIF).");
        }
        if (imagemFile.getSize() > MAX_IMAGEM_BYTES) {
            throw new IllegalArgumentException("A imagem da logo excede o limite máximo de 10MB.");
        }
        return fileUploadService.salvarImagem(imagemFile);
    }

    private String validarObrigatorio(String valor, String rotulo, int min, int max) {
        String limpo = normalizarOpcional(valor);
        if (limpo == null) {
            throw new IllegalArgumentException(rotulo + " é obrigatório.");
        }
        if (limpo.length() < min || limpo.length() > max) {
            throw new IllegalArgumentException(rotulo + " deve ter entre " + min + " e " + max + " caracteres.");
        }
        return limpo;
    }

    private String validarOpcional(String valor, String rotulo, int min, int max) {
        String limpo = normalizarOpcional(valor);
        if (limpo == null) {
            return null;
        }
        if (limpo.length() < min || limpo.length() > max) {
            throw new IllegalArgumentException(rotulo + " deve ter entre " + min + " e " + max + " caracteres.");
        }
        return limpo;
    }

    private String fallback(String preferido, String alternativo) {
        return (preferido != null && !preferido.isBlank()) ? preferido : alternativo;
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }

    private boolean contemTermo(String campo, String termoLower) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termoLower);
    }

    private void removerImagemSilenciosamente(String imagemPath) {
        if (imagemPath == null || imagemPath.isBlank()) {
            return;
        }
        try {
            fileUploadService.removerImagem(imagemPath);
        } catch (RuntimeException ignored) {
            // Evita mascarar a exceção original de persistência.
        }
    }
}
