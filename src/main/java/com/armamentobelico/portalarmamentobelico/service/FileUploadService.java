package com.armamentobelico.portalarmamentobelico.service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.armamentobelico.portalarmamentobelico.exceptions.FileUploadException;

import java.awt.image.BufferedImage;

@Service
public class FileUploadService {

    private static final Set<String> EXTENSOES_PERMITIDAS = Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp");
    private static final int MAX_IMAGE_WIDTH = 8000;
    private static final int MAX_IMAGE_HEIGHT = 8000;
    private static final long MAX_IMAGE_PIXELS = 40_000_000L;
    private static final long CLI_TIMEOUT_SECONDS = 30L;

    static {
        // Garante que plugins de ImageIO sejam descobertos uma unica vez no carregamento da classe.
        ImageIO.scanForPlugins();
    }

    @Value("${upload.dir}")
    private String uploadDir;

    @Value("${upload.webp.quality}")
    private float webpQuality;

    /**
     * Salva uma imagem no diretório configurado e retorna o nome do arquivo gerado.
        * Sempre converte para WebP.
     *
     * @param imagemFile O arquivo MultipartFile a ser salvo
     * @return O nome do arquivo gerado
     * @throws FileUploadException Se não conseguir salvar o arquivo
     */
    public String salvarImagem(MultipartFile imagemFile) {
        if (imagemFile == null || imagemFile.isEmpty()) {
            throw new FileUploadException("Arquivo de imagem não pode ser nulo ou vazio.");
        }

        String nomeOriginal = imagemFile.getOriginalFilename();
        if (nomeOriginal == null || nomeOriginal.isBlank()) {
            throw new FileUploadException("Nome do arquivo não pode ser nulo ou vazio");
        }

        String extensao = extrairExtensaoPermitida(nomeOriginal);

        try {
            // Cria o diretório de upload se ele não existir
            Path uploadPath = obterDiretorioUploadNormalizado();
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Gera um nome de arquivo único para evitar colisões
            String nomeArquivoBase = UUID.randomUUID().toString();
            String nomeArquivoWebp = nomeArquivoBase + ".webp";
            Path caminhoArquivoWebp = resolverCaminhoSeguro(nomeArquivoWebp);
            converterESalvarWebpComFallback(imagemFile, caminhoArquivoWebp, extensao);
            return nomeArquivoWebp;

        } catch (IOException e) {
            throw new FileUploadException("Não foi possível salvar a imagem. Erro: " + e.getMessage(), e);
        } catch (FileUploadException e) {
            // Preserve our domain exception so caller sees the detailed cause
            throw e;
        } catch (RuntimeException e) {
            throw new FileUploadException("Falha ao processar imagem para WebP: " + e.getMessage(), e);
        }
    }

    /**
     * Duplica fisicamente uma imagem existente no diretório de upload com um novo UUID.
     * Garante independência de arquivos entre versões PT e EN de uma mesma edição.
     *
     * @param nomeArquivoOrigem Nome do arquivo original no diretório de upload
     * @return Nome do novo arquivo copiado
     * @throws FileUploadException Se o arquivo original não existir ou falhar a cópia
     */
    public String duplicarImagem(String nomeArquivoOrigem) {
        Path origem = resolverCaminhoSeguro(nomeArquivoOrigem);
        if (!Files.exists(origem)) {
            throw new FileUploadException("Arquivo de origem não encontrado: " + nomeArquivoOrigem);
        }
        try {
            Path uploadPath = obterDiretorioUploadNormalizado();
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            String novoNome = UUID.randomUUID() + ".webp";
            Path destino = resolverCaminhoSeguro(novoNome);
            Files.copy(origem, destino);
            return novoNome;
        } catch (IOException e) {
            throw new FileUploadException("Não foi possível duplicar a imagem. Erro: " + e.getMessage(), e);
        }
    }

    /**
     * Remove uma imagem do diretório de upload.
     * 
     * @param nomeArquivo O nome do arquivo a ser removido
     * @throws FileUploadException Se não conseguir remover o arquivo
     */
    public void removerImagem(String nomeArquivo) {
        removerArquivo(nomeArquivo);
    }

    /**
     * Remove um arquivo do diretório de upload.
     *
     * @param nomeArquivo O nome do arquivo a ser removido
     * @throws FileUploadException Se não conseguir remover o arquivo
     */
    public void removerArquivo(String nomeArquivo) {
        try {
            if (nomeArquivo != null && !nomeArquivo.isEmpty()) {
                Path caminhoArquivo = resolverCaminhoSeguro(nomeArquivo);
                Files.deleteIfExists(caminhoArquivo);
            }
        } catch (IOException e) {
            throw new FileUploadException("Não foi possível remover a imagem. Erro: " + e.getMessage(), e);
        }
    }

