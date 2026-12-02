package com.armamentobelico.portalarmamentobelico.service;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.armamentobelico.portalarmamentobelico.dto.AliadoFormDTO;
import com.armamentobelico.portalarmamentobelico.dto.AliadoPublicCardDTO;
import com.armamentobelico.portalarmamentobelico.exceptions.AliadoNaoEncontradoException;
import com.armamentobelico.portalarmamentobelico.model.Aliado;
import com.armamentobelico.portalarmamentobelico.repository.AliadoRepository;

@Service
public class AliadoService {

    public static final long MAX_LOGO_BYTES = 10L * 1024L * 1024L;

    private static final Set<String> MIME_IMAGENS_PERMITIDOS = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif");

    private final AliadoRepository aliadoRepository;
    private final FileUploadService fileUploadService;

    public AliadoService(AliadoRepository aliadoRepository, FileUploadService fileUploadService) {
        this.aliadoRepository = aliadoRepository;
        this.fileUploadService = fileUploadService;
    }

    public record ResumoAdminAliados(long total, long ativos, long inativos) {
    }

    public ResumoAdminAliados contarResumoAdmin() {
        long ativos = aliadoRepository.countAtivos();
        long inativos = aliadoRepository.countInativos();
        return new ResumoAdminAliados(ativos + inativos, ativos, inativos);
    }

    public List<AliadoPublicCardDTO> listarParaPaginaPublica() {
        return aliadoRepository.findAllAtivosOrdenados().stream()
                .map(this::mapearParaCardPublico)
                .toList();
    }

    public List<Aliado> listarParaAdmin(String statusFiltro, String termoBusca) {
        List<Aliado> base = buscarPorFiltroStatus(statusFiltro);
        String termo = normalizarOpcional(termoBusca);
        if (termo == null) {
            return base;
        }
        String termoLower = termo.toLowerCase(Locale.ROOT);
        return base.stream()
                .filter(aliado -> contemTermo(aliado.getNome(), termoLower)
                        || contemTermo(aliado.getTipoPt(), termoLower)
                        || contemTermo(aliado.getTipoEn(), termoLower)
                        || contemTermo(aliado.getLocalizacaoPt(), termoLower)
                        || contemTermo(aliado.getLocalizacaoEn(), termoLower))
                .toList();
    }

    public Aliado buscarPorId(UUID id) {
        if (id == null) {
            throw new AliadoNaoEncontradoException("Aliado não encontrado.");
        }
        return aliadoRepository.findById(id)
                .orElseThrow(() -> new AliadoNaoEncontradoException("Aliado não encontrado."));
    }

    public AliadoFormDTO carregarParaEdicao(UUID id) {
        Aliado aliado = buscarPorId(id);
        AliadoFormDTO dto = new AliadoFormDTO();
        dto.setId(aliado.getId());
        dto.setNome(aliado.getNome());
        dto.setTipoPt(aliado.getTipoPt());
        dto.setTipoEn(aliado.getTipoEn());
        dto.setLocalizacaoPt(aliado.getLocalizacaoPt());
        dto.setLocalizacaoEn(aliado.getLocalizacaoEn());
        dto.setDescricaoPt(aliado.getDescricaoPt());
        dto.setDescricaoEn(aliado.getDescricaoEn());
        dto.setUrlSite(aliado.getUrlSite());
        dto.setTextoLogo(aliado.getTextoLogo());
        dto.setOrdemExibicao(aliado.getOrdemExibicao() != null ? aliado.getOrdemExibicao() : 0);
        dto.setAtivo(Boolean.TRUE.equals(aliado.getAtivo()));
        dto.setRemoverLogo(false);
        dto.setLogoPathAtual(aliado.getLogoPath());
        return dto;
    }

