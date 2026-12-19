package com.armamentobelico.portalarmamentobelico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import com.armamentobelico.portalarmamentobelico.exceptions.FileUploadException;
import com.armamentobelico.portalarmamentobelico.service.FileUploadService;

class FileUploadServiceTests {

    @TempDir
    Path tempDir;

    private FileUploadService fileUploadService;

    @BeforeEach
    void setUp() {
        fileUploadService = new FileUploadService();
        ReflectionTestUtils.setField(fileUploadService, "uploadDir", tempDir.toString());
        ReflectionTestUtils.setField(fileUploadService, "webpQuality", 0.8f);
    }

    @Test
    void serviceNaoDevePossuirTransactional() {
        assertNull(FileUploadService.class.getAnnotation(Transactional.class),
                "FileUploadService nao acessa banco de dados e nao deve usar @Transactional");
    }

    @ParameterizedTest
    @ValueSource(strings = { "../segredo.txt", "../../etc/passwd", "sub/arquivo.webp", "sub\\arquivo.webp", "a\0b.webp", " ", "" })
    void getCaminhoCompletoDeveRejeitarPathTraversal(String nomeInvalido) {
        assertThrows(FileUploadException.class, () -> fileUploadService.getCaminhoCompleto(nomeInvalido));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../segredo.txt", "../../etc/passwd", "sub/arquivo.webp", "sub\\arquivo.webp", "a\0b.webp" })
    void removerArquivoDeveRejeitarPathTraversal(String nomeInvalido) {
        assertThrows(FileUploadException.class, () -> fileUploadService.removerArquivo(nomeInvalido));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../segredo.txt", "../../etc/passwd", "sub/arquivo.webp", "sub\\arquivo.webp", "a\0b.webp" })
    void duplicarImagemDeveRejeitarPathTraversal(String nomeInvalido) {
        assertThrows(FileUploadException.class, () -> fileUploadService.duplicarImagem(nomeInvalido));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../segredo.txt", "sub/arquivo.webp", "sub\\arquivo.webp", "a\0b.webp", " ", "" })
    void arquivoExisteDeveRetornarFalseParaNomeInvalido(String nomeInvalido) {
        assertFalse(fileUploadService.arquivoExiste(nomeInvalido));
    }

    @Test
    void arquivoExisteDeveRetornarFalseParaNulo() {
        assertFalse(fileUploadService.arquivoExiste(null));
    }

    @Test
    void getCaminhoCompletoDeveResolverDentroDoUploadDir() {
        Path caminho = fileUploadService.getCaminhoCompleto("foto.webp");
        assertEquals(tempDir.toAbsolutePath().normalize().resolve("foto.webp"), caminho);
    }

    @Test
    void duplicarImagemERemoverArquivoDevemFuncionarParaArquivoValido() throws IOException {
        Path original = tempDir.resolve("origem.webp");
        Files.writeString(original, "conteudo-teste");

        String copia = fileUploadService.duplicarImagem("origem.webp");

        assertNotEquals("origem.webp", copia);
        assertTrue(copia.endsWith(".webp"));
        assertTrue(fileUploadService.arquivoExiste(copia));

        fileUploadService.removerArquivo(copia);
        assertFalse(fileUploadService.arquivoExiste(copia));
    }

    @ParameterizedTest
    @ValueSource(strings = { "script.sh", "imagem.svg", "arquivo.txt", "semextensao", "foto.jpg.exe" })
    void salvarImagemDeveRejeitarExtensaoNaoPermitida(String nomeArquivo) {
        MockMultipartFile file = new MockMultipartFile(
                "imagem", nomeArquivo, "application/octet-stream", new byte[] { 1, 2, 3 });

        assertThrows(FileUploadException.class, () -> fileUploadService.salvarImagem(file));
    }

    @Test
    void salvarImagemDeveRejeitarArquivoVazioOuNulo() {
        MockMultipartFile vazio = new MockMultipartFile("imagem", "foto.png", "image/png", new byte[0]);

        assertThrows(FileUploadException.class, () -> fileUploadService.salvarImagem(null));
        assertThrows(FileUploadException.class, () -> fileUploadService.salvarImagem(vazio));
    }

    @Test
    void salvarImagemDeveRejeitarDimensoesExcessivas() throws IOException {
        byte[] pngGiganteHeader = criarCabecalhoPng(10000, 10000);
        MockMultipartFile file = new MockMultipartFile(
                "imagem", "bomba.png", "image/png", pngGiganteHeader);

        FileUploadException ex = assertThrows(FileUploadException.class,
                () -> fileUploadService.salvarImagem(file));
        assertTrue(ex.getMessage().toLowerCase().contains("dimens"),
                "Mensagem deve indicar erro de dimensoes: " + ex.getMessage());
    }

    @Test
    void salvarImagemDeveConverterPngValidoParaWebp() throws IOException {
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);

        MockMultipartFile file = new MockMultipartFile(
                "imagem", "banda.png", "image/png", baos.toByteArray());

        String salvo = fileUploadService.salvarImagem(file);

        assertTrue(salvo.endsWith(".webp"));
        assertTrue(fileUploadService.arquivoExiste(salvo));
        assertTrue(Files.size(fileUploadService.getCaminhoCompleto(salvo)) > 0);
    }

    @Test
    void removerArquivoDeveIgnorarNuloEVazio() {
        fileUploadService.removerArquivo(null);
        fileUploadService.removerArquivo("");
    }

    private byte[] criarCabecalhoPng(int width, int height) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // PNG signature
        out.write(new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' });
        // IHDR chunk length (13 bytes)
        out.write(ByteBuffer.allocate(4).putInt(13).array());
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        ihdr.write(new byte[] { 'I', 'H', 'D', 'R' });
        ihdr.write(ByteBuffer.allocate(4).putInt(width).array());
        ihdr.write(ByteBuffer.allocate(4).putInt(height).array());
        ihdr.write(new byte[] { 8, 2, 0, 0, 0 }); // 8-bit RGB
        byte[] ihdrBytes = ihdr.toByteArray();
        out.write(ihdrBytes);
        CRC32 crc = new CRC32();
        crc.update(ihdrBytes);
        out.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        // IEND chunk
        out.write(new byte[] { 0, 0, 0, 0, 'I', 'E', 'N', 'D', (byte) 0xAE, 0x42, 0x60, (byte) 0x82 });
        return out.toByteArray();
    }
}
