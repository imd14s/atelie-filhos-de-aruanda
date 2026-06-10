package com.atelie.ecommerce.infrastructure.service.media;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import com.sksamuel.scrimage.ImmutableImage;
import com.sksamuel.scrimage.webp.WebpWriter;

/**
 * Processa imagens de produto/variante: aplica o logo do projeto como marca
 * d'água no canto inferior direito (opacidade configurável) e converte o
 * resultado para WebP (mais leve, qualidade preservada).
 *
 * <p>
 * O logo é decodificado uma única vez no startup (a partir de
 * {@code classpath:logo.png}) e mantido em memória. A marca d'água é aplicada
 * ANTES do encode WebP. Vídeos e outros tipos não-imagem não passam por aqui
 * (ver {@link #shouldProcess(String)}); a decisão fica a cargo do chamador.
 * </p>
 */
@Service
public class ImageProcessingService {

    private static final Logger log = LoggerFactory.getLogger(ImageProcessingService.class);

    private static final String LOGO_CLASSPATH = "logo.png";

    // O logo ocupa ~20% da largura da imagem, com piso/teto absolutos para não
    // ficar grande demais em fotos pequenas nem minúsculo em fotos enormes.
    private static final float LOGO_WIDTH_RATIO = 0.20f;
    private static final int LOGO_MIN_WIDTH = 80;
    private static final int LOGO_MAX_WIDTH = 360;

    // Margem da borda inferior/direita: ~2,5% da largura, com piso de 12px.
    private static final float MARGIN_RATIO = 0.025f;
    private static final int MARGIN_MIN = 12;

    private final float opacity;
    private final WebpWriter webpWriter;
    private final BufferedImage watermarkLogo;
    private final double logoAspectRatio;

    /**
     * @param opacity
     *            opacidade da marca d'água (0.0 a 1.0). Requisito: 0.80.
     * @param webpQuality
     *            qualidade do WebP lossy (0 a 100). Requisito: ~82.
     */
    public ImageProcessingService(@Value("${app.image.watermark.opacity:0.80}") float opacity,
            @Value("${app.image.webp.quality:82}") int webpQuality) {
        this.opacity = clampOpacity(opacity);
        this.webpWriter = WebpWriter.DEFAULT.withQ(clampQuality(webpQuality));
        this.watermarkLogo = loadLogo();
        this.logoAspectRatio = (double) watermarkLogo.getHeight() / watermarkLogo.getWidth();
        log.info("ImageProcessingService pronto - logo {}x{}, opacidade {}, WebP q={}", watermarkLogo.getWidth(),
                watermarkLogo.getHeight(), this.opacity, clampQuality(webpQuality));
    }

    /**
     * Indica se o conteúdo deve ser processado (watermark + WebP). Apenas tipos
     * {@code image/*} são processados; vídeos e demais tipos passam intactos.
     *
     * @param contentType
     *            MIME type do upload (pode ser nulo)
     * @return {@code true} se for uma imagem processável
     */
    public boolean shouldProcess(String contentType) {
        return contentType != null && contentType.strip().toLowerCase().startsWith("image/");
    }

    /**
     * Aplica a marca d'água e converte para WebP.
     *
     * @param imageBytes
     *            bytes da imagem original (PNG/JPEG/WebP)
     * @return bytes da imagem WebP com a marca d'água
     * @throws IllegalArgumentException
     *             se os bytes forem nulos/vazios
     * @throws IOException
     *             se os bytes não forem uma imagem decodificável ou o encode
     *             WebP falhar
     */
    public byte[] processToWebp(byte[] imageBytes) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Conteúdo de imagem vazio");
        }
        BufferedImage source = ImmutableImage.loader().fromBytes(imageBytes).awt();
        BufferedImage watermarked = applyWatermark(source);
        return ImmutableImage.wrapAwt(watermarked).forWriter(webpWriter).bytes();
    }

    /**
     * Desenha o logo como marca d'água no canto inferior direito de uma cópia da
     * imagem, respeitando a opacidade e o tamanho relativo (com clamp). Visível
     * para teste; não persiste nada.
     *
     * @param base
     *            imagem de origem (não é modificada)
     * @return nova imagem ARGB com a marca d'água aplicada
     */
    BufferedImage applyWatermark(BufferedImage base) {
        int baseWidth = base.getWidth();
        int baseHeight = base.getHeight();

        BufferedImage canvas = new BufferedImage(baseWidth, baseHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = canvas.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Pinta a imagem original.
            graphics.drawImage(base, 0, 0, null);

            int margin = resolveMargin(baseWidth, baseHeight);
            int logoWidth = resolveLogoWidth(baseWidth, baseHeight, margin);
            int logoHeight = Math.max(1, (int) Math.round(logoWidth * logoAspectRatio));

            int posX = Math.max(0, baseWidth - logoWidth - margin);
            int posY = Math.max(0, baseHeight - logoHeight - margin);

            // Marca d'água com opacidade (multiplica o alfa do logo por `opacity`).
            graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
            graphics.drawImage(watermarkLogo, posX, posY, logoWidth, logoHeight, null);
        } finally {
            graphics.dispose();
        }
        return canvas;
    }

    /**
     * Calcula a margem da borda, com piso, reduzindo-a quando ela não caberia na
     * imagem (fotos muito pequenas).
     */
    private int resolveMargin(int baseWidth, int baseHeight) {
        int margin = Math.max(Math.round(baseWidth * MARGIN_RATIO), MARGIN_MIN);
        int smallestSide = Math.min(baseWidth, baseHeight);
        if (margin * 2 >= smallestSide) {
            margin = Math.max(1, Math.round(smallestSide * 0.05f));
        }
        return margin;
    }

    /**
     * Calcula a largura do logo (~20% da largura, com clamp) garantindo que ele
     * e a margem caibam dentro da imagem.
     */
    private int resolveLogoWidth(int baseWidth, int baseHeight, int margin) {
        int target = Math.round(baseWidth * LOGO_WIDTH_RATIO);
        target = Math.min(Math.max(target, LOGO_MIN_WIDTH), LOGO_MAX_WIDTH);

        int availableWidth = Math.max(1, baseWidth - 2 * margin);
        int availableHeight = Math.max(1, baseHeight - 2 * margin);

        int logoWidth = Math.min(target, availableWidth);
        // Se a altura resultante estourar o espaço disponível, recalcula pela altura.
        int logoHeight = (int) Math.round(logoWidth * logoAspectRatio);
        if (logoHeight > availableHeight) {
            logoWidth = (int) Math.round(availableHeight / logoAspectRatio);
        }
        return Math.max(1, logoWidth);
    }

    /**
     * Carrega o logo do classpath uma única vez. Falha rápido no startup se o
     * recurso não existir, evitando uploads silenciosamente sem marca d'água.
     */
    private BufferedImage loadLogo() {
        try (InputStream stream = new ClassPathResource(LOGO_CLASSPATH).getInputStream()) {
            BufferedImage logo = ImageIO.read(stream);
            if (logo == null) {
                throw new IllegalStateException("Logo de marca d'água inválido em classpath:" + LOGO_CLASSPATH);
            }
            return logo;
        } catch (IOException exception) {
            throw new IllegalStateException("Falha ao carregar logo de marca d'água: " + LOGO_CLASSPATH, exception);
        }
    }

    private static float clampOpacity(float value) {
        return Math.min(1.0f, Math.max(0.0f, value));
    }

    private static int clampQuality(int value) {
        return Math.min(100, Math.max(1, value));
    }
}