    @Transactional
    public Aliado criar(AliadoFormDTO dto, MultipartFile logoFile) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados do aliado são obrigatórios.");
        }

        Aliado aliado = new Aliado();
        preencherEValidarCampos(aliado, dto);

        String novaLogoPath = processarUploadOpcional(logoFile);
        aliado.setLogoPath(novaLogoPath);

        String agora = Instant.now().toString();
        aliado.setId(UUID.randomUUID());
        aliado.setCriadoEm(agora);
        aliado.setAtualizadoEm(agora);
        aliado.markAsNew();

        try {
            return aliadoRepository.save(aliado);
        } catch (RuntimeException ex) {
            removerImagemSilenciosamente(novaLogoPath);
            throw ex;
        }
    }

    @Transactional
    public Aliado atualizar(UUID id, AliadoFormDTO dto, MultipartFile logoFile) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados do aliado são obrigatórios.");
        }

        Aliado existente = buscarPorId(id);
        String logoAntiga = existente.getLogoPath();

        preencherEValidarCampos(existente, dto);

        boolean temNovoArquivo = logoFile != null && !logoFile.isEmpty();
        String novaLogoPath = null;
        boolean deveRemoverLogoAntiga = false;

        if (temNovoArquivo) {
            novaLogoPath = processarUploadOpcional(logoFile);
            existente.setLogoPath(novaLogoPath);
            deveRemoverLogoAntiga = logoAntiga != null && !logoAntiga.isBlank();
        } else if (dto.isRemoverLogo()) {
            existente.setLogoPath(null);
            deveRemoverLogoAntiga = logoAntiga != null && !logoAntiga.isBlank();
        }

        existente.setAtualizadoEm(Instant.now().toString());

        Aliado salvo;
        try {
            salvo = aliadoRepository.save(existente);
        } catch (RuntimeException ex) {
            removerImagemSilenciosamente(novaLogoPath);
            throw ex;
        }

        if (deveRemoverLogoAntiga) {
            fileUploadService.removerImagem(logoAntiga);
        }

        return salvo;
    }

    @Transactional
    public Aliado alternarStatus(UUID id) {
        Aliado existente = buscarPorId(id);
        boolean novoStatus = !Boolean.TRUE.equals(existente.getAtivo());
        existente.setAtivo(novoStatus);
        existente.setAtualizadoEm(Instant.now().toString());
        return aliadoRepository.save(existente);
    }

    @Transactional
    public void excluir(UUID id) {
        Aliado existente = buscarPorId(id);
        String logoPath = existente.getLogoPath();
        aliadoRepository.deleteById(id);
        if (logoPath != null && !logoPath.isBlank()) {
            fileUploadService.removerImagem(logoPath);
        }
    }

    private List<Aliado> buscarPorFiltroStatus(String statusFiltro) {
        if (statusFiltro == null || statusFiltro.isBlank() || "todos".equalsIgnoreCase(statusFiltro.trim())) {
            return aliadoRepository.findAllOrdenados();
        }
        String normalizado = statusFiltro.trim().toLowerCase(Locale.ROOT);
        if ("ativos".equals(normalizado) || "ativo".equals(normalizado)) {
            return aliadoRepository.findByAtivoOrdenados(1);
        }
        if ("inativos".equals(normalizado) || "inativo".equals(normalizado)) {
            return aliadoRepository.findByAtivoOrdenados(0);
        }
        return aliadoRepository.findAllOrdenados();
    }

    private AliadoPublicCardDTO mapearParaCardPublico(Aliado aliado) {
        String subtituloPt = comporSubtitulo(aliado.getTipoPt(), aliado.getLocalizacaoPt());

        String tipoEfetivoEn = !isBlank(aliado.getTipoEn()) ? aliado.getTipoEn() : aliado.getTipoPt();
        String locEfetivaEn = !isBlank(aliado.getLocalizacaoEn()) ? aliado.getLocalizacaoEn() : aliado.getLocalizacaoPt();
        String subtituloEn = comporSubtitulo(tipoEfetivoEn, locEfetivaEn);

        String descricaoEn = !isBlank(aliado.getDescricaoEn()) ? aliado.getDescricaoEn() : aliado.getDescricaoPt();
        String textoLogoEfetivo = !isBlank(aliado.getTextoLogo()) ? aliado.getTextoLogo() : aliado.getNome();

        return new AliadoPublicCardDTO(
                aliado.getId(),
                aliado.getNome(),
                subtituloPt,
                subtituloEn,
                aliado.getDescricaoPt(),
                descricaoEn,
                aliado.getUrlSite(),
                aliado.getLogoPath(),
                textoLogoEfetivo);
    }

    private String comporSubtitulo(String tipo, String localizacao) {
        if (!isBlank(localizacao)) {
            return tipo + " • " + localizacao;
        }
        return tipo;
    }

    private void preencherEValidarCampos(Aliado alvo, AliadoFormDTO dto) {
        String nome = validarObrigatorio(dto.getNome(), "Nome do aliado", 2, 120);
        String tipoPt = validarObrigatorio(dto.getTipoPt(), "Tipo (PT)", 2, 80);
        String tipoEn = validarOpcional(dto.getTipoEn(), "Tipo (EN)", 2, 80);
        String localizacaoPt = validarOpcional(dto.getLocalizacaoPt(), "Localização (PT)", 2, 80);
        String localizacaoEn = validarOpcional(dto.getLocalizacaoEn(), "Localização (EN)", 2, 80);
        String descricaoPt = validarObrigatorio(dto.getDescricaoPt(), "Descrição (PT)", 10, 500);
        String descricaoEn = validarOpcional(dto.getDescricaoEn(), "Descrição (EN)", 10, 500);
        String urlSite = validarUrlSite(dto.getUrlSite());
        String textoLogo = validarOpcional(dto.getTextoLogo(), "Texto da logo", 1, 40);

        Integer ordem = dto.getOrdemExibicao() != null ? dto.getOrdemExibicao() : 0;
        if (ordem < 0 || ordem > 9999) {
            throw new IllegalArgumentException("Ordem de exibição deve estar entre 0 e 9999.");
        }

        Boolean ativo = dto.getAtivo() != null ? dto.getAtivo() : Boolean.TRUE;

        alvo.setNome(nome);
        alvo.setTipoPt(tipoPt);
        alvo.setTipoEn(tipoEn);
        alvo.setLocalizacaoPt(localizacaoPt);
        alvo.setLocalizacaoEn(localizacaoEn);
        alvo.setDescricaoPt(descricaoPt);
        alvo.setDescricaoEn(descricaoEn);
        alvo.setUrlSite(urlSite);
        alvo.setTextoLogo(textoLogo);
        alvo.setOrdemExibicao(ordem);
        alvo.setAtivo(ativo);
    }

    private String processarUploadOpcional(MultipartFile logoFile) {
        if (logoFile == null || logoFile.isEmpty()) {
            return null;
        }
        String contentType = logoFile.getContentType();
        if (contentType == null || !MIME_IMAGENS_PERMITIDOS.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Arquivo de logo deve ser uma imagem válida (JPG, PNG, WebP ou GIF).");
        }
        if (logoFile.getSize() > MAX_LOGO_BYTES) {
            throw new IllegalArgumentException("A logo excede o limite máximo de 10MB.");
        }
        return fileUploadService.salvarImagem(logoFile);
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

    private String validarUrlSite(String valor) {
        String limpo = normalizarOpcional(valor);
        if (limpo == null) {
            throw new IllegalArgumentException("URL do site é obrigatória.");
        }
        if (limpo.length() > 300) {
            throw new IllegalArgumentException("URL do site deve ter no máximo 300 caracteres.");
        }
        URI uri;
        try {
            uri = URI.create(limpo);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("URL do site inválida. Informe uma URL completa iniciando com http:// ou https://.");
        }
        String scheme = uri.getScheme();
        if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("URL do site deve iniciar com http:// ou https://.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("URL do site inválida: domínio (host) não informado.");
        }
        return limpo;
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }

    private boolean isBlank(String valor) {
        return valor == null || valor.isBlank();
    }

    private boolean contemTermo(String campo, String termoLower) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(termoLower);
    }

    private void removerImagemSilenciosamente(String logoPath) {
        if (logoPath == null || logoPath.isBlank()) {
            return;
        }
        try {
            fileUploadService.removerImagem(logoPath);
        } catch (RuntimeException ignored) {
            // Evita mascarar a exceção original de persistência.
        }
    }
}
