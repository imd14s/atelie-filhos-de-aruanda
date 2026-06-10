package com.atelie.ecommerce.infrastructure.service.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.sksamuel.scrimage.ImmutableImage;

/**
 * DDT — Arquiteto de Qualidade: processamento de imagem de produto (marca
 * d'água no canto inferior direito a 80% + conversão para WebP).
 *
 * <p>
 * Cobre caminhos felizes (PNG/JPEG), fronteiras (imagem menor que o logo),
 * decisão de tipo (só {@code image/*} processa) e resiliência (bytes
 * corrompidos/vazios falham de forma controlada, sem gravar saída).
 * </p>
 */
@DisplayName("ImageProcessingService - watermark inferior-direito 80% + WebP (DDT)")
class ImageProcessingServiceDDTTest {

    private static final float OPACITY = 0.80f;
    private static final int WEBP_QUALITY = 82;

    private ImageProcessingService service;

    @BeforeEach
    void setUp() {
        // Carrega o logo real do classpath (src/main/resources/logo.png).
        service = new ImageProcessingService(OPACITY, WEBP_QUALITY);
    }

    // ---------------------------------------------------------------------
    // Decisão de tipo: shouldProcess
    // ---------------------------------------------------------------------

    record TypeCase(String scenarioId, String contentType, boolean expected) {
    }

    static Stream<TypeCase> typeMatrix() {
        return Stream.of(
                new TypeCase("T01-png", "image/png", true),
                new TypeCase("T02-jpeg", "image/jpeg", true),
                new TypeCase("T03-webp", "image/webp", true),
                new TypeCase("T04-video", "video/mp4", false),
                new TypeCase("T05-pdf", "application/pdf", false),
                new TypeCase("BV01-null", null, false),
                new TypeCase("BV02-blank", "  ", false));
    }

    @ParameterizedTest(name = "{0}: shouldProcess(''{1}'') = {2}")
    @MethodSource("typeMatrix")
    void shouldProcessHonorsContentType(TypeCase testCase) {
        assertThat(service.shouldProcess(testCase.contentType())).isEqualTo(testCase.expected());
    }

    // ---------------------------------------------------------------------
    // processToWebp: caminho feliz e fronteiras
    // ---------------------------------------------------------------------

    record EncodeCase(String scenarioId, int width, int height, String inputFormat) {
    }

    static Stream<EncodeCase> encodeMatrix() {
        return Stream.of(
                new EncodeCase("T10-png-grande", 800, 600, "png"),
                new EncodeCase("T11-jpeg-grande", 800, 600, "jpg"),
                new EncodeCase("BV10-quadrada-pequena", 120, 120, "png"),
                new EncodeCase("BV11-menor-que-logo", 48, 40, "png"),
                new EncodeCase("BV12-retrato-estreito", 60, 400, "png"));
    }

    @ParameterizedTest(name = "{0}: {1}x{2} ({3}) -> WebP válido e dimensões preservadas")
    @MethodSource("encodeMatrix")
    void processToWebpProducesValidWebpPreservingDimensions(EncodeCase testCase) throws IOException {
        byte[] input = solidImage(testCase.width(), testCase.height(), Color.BLUE, testCase.inputFormat());

        byte[] webp = service.processToWebp(input);

        // Magic bytes do container WebP: "RIFF" .... "WEBP".
        assertThat(webp).isNotEmpty();
        assertThat(new String(webp, 0, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("RIFF");
        assertThat(new String(webp, 8, 4, java.nio.charset.StandardCharsets.US_ASCII)).isEqualTo("WEBP");

        // Decodifica de volta e confere que as dimensões originais foram mantidas.
        ImmutableImage decoded = ImmutableImage.loader().fromBytes(webp);
        assertThat(decoded.width).isEqualTo(testCase.width());
        assertThat(decoded.height).isEqualTo(testCase.height());
    }

    // ---------------------------------------------------------------------
    // Marca d'água: posição (canto inferior direito) e não-destruição do resto
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("T20: watermark fica no canto INFERIOR DIREITO e preserva o canto superior esquerdo")
    void watermarkLandsBottomRightAndKeepsTopLeft() throws IOException {
        int size = 600;
        BufferedImage base = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = base.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, size, size);
        graphics.dispose();
        int baseRgb = base.getRGB(0, 0);

        BufferedImage out = service.applyWatermark(base);

        // Dimensões inalteradas.
        assertThat(out.getWidth()).isEqualTo(size);
        assertThat(out.getHeight()).isEqualTo(size);

        // Canto superior ESQUERDO permanece o fundo original (nada desenhado lá).
        assertThat(out.getRGB(5, 5)).isEqualTo(baseRgb);
        // Canto superior DIREITO também permanece intacto (watermark não está em cima).
        assertThat(out.getRGB(size - 5, 5)).isEqualTo(baseRgb);

        // Em algum ponto do quadrante INFERIOR DIREITO o pixel mudou (logo aplicado).
        boolean changedBottomRight = false;
        for (int y = size / 2; y < size && !changedBottomRight; y++) {
            for (int x = size / 2; x < size; x++) {
                if (out.getRGB(x, y) != baseRgb) {
                    changedBottomRight = true;
                    break;
                }
            }
        }
        assertThat(changedBottomRight).as("watermark deve marcar o quadrante inferior direito").isTrue();

        // O quadrante superior esquerdo inteiro continua igual ao fundo.
        boolean topLeftUntouched = true;
        for (int y = 0; y < size / 2 && topLeftUntouched; y++) {
            for (int x = 0; x < size / 2; x++) {
                if (out.getRGB(x, y) != baseRgb) {
                    topLeftUntouched = false;
                    break;
                }
            }
        }
        assertThat(topLeftUntouched).as("quadrante superior esquerdo não pode ser tocado").isTrue();
    }

    @Test
    @DisplayName("BV20: imagem menor que o logo não estoura e ainda gera WebP (logo é reduzido)")
    void tinyImageStillProducesWebp() throws IOException {
        byte[] input = solidImage(40, 30, Color.GREEN, "png");

        byte[] webp = service.processToWebp(input);

        assertThat(webp).isNotEmpty();
        ImmutableImage decoded = ImmutableImage.loader().fromBytes(webp);
        assertThat(decoded.width).isEqualTo(40);
        assertThat(decoded.height).isEqualTo(30);
    }

    // ---------------------------------------------------------------------
    // Resiliência / segurança: entradas inválidas falham de forma controlada
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("SEC10: bytes que não são imagem lançam IOException (sem NPE / sem saída parcial)")
    void corruptBytesThrowIoException() {
        byte[] garbage = "isto-nao-e-uma-imagem".getBytes(java.nio.charset.StandardCharsets.UTF_8);

        assertThatThrownBy(() -> service.processToWebp(garbage)).isInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("SEC11: entrada vazia/null é rejeitada com IllegalArgumentException")
    void emptyInputIsRejected() {
        assertThatThrownBy(() -> service.processToWebp(new byte[0]))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.processToWebp(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /**
     * Gera os bytes de uma imagem sólida no formato dado, para alimentar o
     * serviço sem depender de arquivos externos.
     */
    private static byte[] solidImage(int width, int height, Color color, String format) throws IOException {
        int type = "jpg".equals(format) ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB;
        BufferedImage image = new BufferedImage(width, height, type);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(color);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, format, output);
        return output.toByteArray();
    }
}