    /**
     * Verifica se um arquivo existe no diretório de upload.
     * 
     * @param nomeArquivo O nome do arquivo a ser verificado
     * @return true se o arquivo existir, false caso contrário
     */
    public boolean arquivoExiste(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank()) {
            return false;
        }
        try {
            Path caminhoArquivo = resolverCaminhoSeguro(nomeArquivo);
            return Files.exists(caminhoArquivo);
        } catch (FileUploadException e) {
            return false;
        }
    }

    /**
     * Retorna o caminho completo para um arquivo no diretório de upload.
     * 
     * @param nomeArquivo O nome do arquivo
     * @return O caminho completo como Path
     */
    public Path getCaminhoCompleto(String nomeArquivo) {
        return resolverCaminhoSeguro(nomeArquivo);
    }

    private Path obterDiretorioUploadNormalizado() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    private Path resolverCaminhoSeguro(String nomeArquivo) {
        if (nomeArquivo == null || nomeArquivo.isBlank()
                || nomeArquivo.indexOf('\0') >= 0
                || nomeArquivo.contains("..")
                || nomeArquivo.contains("/")
                || nomeArquivo.contains("\\")) {
            throw new FileUploadException("Nome de arquivo inválido.");
        }
        try {
            Path baseDir = obterDiretorioUploadNormalizado();
            Path resolvido = baseDir.resolve(nomeArquivo).normalize();
            if (!resolvido.startsWith(baseDir) || resolvido.equals(baseDir)) {
                throw new FileUploadException("Caminho de arquivo fora do diretório de upload.");
            }
            return resolvido;
        } catch (InvalidPathException e) {
            throw new FileUploadException("Nome de arquivo inválido.", e);
        }
    }

    private String extrairExtensaoPermitida(String nomeOriginal) {
        int ultimoPonto = nomeOriginal.lastIndexOf('.');
        if (ultimoPonto < 0 || ultimoPonto == nomeOriginal.length() - 1) {
            throw new FileUploadException("Extensão de imagem não permitida ou ausente.");
        }
        String extensao = nomeOriginal.substring(ultimoPonto + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSOES_PERMITIDAS.contains(extensao)) {
            throw new FileUploadException("Extensão de imagem não permitida: ." + extensao);
        }
        return extensao;
    }

    private void validarDimensoes(int largura, int altura) {
        long pixels = (long) largura * (long) altura;
        if (largura <= 0 || altura <= 0
                || largura > MAX_IMAGE_WIDTH
                || altura > MAX_IMAGE_HEIGHT
                || pixels > MAX_IMAGE_PIXELS) {
            throw new FileUploadException(
                    "Dimensões de imagem inválidas ou excedem o limite permitido ("
                            + largura + "x" + altura + ").");
        }
    }

    private void converterESalvarWebp(MultipartFile imagemFile, Path caminhoArquivo, String extensao) throws IOException {
        BufferedImage bufferedImage = lerImagemComValidacaoDimensoes(imagemFile);

        if (bufferedImage == null) {
            // Alguns JPEGs (CMYK/progressivos) podem não ser lidos pelo ImageIO.
            // Tentar fallback usando o utilitário cwebp via CLI, que suporta mais formatos.
            converterESalvarWebpViaCli(imagemFile, caminhoArquivo, extensao,
                    new RuntimeException("ImageIO failed to read image, using CLI fallback"));
            return;
        }

        var optWriter = obterWriterWebp();
        if (optWriter.isEmpty()) {
            // If no ImageIO WebP writer, try CLI fallback (cwebp)
            converterESalvarWebpViaCli(imagemFile, caminhoArquivo, extensao,
                new RuntimeException("No ImageIO WebP writer available. Writers detected: " + listarWritersDisponiveis()));
            return;
        }
        ImageWriter writer = optWriter.get();

        ImageWriteParam writeParam = writer.getDefaultWriteParam();
        if (writeParam.canWriteCompressed()) {
            writeParam.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            if (writeParam.getCompressionTypes() != null && writeParam.getCompressionTypes().length > 0) {
                writeParam.setCompressionType(writeParam.getCompressionTypes()[0]);
            }
            writeParam.setCompressionQuality(Math.max(0.0f, Math.min(1.0f, webpQuality)));
        }

        try (ImageOutputStream imageOutputStream = ImageIO.createImageOutputStream(Files.newOutputStream(caminhoArquivo))) {
            writer.setOutput(imageOutputStream);
            writer.write(null, new IIOImage(bufferedImage, null, null), writeParam);
        } catch (UnsatisfiedLinkError | ExceptionInInitializerError | NoClassDefFoundError ex) {
            converterESalvarWebpViaCli(imagemFile, caminhoArquivo, extensao, ex);
        } finally {
            writer.dispose();
        }
    }

    private BufferedImage lerImagemComValidacaoDimensoes(MultipartFile imagemFile) throws IOException {
        try (InputStream inputStream = imagemFile.getInputStream();
                ImageInputStream imageInputStream = ImageIO.createImageInputStream(inputStream)) {
            if (imageInputStream == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInputStream);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(imageInputStream, true, true);
                int largura = reader.getWidth(0);
                int altura = reader.getHeight(0);
                validarDimensoes(largura, altura);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private void converterESalvarWebpComFallback(MultipartFile imagemFile, Path caminhoArquivo, String extensao)
            throws IOException {
        try {
            converterESalvarWebp(imagemFile, caminhoArquivo, extensao);
        } catch (UnsatisfiedLinkError | ExceptionInInitializerError | NoClassDefFoundError ex) {
            converterESalvarWebpViaCli(imagemFile, caminhoArquivo, extensao, ex);
        }
    }

    private void converterESalvarWebpViaCli(MultipartFile imagemFile, Path caminhoArquivo, String extensao,
            Throwable causaOriginal) throws IOException {
        Path arquivoTemporarioEntrada = Files.createTempFile("upload-webp-in-", "." + extensao);
        Path arquivoLog = Files.createTempFile("upload-webp-log-", ".tmp");
        try {
            imagemFile.transferTo(arquivoTemporarioEntrada);

            String qualidade = String.valueOf(Math.round(Math.max(0.0f, Math.min(1.0f, webpQuality)) * 100));
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "cwebp",
                    "-q",
                    qualidade,
                    arquivoTemporarioEntrada.toString(),
                    "-o",
                    caminhoArquivo.toString());
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(arquivoLog.toFile());

            Process process = processBuilder.start();
            int exitCode = aguardarProcesso(process);
            String saida = Files.exists(arquivoLog) ? Files.readString(arquivoLog, StandardCharsets.UTF_8) : "";

            if (exitCode != 0 || !Files.exists(caminhoArquivo)) {
                throw new FileUploadException(
                        "Falha ao converter imagem para WebP. O encoder Java falhou por incompatibilidade de arquitetura e o cwebp tambem falhou. "
                                + "Saida do cwebp: " + saida,
                        causaOriginal);
            }
        } catch (IOException ioEx) {
            if (!comandoDisponivel("cwebp")) {
                throw new FileUploadException(
                        "Falha ao converter imagem para WebP por incompatibilidade de arquitetura do encoder Java. "
                                + "Instale o cwebp no macOS com: brew install webp",
                        causaOriginal);
            }
            throw ioEx;
        } finally {
            try { Files.deleteIfExists(arquivoTemporarioEntrada); } catch (Exception e) { /* ignore */ }
            try { Files.deleteIfExists(arquivoLog); } catch (Exception e) { /* ignore */ }
        }
    }

    private boolean comandoDisponivel(String comando) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return false;
        }
        for (String dir : pathEnv.split(File.pathSeparator)) {
            if (dir.isBlank()) {
                continue;
            }
            try {
                Path candidato = Paths.get(dir, comando);
                if (Files.isExecutable(candidato)) {
                    return true;
                }
            } catch (InvalidPathException e) {
                // Ignora entradas invalidas no PATH
            }
        }
        return false;
    }

    private int aguardarProcesso(Process process) {
        try {
            boolean finalizado = process.waitFor(CLI_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finalizado) {
                process.destroyForcibly();
                throw new FileUploadException("Conversão para WebP excedeu o tempo limite.");
            }
            return process.exitValue();
        } catch (InterruptedException e) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new FileUploadException("Conversao para WebP interrompida.", e);
        }
    }

    private Optional<ImageWriter> obterWriterWebp() {
        Iterator<ImageWriter> byFormat = ImageIO.getImageWritersByFormatName("webp");
        if (byFormat.hasNext()) {
            return Optional.of(byFormat.next());
        }

        Iterator<ImageWriter> bySuffix = ImageIO.getImageWritersBySuffix("webp");
        if (bySuffix.hasNext()) {
            return Optional.of(bySuffix.next());
        }

        Iterator<ImageWriter> byMime = ImageIO.getImageWritersByMIMEType("image/webp");
        if (byMime.hasNext()) {
            return Optional.of(byMime.next());
        }

        return Optional.empty();
    }

    private String listarWritersDisponiveis() {
        return Stream.of(ImageIO.getWriterFormatNames())
                .map(String::toLowerCase)
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
    }

}

