package com.atelie.ecommerce.application.service.marketing;

/**
 * Centralized brand color and font constants matching the store's identity.
 * Aligned with store/src/index.css CSS variables:
 *   --azul-profundo: #0f2A44
 *   --dourado-suave: #C9A24D
 *   --branco-off-white: #F7F7F4
 */
public final class BrandPalette {

    private BrandPalette() {}

    /** Azul profundo — primary brand color, used for headers and key text */
    public static final String AZUL_PROFUNDO = "#0f2A44";

    /** Dourado suave — accent color, used for CTAs, borders, highlights */
    public static final String DOURADO_SUAVE = "#C9A24D";

    /** Off-white — email background outside the card */
    public static final String OFF_WHITE = "#F7F7F4";

    /** Primary serif font stack for headings */
    public static final String PRIMARY_FONT = "'Playfair Display', Georgia, 'Times New Roman', serif";

    /** Secondary sans-serif font stack for body text */
    public static final String SECONDARY_FONT = "'Lato', 'Helvetica Neue', Arial, sans-serif";

    // -----------------------------------------------------------------------
    // Social media URLs
    // -----------------------------------------------------------------------

    public static final String SOCIAL_INSTAGRAM = "https://www.instagram.com/atelie_filhosdearuanda/";
    public static final String SOCIAL_TIKTOK    = "https://www.tiktok.com/@atelie_filhos_de_aruanda";
    public static final String SOCIAL_YOUTUBE   = "https://www.youtube.com/@MundodeAruanda";
    public static final String SOCIAL_ML        = "https://lista.mercadolivre.com.br/_CustId_53072959";
}
