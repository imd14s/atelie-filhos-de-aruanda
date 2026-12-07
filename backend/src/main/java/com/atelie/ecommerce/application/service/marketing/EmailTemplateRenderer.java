package com.atelie.ecommerce.application.service.marketing;

import java.text.NumberFormat;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.order.model.OrderItem;

/**
 * Pure static utility that generates HTML email templates with brand identity.
 * <p>
 * Two responsibilities:
 * <ul>
 *   <li>{@link #renderLayout(String, String, String, String, String)} —
 *       wraps any body content in the brand card (header, body, footer).</li>
 *   <li>{@link #renderBody(AutomationType, Map)} — generates the inner body
 *       HTML specific to each automation type, using {{{placeholders}}} that
 *       {@code CommunicationService} substitutes later.</li>
 * </ul>
 */
public final class EmailTemplateRenderer {

    private EmailTemplateRenderer() {}

    // -----------------------------------------------------------------------
    // Brand constants (mirrors store/src/index.css)
    // -----------------------------------------------------------------------

    private static final String AZUL        = BrandPalette.AZUL_PROFUNDO;
    private static final String DOURADO     = BrandPalette.DOURADO_SUAVE;
    private static final String OFF_WHITE   = BrandPalette.OFF_WHITE;
    private static final String FONT_PRIMARY  = BrandPalette.PRIMARY_FONT;
    private static final String FONT_SECONDARY = BrandPalette.SECONDARY_FONT;

    /** Inner padding used inside the card sections */
    private static final String PAD = "32px 36px";

    // -----------------------------------------------------------------------
    // Social media icons — hosted PNGs (gold #C9A24D) under {frontendUrl}/images/email/.
    // Gmail, Outlook and Yahoo block data: URIs and SVG images, so icons must be
    // absolute URLs to raster images.
    // -----------------------------------------------------------------------

    /** Invisible spacers placed after the preheader so the body does not leak into the inbox preview */
    private static final String PREHEADER_SPACERS = "&zwnj;&nbsp;".repeat(90);

    /** Public path (relative to the store frontend) where the e-mail icons live */
    private static final String EMAIL_ICONS_PATH = "/images/email/";
    /** Chave dos dados do e-mail com o nome da loja. */
    public static final String STORE_NAME_KEY = "store_name";

    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    /** Responsive style block with @media queries and web fonts */
    private static final String EMAIL_STYLE_BLOCK =
            "<link href=\"https://fonts.googleapis.com/css2?family=Playfair+Display:wght@400;700&amp;family=Lato:wght@400;700&amp;display=swap\" rel=\"stylesheet\">\n"
            + "<style type=\"text/css\">\n"
            + "@media only screen and (max-width:600px) {\n"
            + "  .email-container { width:100% !important; }\n"
            + "  .email-header { padding:24px 20px !important; }\n"
            + "  .email-body { padding:24px 20px !important; }\n"
            + "  .email-footer { padding:16px 20px !important; }\n"
            + "  .email-logo { width:48px !important; height:48px !important; }\n"
            + "  .email-heading { font-size:20px !important; }\n"
            + "  .email-item-img { width:48px !important; height:48px !important; }\n"
            + "}\n"
            + "@media only screen and (max-width:400px) {\n"
            + "  .email-header { padding:16px 14px !important; }\n"
            + "  .email-body { padding:16px 14px !important; }\n"
            + "  .email-footer { padding:12px 14px !important; }\n"
            + "  .email-logo { width:40px !important; height:40px !important; }\n"
            + "  .email-heading { font-size:18px !important; }\n"
            + "}\n"
            + "</style>\n";

    // -----------------------------------------------------------------------
    // renderLayout — outer card
    // -----------------------------------------------------------------------

    /**
     * Builds the complete email HTML with brand card layout.
     *
     * @param bodyContent    Inner body HTML (placeholders may already be substituted)
     * @param logoUrl        Absolute URL of the brand logo
     * @param frontendUrl    Base URL of the store frontend
     * @param unsubscribeUrl Full unsubscribe URL
     * @param signatureHtml  Optional signature block (may be null or empty)
     * @return Full HTML document with inline styles
     */
    public static String renderLayout(
            final String bodyContent,
            final String logoUrl,
            final String frontendUrl,
            final String unsubscribeUrl,
            final String signatureHtml) {
        return renderLayout(bodyContent, logoUrl, frontendUrl, unsubscribeUrl, signatureHtml, null);
    }

    /**
     * Builds the complete email HTML with brand card layout and preheader.
     *
     * @param bodyContent    Inner body HTML (placeholders may already be substituted)
     * @param logoUrl        Absolute URL of the brand logo
     * @param frontendUrl    Base URL of the store frontend
     * @param unsubscribeUrl Full unsubscribe URL
     * @param signatureHtml  Optional signature block (may be null or empty)
     * @param preheaderText  Optional preheader text (null/blank to skip)
     * @return Full HTML document with inline styles
     */
    public static String renderLayout(
            final String bodyContent,
            final String logoUrl,
            final String frontendUrl,
            final String unsubscribeUrl,
            final String signatureHtml,
            final String preheaderText) {
        return renderLayout(bodyContent, logoUrl, frontendUrl, unsubscribeUrl, signatureHtml, preheaderText,
                BrandIdentity.defaults());
    }

    /**
     * Builds the complete email HTML with the store identity from the company profile.
     *
     * @param bodyContent    Inner body HTML (placeholders may already be substituted)
     * @param logoUrl        Absolute URL of the brand logo
     * @param frontendUrl    Base URL of the store frontend
     * @param unsubscribeUrl Full unsubscribe URL
     * @param signatureHtml  Optional signature block (may be null or empty)
     * @param preheaderText  Optional preheader text (null/blank to skip)
     * @param brand          store identity (name, support e-mail, social links)
     * @return Full HTML document with inline styles
     */
    public static String renderLayout(
            final String bodyContent,
            final String logoUrl,
            final String frontendUrl,
            final String unsubscribeUrl,
            final String signatureHtml,
            final String preheaderText,
            final BrandIdentity brand) {

        BrandIdentity safeBrand = brand != null ? brand : BrandIdentity.defaults();
        String storeName = escapeHtml(safeBrand.storeName());
        String safeBody   = bodyContent != null ? bodyContent : "";
        String safeSig    = signatureHtml != null ? signatureHtml : "";
        String sigSection = safeSig.isEmpty() ? "" : buildSignatureRow(safeSig);
        String preheader  = preheaderText != null && !preheaderText.isBlank()
                ? buildPreheader(preheaderText) : "";

        return new StringBuilder()
                .append("<!DOCTYPE html>\n")
                .append("<html lang=\"pt-BR\">\n")
                .append("<head>\n")
                .append("<meta charset=\"UTF-8\">\n")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\">\n")
                .append("<meta name=\"x-apple-disable-message-reformatting\">\n")
                .append("<title>").append(storeName).append("</title>\n")
                .append(EMAIL_STYLE_BLOCK)
                .append("</head>\n")
                .append("<body style=\"margin:0;padding:0;background-color:").append(OFF_WHITE).append(";")
                .append("font-family:").append(FONT_SECONDARY).append(";\">\n")
                .append(preheader)

                // Outer container
                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                .append("bgcolor=\"").append(OFF_WHITE).append("\" ")
                .append("style=\"background-color:").append(OFF_WHITE).append(";padding:30px 10px;\">\n")
                .append("<tr><td align=\"center\" style=\"padding:30px 10px;\">\n")

                // Inner card
                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                .append("class=\"email-container\" ")
                .append("style=\"max-width:600px;background-color:#ffffff;border-radius:6px;overflow:hidden;\">\n")

                // ---- Header ----
                .append("<tr><td bgcolor=\"").append(AZUL).append("\" ")
                .append("class=\"email-header\" ")
                .append("style=\"background-color:").append(AZUL).append(";padding:").append(PAD).append(";\">\n")
                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\">\n")
                .append("<tr>\n")
                .append("<td width=\"56\" valign=\"middle\" style=\"padding-right:16px;\">\n")
                .append("<img src=\"").append(logoUrl).append("\" ")
                .append("alt=\"Logo ").append(storeName).append(" \u2014 Artesanato com Alma\" ")
                .append("width=\"56\" height=\"56\" ")
                .append("class=\"email-logo\" ")
                .append("style=\"display:block;border-radius:50%;border:2px solid ").append(DOURADO).append(";\">\n")
                .append("</td>\n")
                .append("<td valign=\"middle\">\n")
                .append("<h1 class=\"email-heading\" style=\"margin:0;color:").append(DOURADO).append(";")
                .append("font-family:").append(FONT_PRIMARY).append(";font-size:22px;font-weight:normal;")
                .append("letter-spacing:0.5px;\">")
                .append(storeName).append("</h1>\n")
                .append("</td>\n")
                .append("</tr>\n")
                .append("</table>\n")
                .append("</td></tr>\n")

                // ---- Body ----
                .append("<tr><td bgcolor=\"#ffffff\" class=\"email-body\" ")
                .append("style=\"background-color:#ffffff;padding:").append(PAD).append(";\">\n")
                .append(safeBody)
                .append("</td></tr>\n")

                // ---- Signature (optional) ----
                .append(sigSection)

                // ---- Footer ----
                .append("<tr><td bgcolor=\"").append(AZUL).append("\" ")
                .append("class=\"email-footer\" ")
                .append("style=\"background-color:").append(AZUL).append(";padding:32px 36px;text-align:center;\" ")
                .append("align=\"center\">\n")

                // Brand name (h3) — visual hierarchy first
                .append("<p style=\"margin:0 0 4px;color:").append(OFF_WHITE).append(";")
                .append("font-family:").append(FONT_PRIMARY).append(";font-size:16px;font-weight:normal;")
                .append("letter-spacing:0.5px;\">\n")
                .append(storeName).append("\n")
                .append("</p>\n")
                .append("<p style=\"margin:0 0 24px;color:").append(OFF_WHITE).append(";")
                .append("font-family:").append(FONT_SECONDARY).append(";font-size:11px;opacity:0.7;")
                .append("letter-spacing:0.3px;\">\n")
                .append("Artesanato com Alma\n")
                .append("</p>\n")

                // ---- Section divider ----
                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"60%\" ")
                .append("align=\"center\" style=\"margin:0 auto 20px;\">\n")
                .append("<tr><td style=\"border-top:1px solid rgba(247,247,244,0.2);font-size:0;line-height:0;\">&nbsp;</td></tr>\n")
                .append("</table>\n")

                // Support section — clear label
                .append("<p style=\"margin:0 0 8px;color:").append(OFF_WHITE).append(";")
                .append("font-family:").append(FONT_SECONDARY).append(";font-size:10px;font-weight:bold;")
                .append("letter-spacing:1.2px;text-transform:uppercase;opacity:0.6;\">\n")
                .append("Precisa de Ajuda?\n")
                .append("</p>\n")
                .append(buildSupportSection(safeBrand.supportEmail()))
                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"60%\" ")
                .append("align=\"center\" style=\"margin:20px auto 20px;\">\n")
                .append("<tr><td style=\"border-top:1px solid rgba(247,247,244,0.2);font-size:0;line-height:0;\">&nbsp;</td></tr>\n")
                .append("</table>\n")

                // Social section — clear label
                .append("<p style=\"margin:0 0 12px;color:").append(OFF_WHITE).append(";")
                .append("font-family:").append(FONT_SECONDARY).append(";font-size:10px;font-weight:bold;")
                .append("letter-spacing:1.2px;text-transform:uppercase;opacity:0.6;\">\n")
                .append("Siga-nos\n")
                .append("</p>\n")
                .append(buildSocialLinksRow(frontendUrl, safeBrand))

                .append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"60%\" ")
                .append("align=\"center\" style=\"margin:20px auto 16px;\">\n")
                .append("<tr><td style=\"border-top:1px solid rgba(247,247,244,0.2);font-size:0;line-height:0;\">&nbsp;</td></tr>\n")
                .append("</table>\n")

                // Legal links — center with separators
                .append("<p style=\"margin:0;font-family:").append(FONT_SECONDARY).append(";font-size:11px;\">\n")
                .append("<a href=\"").append(unsubscribeUrl).append("\" ")
                .append("style=\"color:").append(OFF_WHITE).append(";opacity:0.7;text-decoration:underline;\">")
                .append("Cancelar inscri\u00e7\u00e3o</a>\n")
                .append("<span style=\"color:").append(OFF_WHITE).append(";opacity:0.4;\">&nbsp;&bull;&nbsp;</span>\n")
                .append("<a href=\"").append(frontendUrl).append("/privacidade\" ")
                .append("style=\"color:").append(OFF_WHITE).append(";opacity:0.7;text-decoration:underline;\">")
                .append("Pol\u00edtica de Privacidade</a>\n")
                .append("<span style=\"color:").append(OFF_WHITE).append(";opacity:0.4;\">&nbsp;&bull;&nbsp;</span>\n")
                .append("<a href=\"").append(frontendUrl).append("/contato\" ")
                .append("style=\"color:").append(OFF_WHITE).append(";opacity:0.7;text-decoration:underline;\">")
                .append("Contato</a>\n")
                .append("</p>\n")
                .append("<p style=\"margin:12px 0 0;color:").append(OFF_WHITE).append(";opacity:0.5;")
                .append("font-family:").append(FONT_SECONDARY).append(";font-size:10px;\">\n")
                .append("\u00a9 ").append(Year.now().getValue())
                .append(" ").append(storeName).append(". Todos os direitos reservados.\n")
                .append("</p>\n")
                .append("</td></tr>\n")

                .append("</table>\n")
                .append("</td></tr>\n")
                .append("</table>\n")
                .append("</body>\n")
                .append("</html>\n")
                .toString();
    }

    // -----------------------------------------------------------------------
    // renderBody — type-specific inner content
    // -----------------------------------------------------------------------

    /**
     * Generates the inner body HTML for a given automation type.
     * Returns HTML with {{{placeholder}}} patterns that
     * {@code CommunicationService#sendAutomation(...)} resolves later.
     *
     * @param type    automation type
     * @param context context map (used to conditionally include elements such as tracking buttons)
     * @return body HTML (without the outer card wrapper)
     */
    public static String renderBody(final AutomationType type, final Map<String, Object> context) {
        return switch (type) {
            case ORDER_CONFIRM          -> orderConfirmBody(context);
            case ORDER_PAYMENT_CONFIRMED -> paymentConfirmedBody(context);
            case ORDER_OUT_FOR_DELIVERY -> outForDeliveryBody(context);
            case ORDER_SHIPPED          -> shippedBody(context);
            case ORDER_DELIVERED        -> deliveredBody(context);
            case ORDER_CANCELLED        -> cancelledBody(context);
            case PAYMENT_REJECTED       -> paymentRejectedBody();
            case USER_VERIFY            -> userVerifyBody(context);
            case PASSWORD_RESET         -> passwordResetBody();
            case PASSWORD_CHANGE        -> passwordChangeBody();
            case NEWSLETTER_CONFIRM     -> newsletterConfirmBody();
            case AFFILIATE_INVITE       -> affiliateInviteBody();
            case CRM_REPLY              -> crmReplyBody();
            case BLOG_COMMENT_REPLY     -> blogCommentReplyBody();
            case PRODUCT_PRICE_DROP     -> priceDropBody();
            case STAFF_ORDER_PLACED              -> staffOrderPlacedBody(context);
            case STAFF_ORDER_PAYMENT_CONFIRMED   -> staffOrderPaymentConfirmedBody(context);
            case STAFF_ORDER_SHIPPED             -> staffOrderShippedBody();
            case STAFF_ORDER_OUT_FOR_DELIVERY    -> staffOrderOutForDeliveryBody();
            case STAFF_ORDER_DELIVERED           -> staffOrderDeliveredBody();
            case STAFF_ORDER_CANCELLED           -> staffOrderCancelledBody();
            case STAFF_BLOG_COMMENT              -> staffBlogCommentBody();
            case STAFF_PRODUCT_REVIEW   -> staffProductReviewBody();
            case ADMIN_NEW_CONTACT      -> adminNewContactBody();
            // P1
            case STAFF_PAYMENT_INCONSISTENCY -> staffPaymentInconsistencyBody();
            case STAFF_ORDER_PAYMENT_UPDATE_FAILED -> staffOrderPaymentUpdateFailedBody();
            case STAFF_WEBHOOK_INVALID_SIGNATURE -> staffWebhookInvalidSignatureBody();
            case STAFF_STOCK_NEGATIVE -> staffStockNegativeBody();
            case STAFF_INVOICE_EMISSION_FAILED -> staffInvoiceEmissionFailedBody();
            case STAFF_EMAIL_DELIVERY_FAILED -> staffEmailDeliveryFailedBody();
            case STAFF_DATABASE_OR_STORAGE_UNAVAILABLE -> staffDatabaseOrStorageUnavailableBody();
            case STAFF_SECURITY_BRUTE_FORCE -> staffSecurityBruteForceBody();
            case STAFF_SECURITY_TOKEN_REUSE -> staffSecurityTokenReuseBody();
            // P2
            case STAFF_ALL_SHIPPING_PROVIDERS_FAILED -> staffAllShippingProvidersFailedBody();
            case STAFF_SHIPPING_LABEL_FAILED -> staffShippingLabelFailedBody();
            case STAFF_SHIPPING_WEBHOOK_FAILED -> staffShippingWebhookFailedBody();
            case STAFF_LOW_STOCK_ALERT -> staffLowStockAlertBody();
            case STAFF_SUBSCRIPTION_RENEWAL_FAILED -> staffSubscriptionRenewalFailedBody();
            case STAFF_SCHEDULER_FAILURE -> staffSchedulerFailureBody();
            case STAFF_RATE_LIMIT_ABUSE -> staffRateLimitAbuseBody();
            // P3
            case STAFF_METHOD_NOT_ALLOWED_SCAN -> staffMethodNotAllowedScanBody();
            case STAFF_CROSS_APP_ACCESS_ATTEMPT -> staffCrossAppAccessAttemptBody();
            case STAFF_COUPON_ABUSE -> staffCouponAbuseBody();
            case STAFF_MEDIA_NOT_FOUND -> staffMediaNotFoundBody();
            default -> fallbackBody(context);
        };
    }

    // -----------------------------------------------------------------------
    // Order bodies
    // -----------------------------------------------------------------------

    private static String orderConfirmBody(final Map<String, Object> context) {
        String trackingNote = "";
        if (hasTracking(context)) {
            trackingNote = italicNote(
                    "Seu c\u00f3digo de rastreio estar\u00e1 dispon\u00edvel aqui " +
                    "assim que o pedido for postado.");
        }
        return greeting("{{{customer_name}}}") +
                paragraph("Recebemos o seu pedido <strong>#{{{order_id}}}</strong> " +
                        "— <strong>{{{product_name}}}</strong> com sucesso! " +
                        "Assim que o pagamento for confirmado, " +
                        "iniciaremos o preparo com todo carinho.") +
                orderFinancialSummary(context) +
                orderItemsSection() +
                trackingNote +
                signatureLine(context);
    }

    private static String paymentConfirmedBody(final Map<String, Object> context) {
        return greeting("{{{customer_name}}}") +
                paragraph("Seu pagamento para o pedido <strong>#{{{order_id}}}</strong> " +
                        "foi confirmado com sucesso!") +
                orderFinancialSummary(context) +
                orderItemsSection() +
                italicNote("J\u00e1 estamos preparando tudo com muito carinho. " +
                        "Voc\u00ea receber\u00e1 atualiza\u00e7\u00f5es sobre o envio em breve.");
    }

    private static String outForDeliveryBody(final Map<String, Object> context) {
        String body = greeting("{{{customer_name}}}") +
                paragraph("\u00d3timas not\u00edcias! Seu pedido <strong>#{{{order_id}}}</strong> " +
                        "est\u00e1 saindo para entrega e deve chegar em breve. " +
                        "Prepare o cora\u00e7\u00e3o (e o espa\u00e7o na estante)!") +
                orderFinancialSummary(context) +
                orderItemsSection();
        if (hasTracking(context)) {
            body += trackingButton();
        }
        return body;
    }

    private static String shippedBody(final Map<String, Object> context) {
        String body = greeting("{{{customer_name}}}") +
                paragraph("Seu pedido <strong>#{{{order_id}}}</strong> foi postado " +
                        "e j\u00e1 est\u00e1 a caminho!") +
                orderFinancialSummary(context) +
                orderItemsSection();
        if (hasTracking(context)) {
            body += trackingButton();
        }
        return body;
    }

    private static String deliveredBody(final Map<String, Object> context) {
        return greeting("{{{customer_name}}}") +
                paragraph("Seu pedido <strong>#{{{order_id}}}</strong> " +
                        "foi entregue com sucesso!") +
                orderFinancialSummary(context) +
                orderItemsSection() +
                paragraph("Esperamos que voc\u00ea ame sua nova aquisi\u00e7\u00e3o. " +
                        "Se puder, nos conte o que achou!");
    }

    private static String cancelledBody(final Map<String, Object> context) {
        return greeting("{{{customer_name}}}") +
                paragraph("Informamos que o seu pedido <strong>#{{{order_id}}}</strong> " +
                        "foi cancelado.") +
                orderFinancialSummary(context) +
                orderItemsSection() +
                paragraph("<strong>Motivo:</strong> {{{reason}}}<br><br>" +
                        "Se voc\u00ea tiver alguma d\u00favida ou acredita " +
                        "que houve um erro, entre em contato conosco.");
    }

    private static String paymentRejectedBody() {
        return greeting("{{{customer_name}}}") +
                paragraph("Gostar\u00edamos de informar que houve um problema " +
                        "com o processamento do pagamento do seu pedido " +
                        "<strong>#{{{order_id}}}</strong>.") +
                paragraph("<strong>Status:</strong> {{{status_message}}}<br><br>" +
                        "N\u00e3o se preocupe! Seu pedido ainda est\u00e1 reservado, " +
                        "mas voc\u00ea precisar\u00e1 tentar realizar o pagamento novamente " +
                        "ou utilizar outro m\u00e9todo.") +
                retryButton("{{{checkout_link}}}") +
                italicNote("Se precisar de ajuda, entre em contato com nosso suporte.");
    }

    // -----------------------------------------------------------------------
    // Non-order bodies
    // -----------------------------------------------------------------------

    private static String userVerifyBody(final Map<String, Object> context) {
        return greeting("{{{name}}}") +
                paragraph("Obrigado por se cadastrar no " + storeName(context) + "!") +
                paragraph("Seu c\u00f3digo de verifica\u00e7\u00e3o \u00e9: " +
                        "<strong style=\"font-size:24px;color:" + DOURADO + ";\">{{{code}}}</strong>" +
                        "<br><br>Insira este c\u00f3digo no site para ativar sua conta.");
    }

    private static String passwordResetBody() {
        return greeting("{{{name}}}") +
                paragraph("Recebemos uma solicita\u00e7\u00e3o para redefinir " +
                        "a senha da sua conta.") +
                paragraph("Clique no bot\u00e3o abaixo para escolher uma nova senha:") +
                linkButton("{{{reset_link}}}", "Redefinir Minha Senha") +
                italicNote("Este link \u00e9 v\u00e1lido por 2 horas. " +
                        "Se voc\u00ea n\u00e3o solicitou esta altera\u00e7\u00e3o, ignore este e-mail.");
    }

    private static String passwordChangeBody() {
        return greeting("{{{name}}}") +
                paragraph("Este \u00e9 um aviso de seguran\u00e7a para informar " +
                        "que a senha da sua conta foi alterada recentemente.") +
                paragraph("Se foi voc\u00ea quem realizou esta altera\u00e7\u00e3o, " +
                        "n\u00e3o \u00e9 necess\u00e1rio tomar nenhuma a\u00e7\u00e3o.") +
                warningBox("Caso voc\u00ea n\u00e3o tenha solicitado esta mudan\u00e7a, " +
                        "entre em contato imediatamente com nosso suporte.");
    }

    private static String newsletterConfirmBody() {
        return greeting("{{{name}}}") +
                paragraph("Ficamos felizes em ter voc\u00ea conosco! Agora voc\u00ea " +
                        "receber\u00e1 em primeira m\u00e3o nossas novidades, " +
                        "promo\u00e7\u00f5es e conte\u00fados exclusivos.") +
                paragraph("Fique de olho na sua caixa de entrada!");
    }

    private static String affiliateInviteBody() {
        return greeting("{{{name}}}") +
                paragraph("Ficamos muito felizes em ter voc\u00ea como parte " +
                        "do nosso time de parceiros!") +
                paragraph("Para come\u00e7ar, voc\u00ea precisa definir uma senha " +
                        "para acessar seu painel exclusivo de afiliado:") +
                linkButton("{{{reset_link}}}", "Ativar Minha Conta") +
                italicNote("O seu c\u00f3digo de afiliado para cupons \u00e9: " +
                        "<strong>{{{code}}}</strong>");
    }

    private static String crmReplyBody() {
        return greeting("{{{customer_name}}}") +
                paragraph("<strong>Sua Mensagem:</strong><br>\"{{{customer_message}}}\"") +
                paragraph("<strong>Nossa Resposta:</strong><br>{{{reply_content}}}") +
                paragraph("Esperamos ter ajudado! Se precisar de mais alguma coisa, " +
                        "estamos \u00e0 disposi\u00e7\u00e3o.");
    }

    private static String blogCommentReplyBody() {
        return greeting("{{{user_name}}}") +
                paragraph("Recebemos uma resposta ao seu coment\u00e1rio no post " +
                        "<strong>{{{article_title}}}</strong>!") +
                paragraph("<strong>Seu Coment\u00e1rio:</strong><br>\"{{{comment_content}}}\"") +
                paragraph("<strong>Nossa Resposta:</strong><br>{{{reply_content}}}");
    }

    private static String priceDropBody() {
        return paragraph("Ol\u00e1 {{{customer_name}}}!") +
                buildPriceDropCard() +
                linkButton("{{{product_link}}}", "Aproveite Agora");
    }

    /**
     * Builds a product card for the PRICE_DROP template with image, name,
     * old/new prices and a discount badge at top-left.
     * Uses {{{placeholders}}} that CommunicationService resolves later.
     */
    private static String buildPriceDropCard() {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" "
                + "style=\"margin:0 0 20px;border:1px solid #e5e7eb;border-collapse:collapse;\">\n"
                // Badge
                + "<tr>\n"
                + "<td style=\"padding:12px 16px 0;\">\n"
                + "<span style=\"display:inline-block;background-color:#E74C3C;color:#ffffff;"
                + "font-size:12px;font-weight:bold;padding:4px 10px;border-radius:4px;\">"
                + "&ndash; {{{discount_percentage}}}% OFF</span>\n"
                + "</td>\n"
                + "</tr>\n"
                // Image + Name + Prices
                + "<tr>\n"
                + "<td style=\"padding:8px 16px 16px;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\">\n"
                + "<tr>\n"
                + "<td width=\"96\" style=\"padding:0 16px 0 0;vertical-align:middle;text-align:center;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"80\" height=\"80\" "
                + "style=\"table-layout:fixed;border:1px solid #e5e7eb;border-radius:4px;padding:4px;background-color:#f9fafb;\">\n"
                + "<tr><td align=\"center\" valign=\"middle\" style=\"font-size:0;line-height:0;\">\n"
                + "<img src=\"{{{product_image}}}\" "
                + "alt=\"{{{product_name}}}\" "
                + "width=\"auto\" height=\"auto\" "
                + "style=\"max-width:72px;max-height:72px;display:block;\">\n"
                + "</td></tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "<td style=\"padding:0;vertical-align:middle;\">\n"
                + "<p style=\"margin:0 0 4px;font-size:14px;font-weight:600;color:#333333;\">{{{product_name}}}</p>\n"
                + "<span style=\"font-size:13px;color:#888888;text-decoration:line-through;display:block;margin-bottom:2px;\">{{{old_price}}}</span>\n"
                + "<span style=\"font-size:18px;color:" + DOURADO + ";font-weight:bold;\">{{{new_price}}}</span>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n";
    }

    // -----------------------------------------------------------------------
    // Staff bodies
    // -----------------------------------------------------------------------

    private static String staffOrderPlacedBody(final Map<String, Object> context) {
        return paragraph("Um novo pedido foi realizado no " +
                storeName(context) + ".") +
                paragraph("<strong>ID do Pedido:</strong> #{{{order_id}}}<br>" +
                        "<strong>Cliente:</strong> {{{customer_name}}}<br>" +
                        "<strong>Total:</strong> {{{total_amount}}}") +
                staffOrderItemsSection() +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffOrderPaymentConfirmedBody(final Map<String, Object> context) {
        return paragraph("O pagamento do pedido foi confirmado no " +
                storeName(context) + ".") +
                paragraph("<strong>ID do Pedido:</strong> #{{{order_id}}}<br>" +
                        "<strong>Cliente:</strong> {{{customer_name}}}") +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffOrderShippedBody() {
        return paragraph("O pedido foi enviado ao cliente.") +
                paragraph("<strong>ID do Pedido:</strong> #{{{order_id}}}<br>" +
                        "<strong>Cliente:</strong> {{{customer_name}}}") +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffOrderOutForDeliveryBody() {
        return paragraph("O pedido saiu para entrega ao cliente.") +
                paragraph("<strong>ID do Pedido:</strong> #{{{order_id}}}<br>" +
                        "<strong>Cliente:</strong> {{{customer_name}}}") +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffOrderDeliveredBody() {
        return paragraph("O pedido foi entregue ao cliente.") +
                paragraph("<strong>ID do Pedido:</strong> #{{{order_id}}}<br>" +
                        "<strong>Cliente:</strong> {{{customer_name}}}") +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffOrderCancelledBody() {
        return paragraph("O pedido <strong>#{{{order_id}}}</strong> foi cancelado no sistema.") +
                paragraph("<strong>Cliente:</strong> {{{customer_name}}}<br>" +
                        "<strong>Motivo do Cancelamento:</strong> {{{reason}}}") +
                staffOrderItemsSection() +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    private static String staffBlogCommentBody() {
        return paragraph("Um novo coment\u00e1rio foi recebido no blog.") +
                paragraph("<strong>Artigo:</strong> {{{article_title}}}<br>" +
                        "<strong>Autor:</strong> {{{author_name}}}<br>" +
                        "<strong>Coment\u00e1rio:</strong><br>\"{{{comment_content}}}\"") +
                italicNote("Este coment\u00e1rio est\u00e1 pendente de modera\u00e7\u00e3o no dashboard.");
    }

    private static String staffProductReviewBody() {
        return paragraph("Uma nova avalia\u00e7\u00e3o de produto foi recebida.") +
                buildStaffProductCard() +
                paragraph("<strong>Cliente:</strong> {{{customer_name}}}<br>" +
                        "<strong>Nota:</strong> {{{rating}}} estrelas<br>" +
                        "<strong>Coment\u00e1rio:</strong><br>\"{{{comment_content}}}\"") +
                italicNote("Este \u00e9 um e-mail informativo autom\u00e1tico.");
    }

    /**
     * Builds a minimal product card for staff emails with square product image,
     * name and SKU inline. Smaller format (48px image) to keep staff emails compact.
     */
    private static String buildStaffProductCard() {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" "
                + "style=\"margin:0 0 16px;border:1px solid #e5e7eb;border-collapse:collapse;\">\n"
                + "<tr>\n"
                + "<td style=\"padding:12px 16px;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\">\n"
                + "<tr>\n"
                + "<td width=\"64\" style=\"padding:0 12px 0 0;vertical-align:middle;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"48\" height=\"48\" "
                + "style=\"table-layout:fixed;border:1px solid #e5e7eb;border-radius:4px;padding:4px;background-color:#f9fafb;\">\n"
                + "<tr><td align=\"center\" valign=\"middle\" style=\"font-size:0;line-height:0;\">\n"
                + "<img src=\"{{{product_image}}}\" "
                + "alt=\"{{{product_name}}}\" "
                + "width=\"auto\" height=\"auto\" "
                + "style=\"max-width:40px;max-height:40px;display:block;\">\n"
                + "</td></tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "<td style=\"padding:0;vertical-align:middle;\">\n"
                + "<p style=\"margin:0 0 2px;font-size:14px;font-weight:600;color:#1f2937;\">{{{product_name}}}</p>\n"
                + "<span style=\"font-size:11px;font-family:monospace;color:#9ca3af;\">SKU: {{{product_sku}}}</span>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n";
    }

    // -----------------------------------------------------------------------
// Staff alert bodies (P1/P2/P3)
// -----------------------------------------------------------------------

	private static String staffPaymentInconsistencyBody() {
		return paragraph("ALERTA CRÍTICO: inconsistência de pagamento detectada.") +
				paragraph("<strong>Pedido:</strong> #{{{order_id}}}<br>" +
						"<strong>Cliente:</strong> {{{customer_name}}}<br>" +
						"<strong>Valor esperado:</strong> {{{expected_amount}}}<br>" +
						"<strong>Valor recebido:</strong> {{{received_amount}}}") +
				warningBox("Ação imediata necessária: verificar pagamento e pedido.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffOrderPaymentUpdateFailedBody() {
		return paragraph("ALERTA CRÍTICO: falha ao atualizar pedido após pagamento aprovado.") +
				paragraph("<strong>Pedido:</strong> #{{{order_id}}}<br>" +
						"<strong>Cliente:</strong> {{{customer_name}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Pedido pago pode não ter sido liberado. Verifique manualmente.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffWebhookInvalidSignatureBody() {
		return paragraph("ALERTA CRÍTICO: webhook recebido com assinatura inválida.") +
				paragraph("<strong>Provider:</strong> {{{provider}}}<br>" +
						"<strong>Data ID:</strong> {{{data_id}}}<br>" +
						"<strong>IP de origem:</strong> {{{client_ip}}}") +
				warningBox("Possível tentativa de fraude/spoofing. Investigar imediatamente.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffStockNegativeBody() {
		return paragraph("ALERTA CRÍTICO: estoque negativo ou falha ao decrementar.") +
				paragraph("<strong>Variante ID:</strong> {{{variant_id}}}<br>" +
						"<strong>Estoque atual:</strong> {{{current_stock}}}<br>" +
						"<strong>Quantidade solicitada:</strong> {{{requested_qty}}}") +
				warningBox("Risco de overselling. Verificar estoque e pedidos.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffInvoiceEmissionFailedBody() {
		return paragraph("ALERTA CRÍTICO: falha na emissão de nota fiscal.") +
				paragraph("<strong>Pedido:</strong> #{{{order_id}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Obrigação legal pendente. Emitir manualmente.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffEmailDeliveryFailedBody() {
		return paragraph("ALERTA CRÍTICO: falha no envio de e-mail após múltiplas tentativas.") +
				paragraph("<strong>Destinatário:</strong> {{{recipient_masked}}}<br>" +
						"<strong>Assunto:</strong> {{{subject}}}<br>" +
						"<strong>Último erro:</strong> {{{last_error}}}") +
				warningBox("Comunicação com cliente comprometida. Verificar SMTP.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffDatabaseOrStorageUnavailableBody() {
		return paragraph("ALERTA CRÍTICO: banco de dados ou storage indisponível.") +
				paragraph("<strong>Componente:</strong> {{{component}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Sistema pode estar fora do ar. Investigar infraestrutura.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffSecurityBruteForceBody() {
		return paragraph("ALERTA CRÍTICO: brute force detectado.") +
				paragraph("<strong>Conta:</strong> {{{account_masked}}}<br>" +
						"<strong>Tentativas:</strong> {{{attempts}}}<br>" +
						"<strong>IP de origem:</strong> {{{client_ip}}}") +
				warningBox("Conta bloqueada. Verificar se é ataque coordenado.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffSecurityTokenReuseBody() {
		return paragraph("ALERTA CRÍTICO: reúso de refresh token detectado.") +
				paragraph("<strong>Usuário ID:</strong> {{{user_id}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Possível roubo de sessão. Família de tokens revogada.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffAllShippingProvidersFailedBody() {
		return paragraph("ALERTA ALTO: todos os providers de frete falharam.") +
				paragraph("<strong>CEP destino:</strong> {{{cep}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Checkout de frete bloqueado para todos os clientes.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffShippingLabelFailedBody() {
		return paragraph("ALERTA ALTO: falha ao gerar etiqueta de frete.") +
				paragraph("<strong>Pedido:</strong> #{{{order_id}}}<br>" +
						"<strong>Provider:</strong> {{{provider}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Pedido não pode ser postado. Verificar integração.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffShippingWebhookFailedBody() {
		return paragraph("ALERTA ALTO: webhook de frete não processado.") +
				paragraph("<strong>Provider:</strong> {{{provider}}}<br>" +
						"<strong>Data ID:</strong> {{{data_id}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Status de entrega pode estar desatualizado.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffLowStockAlertBody() {
		return paragraph("ALERTA ALTO: estoque baixo.") +
				paragraph("<strong>Produto:</strong> {{{product_name}}}<br>" +
						"<strong>Estoque atual:</strong> {{{current_stock}}}<br>" +
						"<strong>Limiar:</strong> {{{threshold}}}") +
				italicNote("Reabastecer para evitar ruptura de estoque.");
	}

	private static String staffSubscriptionRenewalFailedBody() {
		return paragraph("ALERTA ALTO: falha na renovação de assinatura.") +
				paragraph("<strong>Assinatura ID:</strong> {{{subscription_id}}}<br>" +
						"<strong>Cliente:</strong> {{{customer_name}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Receita recorrente em risco. Verificar pagamento.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffSchedulerFailureBody() {
		return paragraph("ALERTA ALTO: job agendado falhou.") +
				paragraph("<strong>Job:</strong> {{{job_name}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				warningBox("Manutenção/limpeza pode estar parada.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffRateLimitAbuseBody() {
		return paragraph("ALERTA ALTO: abuso de rate limit detectado.") +
				paragraph("<strong>IP:</strong> {{{client_ip}}}<br>" +
						"<strong>Endpoint:</strong> {{{endpoint}}}<br>" +
						"<strong>Tentativas:</strong> {{{attempts}}}") +
				warningBox("Possível ataque. Avaliar bloqueio de IP.") +
				italicNote("Este é um e-mail automático de alerta do sistema.");
	}

	private static String staffMethodNotAllowedScanBody() {
		return paragraph("ALERTA MÉDIO: scan de métodos não permitidos.") +
				paragraph("<strong>IP:</strong> {{{client_ip}}}<br>" +
						"<strong>Endpoint:</strong> {{{endpoint}}}<br>" +
						"<strong>Método:</strong> {{{method}}}") +
				italicNote("Monitorar; bloquear IP se persistir.");
	}

	private static String staffCrossAppAccessAttemptBody() {
		return paragraph("ALERTA MÉDIO: tentativa de acesso cross-app.") +
				paragraph("<strong>Usuário:</strong> {{{account_masked}}}<br>" +
						"<strong>App de origem:</strong> {{{source_app}}}<br>" +
						"<strong>App de destino:</strong> {{{target_app}}}") +
				italicNote("Verificar se é uso indevido de credenciais.");
	}

	private static String staffCouponAbuseBody() {
		return paragraph("ALERTA MÉDIO: abuso de cupom detectado.") +
				paragraph("<strong>Cupom:</strong> {{{coupon_code}}}<br>" +
						"<strong>Tentativas:</strong> {{{attempts}}}<br>" +
						"<strong>IP:</strong> {{{client_ip}}}") +
				italicNote("Avaliar bloqueio do cupom ou IP.");
	}

	private static String staffMediaNotFoundBody() {
		return paragraph("ALERTA MÉDIO: mídia não encontrada / upload falhou.") +
				paragraph("<strong>Recurso:</strong> {{{resource}}}<br>" +
						"<strong>Motivo:</strong> {{{reason}}}") +
				italicNote("Verificar storage e referências.");
	}

	private static String adminNewContactBody() {
        return paragraph("Uma nova mensagem foi recebida pelo formul\u00e1rio de contato.") +
                paragraph("<strong>Nome:</strong> {{{customer_name}}}<br>" +
                        "<strong>Assunto:</strong> {{{subject}}}<br>" +
                        "<strong>Mensagem:</strong><br>\"{{{customer_message}}}\"") +
                paragraph("Acesse o dashboard para responder.");
    }

    private static String fallbackBody(final Map<String, Object> context) {
        return paragraph("Ol\u00e1 {{{name}}}!<br><br>" +
                "Este \u00e9 um e-mail autom\u00e1tico do " +
                storeName(context) + ".");
    }

    // -----------------------------------------------------------------------
    // Reusable building blocks
    // -----------------------------------------------------------------------

    /** Greeting line in primary font */
    private static String greeting(final String name) {
        return "<p style=\"margin:0 0 20px;font-family:" + FONT_PRIMARY + ";color:" + AZUL
                + ";font-size:18px;\">Ol\u00e1, " + name + "!</p>\n";
    }

    /** Standard body paragraph */
    private static String paragraph(final String text) {
        return "<p style=\"margin:0 0 20px;font-family:" + FONT_SECONDARY + ";color:#333333;"
                + "font-size:14px;line-height:1.6;\">" + text + "</p>\n";
    }

    /** Italic/gray note */
    private static String italicNote(final String text) {
        return "<p style=\"margin:20px 0 0;font-family:" + FONT_SECONDARY + ";color:#888888;"
                + "font-size:12px;line-height:1.5;font-style:italic;\">" + text + "</p>\n";
    }

    /** Golden CTA link styled as a button (table-based for email clients) */
    private static String linkButton(final String url, final String label) {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"margin:24px 0;\" align=\"center\">\n"
                + "<tr>\n"
                + "<td align=\"center\" bgcolor=\"" + DOURADO + "\" "
                + "style=\"border-radius:4px;background-color:" + DOURADO + ";\">\n"
                + "<a href=\"" + url + "\" target=\"_blank\" "
                + "style=\"display:inline-block;padding:12px 32px;"
                + "font-family:" + FONT_SECONDARY + ";font-size:14px;font-weight:bold;"
                + "color:#ffffff;text-decoration:none;border-radius:4px;\">"
                + label + "</a>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n";
    }

    /** Tracking CTA — same as linkButton but with fixed label */
    private static String trackingButton() {
        return linkButton("{{{tracking_url}}}", "Rastrear Pedido");
    }

    /** Retry payment CTA */
    private static String retryButton(final String checkoutUrl) {
        return linkButton(checkoutUrl, "Tentar Novamente");
    }

    /** Order details box with gold left border */
    @SuppressWarnings("unused")
    private static String orderDetailsBox() {
        return orderFinancialSummary(null);
    }

    /**
     * Financial summary card matching the OrderDetailPage "Resumo" sidebar:
     * white background, light gray border, rows separated by spacing,
     * subtotal/shipping/discount conditional, total emphasized with top divider,
     * payment method, shipping provider, and green-box estimated delivery.
     *
     * <p>Order id is rendered ONCE in the greeting paragraph — not duplicated here.
     */
    private static String orderFinancialSummary(final Map<String, Object> context) {
        boolean hasDiscount = hasContextValue(context, "discount_amount");
        boolean hasShipping = hasContextValue(context, "shipping_amount");
        boolean hasPayment = hasContextValue(context, "payment_method_label");
        boolean hasDelivery = hasContextValue(context, "estimated_delivery");
        boolean hasProvider = hasContextValue(context, "shipping_provider_detail");

        StringBuilder html = new StringBuilder();
        // Card container — same visual language as OrderDetailPage Resumo sidebar
        html.append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                .append("style=\"background-color:#ffffff;border:1px solid #e5e7eb;")
                .append("border-radius:6px;margin:24px 0;\">\n")
                // Header — matches store "Resumo" sidebar: text-sm font-bold text-gray-800
                .append("<tr><td style=\"padding:16px 24px;background-color:#f9fafb;")
                .append("border-bottom:1px solid #e5e7eb;\">\n")
                .append("<h3 style=\"margin:0;font-family:").append(FONT_SECONDARY)
                .append(";color:#1f2937;font-size:14px;font-weight:bold;\">")
                .append("Resumo</h3>\n")
                .append("</td></tr>\n")
                // Body rows
                .append("<tr><td style=\"padding:16px 24px;\">\n")
                .append("<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
                .append("style=\"border-collapse:collapse;font-family:").append(FONT_SECONDARY)
                .append(";font-size:14px;\">\n");

                // Subtotal — text-gray-600 (#4b5563) to match store
        html.append("<tr><td style=\"padding:6px 0;color:#4b5563;\">Subtotal</td>")
                .append("<td align=\"right\" style=\"padding:6px 0;color:#4b5563;\">")
                .append("{{{subtotal_amount}}}</td></tr>\n");

        // Shipping (only if present in context) — text-gray-600
        if (hasShipping) {
            html.append("<tr><td style=\"padding:6px 0;color:#4b5563;\">")
                    .append("Frete{{{shipping_service_detail}}}</td>")
                    .append("<td align=\"right\" style=\"padding:6px 0;color:#4b5563;\">")
                    .append("{{{shipping_amount}}}</td></tr>\n");
        }

        // Discount (only if present in context) — text-green-600 font-bold (#059669)
        if (hasDiscount) {
            html.append("<tr><td style=\"padding:6px 0;color:#059669;font-weight:bold;\">")
                    .append("Desconto</td>")
                    .append("<td align=\"right\" style=\"padding:6px 0;color:#059669;font-weight:bold;\">")
                    .append("&minus; {{{discount_amount}}}</td></tr>\n");
        }

        // Total — emphasized with top border: text-gray-800 font-bold text-base (#1f2937 16px bold)
        html.append("<tr><td colspan=\"2\" style=\"padding:12px 0 0;border-top:1px solid #f3f4f6;\"></td></tr>\n")
                .append("<tr><td style=\"padding:4px 0;color:#1f2937;font-weight:bold;font-size:16px;\">")
                .append("Total</td>")
                .append("<td align=\"right\" style=\"padding:4px 0;color:#1f2937;")
                .append("font-weight:bold;font-size:16px;\">")
                .append("{{{total_amount}}}</td></tr>\n")
                .append("</table>\n");

        // Payment method — text-indigo-600 text-xs (#4f46e5 12px) to match store
        if (hasPayment) {
            html.append("<p style=\"margin:16px 0 0;padding:12px 0 0;border-top:1px solid #f3f4f6;")
                    .append("font-family:").append(FONT_SECONDARY)
                    .append(";font-size:12px;color:#4f46e5;\">")
                    .append("<span>Pagamento</span>")
                    .append("<span style=\"float:right;\">{{{payment_method_label}}}</span></p>\n");
        }

        // Shipping provider + service — text-gray-500 text-xs (#6b7280 12px) to match store
        if (hasProvider) {
            html.append("<p style=\"margin:8px 0 0;font-family:").append(FONT_SECONDARY)
                    .append(";font-size:12px;color:#6b7280;\">")
                    .append("<span>Transportadora</span>")
                    .append("<span style=\"float:right;\">{{{shipping_provider_detail}}}</span></p>\n");
        }

        html.append("</td></tr>\n</table>\n");

        // Estimated delivery date — green accent box OUTSIDE the card for emphasis
        if (hasDelivery) {
            html.append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                    .append("style=\"background-color:#f0fdf4;border:1px solid #bbf7d0;")
                    .append("border-radius:6px;margin:0 0 24px;\">\n")
                    .append("<tr><td style=\"padding:12px 16px;font-family:").append(FONT_SECONDARY)
                    .append(";font-size:13px;color:#166534;\">")
                    .append("\ud83d\ude9a <strong>Previs\u00e3o de entrega:</strong> ")
                    .append("<strong style=\"font-size:14px;\">{{{estimated_delivery}}}</strong>")
                    .append("</td></tr></table>\n");
        }

        return html.toString();
    }

    /** Warning/info box for important notices */
    private static String warningBox(final String text) {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" "
                + "style=\"background-color:#fff8e6;border:1px solid " + DOURADO
                + ";border-radius:4px;margin:20px 0;\">\n"
                + "<tr><td style=\"padding:12px 16px;font-family:" + FONT_SECONDARY
                + ";font-size:13px;color:" + AZUL + ";line-height:1.5;\">"
                + "<strong>! " + text + "</strong>"
                + "</td></tr>\n"
                + "</table>\n";
    }

    /**
     * Hidden preheader block for the inbox preview text. After the text, invisible spacers
     * (zero-width non-joiner + non-breaking space) fill the preview so Gmail and Outlook do not
     * append the beginning of the body to it.
     *
     * @param text plain inbox preview text (escaped here)
     * @return hidden HTML block placed before the visible content
     */
    private static String buildPreheader(final String text) {
        String escaped = escapeHtml(text);
        return "<div style=\"display:none;font-size:1px;color:" + OFF_WHITE
                + ";line-height:1px;max-height:0px;max-width:0px;opacity:0;"
                + "overflow:hidden;mso-hide:all;\">"
                + escaped
                + PREHEADER_SPACERS
                + "</div>\n";
    }

    /**
     * Customer support section for footer.
     *
     * @param supportEmail support e-mail address
     * @return HTML table
     */
    private static String buildSupportSection(final String supportEmail) {
        String safeEmail = escapeHtml(supportEmail);
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" align=\"center\" "
                + "style=\"margin:8px auto 8px;\">\n"
                + "<tr>\n"
                + "<td style=\"font-family:" + FONT_SECONDARY + ";font-size:11px;"
                + "color:" + OFF_WHITE + ";opacity:0.85;text-align:center;\">\n"
                + "Precisa de ajuda?<br>\n"
                + "<a href=\"mailto:" + safeEmail + "\" "
                + "style=\"color:" + DOURADO + ";text-decoration:underline;\">"
                + safeEmail + "</a>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n";
    }

    /**
     * Signature line for order emails.
     *
     * @param context e-mail data (reads {@code store_name})
     * @return HTML paragraph
     */
    private static String signatureLine(final Map<String, Object> context) {
        return paragraph("Obrigado por comprar conosco!<br><br>" +
                "Atenciosamente,<br>Equipe " + storeName(context));
    }

    /**
     * Store name for body texts: {@code store_name} from the e-mail data or the default.
     *
     * @param context e-mail data (may be null)
     * @return HTML-escaped store name
     */
    private static String storeName(final Map<String, Object> context) {
        return escapeHtml(hasContextValue(context, STORE_NAME_KEY)
                ? context.get(STORE_NAME_KEY).toString() : BrandIdentity.DEFAULT_STORE_NAME);
    }

    // -----------------------------------------------------------------------
    // Order items — customer product cards (OrderDetailPage-style)
    // -----------------------------------------------------------------------

    /**
     * Builds a vertical list of customer-facing product rows matching the
     * "Produtos Adquiridos" section on OrderDetailPage.
     * Each row shows: square product image, name, color/size, qty, and price.
     *
     * @param items order items to render
     * @return HTML table with item rows (empty string if items is null or empty)
     */
    public static String buildCustomerItemsHtml(final List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder html = new StringBuilder();
        html.append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                .append("style=\"border-collapse:collapse;\">\n");
        int size = items.size();
        for (int itemIndex = 0; itemIndex < size; itemIndex++) {
            html.append(buildCustomerItemRow(items.get(itemIndex)));
            if (itemIndex < size - 1) {
                html.append("<tr><td style=\"padding:0;border-bottom:1px solid #f3f4f6;\"></td></tr>\n");
            }
        }
        html.append("</table>\n");
        return html.toString();
    }

    /** Builds a single item row matching OrderDetailPage visual model:
     * image 64x64 with bg #f9fafb and border #e5e7eb, padding 4px around image,
     * title 14px semibold text-gray-800, details/qty 12px text-gray-400, price 14px bold text-gray-800.
     * Uses exact Tailwind colors: gray-800 = #1f2937, gray-400 = #9ca3af.
     */
    private static String buildCustomerItemRow(final OrderItem item) {
        String itemImage = item.getProductImage() != null ? item.getProductImage() : "";
        String itemName = item.getProductTitle() != null ? item.getProductTitle() : "Produto";
        String itemDetails = itemDetailsLabel(item);
        int itemQty = item.getQuantity() != null ? item.getQuantity() : 0;
        String subtotal = formatCurrency(
                item.getPrice() != null ? item.getPrice().multiply(java.math.BigDecimal.valueOf(itemQty)) : null);

        return "<tr>\n"
                + "<td style=\"padding:24px;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\">\n"
                + "<tr>\n"
                + "<td width=\"80\" style=\"padding:0 16px 0 0;vertical-align:middle;\">\n"
                + "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"64\" height=\"64\" "
                + "style=\"table-layout:fixed;border:1px solid #e5e7eb;border-radius:4px;"
                + "background-color:#f9fafb;\">\n"
                + "<tr><td align=\"center\" valign=\"middle\" "
                + "style=\"padding:4px;font-size:0;line-height:0;\">\n"
                + buildItemImageTag(itemImage, itemName)
                + "</td></tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "<td style=\"padding:0 8px;vertical-align:middle;\">\n"
                + "<p style=\"margin:0 0 2px;font-family:" + FONT_SECONDARY + ";"
                + "font-size:14px;font-weight:600;color:#1f2937;line-height:1.3;\">"
                + escapeHtml(itemName) + "</p>\n"
                + (itemDetails != null && !itemDetails.isBlank()
                        ? "<p style=\"margin:0 0 2px;font-family:" + FONT_SECONDARY + ";"
                                + "font-size:12px;color:#9ca3af;line-height:1.3;\">"
                                + escapeHtml(itemDetails) + "</p>\n"
                        : "")
                + "<p style=\"margin:0;font-family:" + FONT_SECONDARY + ";"
                + "font-size:12px;color:#9ca3af;line-height:1.3;\">Qtd: " + itemQty + "</p>\n"
                + "</td>\n"
                + "<td width=\"100\" style=\"padding:0 0 0 8px;vertical-align:middle;text-align:right;\">\n"
                + "<p style=\"margin:0;font-family:" + FONT_SECONDARY + ";"
                + "font-size:14px;font-weight:700;color:#1f2937;\">" + subtotal + "</p>\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n"
                + "</td>\n"
                + "</tr>\n";
    }

    // -----------------------------------------------------------------------
    // Order items — technical table for staff emails
    // -----------------------------------------------------------------------

    /**
     * Builds a technical items table for staff-facing emails with SKU,
     * product ID, quantity, unit price, and subtotal for each item.
     *
     * @param items order items to render
     * @return HTML table with striped rows (empty string if items is null or empty)
     */
    public static String buildStaffItemsTable(final List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder html = new StringBuilder();
        html.append("<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
                .append("style=\"margin:16px 0;border-collapse:collapse;font-size:13px;\">\n")
                .append("<thead>\n")
                .append("<tr style=\"background-color:").append(AZUL).append(";\">\n")
                .append("<th style=\"padding:8px 12px;color:#ffffff;text-align:left;font-weight:bold;\">Produto</th>\n")
                .append("<th style=\"padding:8px 12px;color:#ffffff;text-align:left;font-weight:bold;\">SKU</th>\n")
                .append("<th style=\"padding:8px 12px;color:#ffffff;text-align:center;font-weight:bold;\">Qtd</th>\n")
                .append("<th style=\"padding:8px 12px;color:#ffffff;text-align:right;font-weight:bold;\">Unit\u00e1rio</th>\n")
                .append("<th style=\"padding:8px 12px;color:#ffffff;text-align:right;font-weight:bold;\">Subtotal</th>\n")
                .append("</tr>\n")
                .append("</thead>\n")
                .append("<tbody>\n");

        for (OrderItem item : items) {
            html.append(buildStaffItemRow(item));
        }

        html.append("</tbody>\n")
                .append("</table>\n");
        return html.toString();
    }

    /** Builds a single item row for the staff table */
    private static String buildStaffItemRow(final OrderItem item) {
        String itemName = item.getProductTitle() != null ? item.getProductTitle() : "Produto";
        String sku = item.getSku() != null ? item.getSku() : "-";
        String productId = item.getProductId() != null ? item.getProductId() : "-";
        int rowQty = item.getQuantity() != null ? item.getQuantity() : 0;
        String unitPrice = formatCurrency(item.getPrice());
        String subtotal = formatCurrency(
                item.getPrice() != null ? item.getPrice().multiply(java.math.BigDecimal.valueOf(rowQty)) : null);

        return "<tr style=\"border-bottom:1px solid #e5e7eb;\">\n"
                + "<td style=\"padding:8px 12px;color:#333333;\">\n"
                + "<strong>" + escapeHtml(itemName) + "</strong>\n"
                + "<br><span style=\"color:#888888;font-size:11px;\">ID: " + escapeHtml(productId) + "</span>\n"
                + "</td>\n"
                + "<td style=\"padding:8px 12px;color:#666666;font-family:monospace;font-size:12px;\">"
                + escapeHtml(sku) + "</td>\n"
                + "<td style=\"padding:8px 12px;text-align:center;color:#333333;\">" + rowQty + "</td>\n"
                + "<td style=\"padding:8px 12px;text-align:right;color:#333333;\">" + unitPrice + "</td>\n"
                + "<td style=\"padding:8px 12px;text-align:right;color:#333333;font-weight:bold;\">"
                + subtotal + "</td>\n"
                + "</tr>\n";
    }

    // -----------------------------------------------------------------------
    // Order items — placeholder sections for renderBody
    // -----------------------------------------------------------------------

    /**
     * Section wrapper for customer order items. Renders a card container with
     * "Produtos Adquiridos" heading and the {{{order_items}}} placeholder that
     * CommunicationService substitutes with the HTML from
     * {@link #buildCustomerItemsHtml(List)}.
     */
    private static String orderItemsSection() {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" "
                + "style=\"margin:20px 0;border:1px solid #e5e7eb;border-collapse:separate;"
                + "border-radius:6px;overflow:hidden;\">\n"
                + "<tr>\n"
                + "<td style=\"padding:16px 24px;background-color:#f9fafb;border-bottom:1px solid #e5e7eb;\">\n"
                + "<h3 style=\"margin:0;font-family:" + FONT_SECONDARY + ";color:#1f2937;"
                + "font-size:14px;font-weight:bold;\">\ud83d\udce6 Produtos Adquiridos</h3>\n"
                + "</td>\n"
                + "</tr>\n"
                + "<tr>\n"
                + "<td style=\"padding:0;background-color:#ffffff;\">\n"
                + "{{{order_items}}}\n"
                + "</td>\n"
                + "</tr>\n"
                + "</table>\n";
    }

    /**
     * Section wrapper for staff order items. Renders an "Itens do Pedido"
     * heading and the {{{order_items}}} placeholder that CommunicationService
     * substitutes with the HTML from {@link #buildStaffItemsTable(List)}.
     */
    private static String staffOrderItemsSection() {
        return "<h3 style=\"margin:20px 0 12px;font-family:" + FONT_PRIMARY + ";color:" + AZUL
                + ";font-size:16px;font-weight:normal;\">Itens do Pedido</h3>\n"
                + "<div>{{{order_items}}}</div>\n";
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    /** Builds an optional signature row that sits between body and footer */
    private static String buildSignatureRow(final String signatureHtml) {
        return "<tr><td bgcolor=\"#ffffff\" style=\"background-color:#ffffff;padding:0 36px 24px;\">\n"
                + signatureHtml + "\n"
                + "</td></tr>\n";
    }

    /**
     * Builds a row of social media icon links for the email footer.
     * Uses hosted gold PNG icons (absolute URLs) because e-mail clients block
     * data URIs and SVG images.
     *
     * @param frontendUrl base URL of the store frontend that serves the icons
     * @param brand       store identity with the social links (blank links are skipped)
     * @return HTML table row with the store social icons
     */
    private static String buildSocialLinksRow(final String frontendUrl, final BrandIdentity brand) {
        String iconStyle = "display:inline-block;margin:0 8px;text-decoration:none;";
        String imgStyle  = "display:inline-block;width:20px;height:20px;";
        String iconsBaseUrl = (frontendUrl != null ? frontendUrl : "") + EMAIL_ICONS_PATH;
        StringBuilder cells = new StringBuilder();
        appendSocialCell(cells, brand.instagramUrl(), iconsBaseUrl + "instagram.png", "Instagram", iconStyle, imgStyle);
        appendSocialCell(cells, brand.tiktokUrl(), iconsBaseUrl + "tiktok.png", "TikTok", iconStyle, imgStyle);
        appendSocialCell(cells, brand.youtubeUrl(), iconsBaseUrl + "youtube.png", "YouTube", iconStyle, imgStyle);
        if (cells.length() == 0) {
            return "";
        }
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" align=\"center\" "
                + "style=\"margin:8px auto 4px;\">\n"
                + "<tr>\n"
                + cells
                + "</tr>\n"
                + "</table>\n";
    }

    /**
     * Appends a social icon cell when the link is filled in.
     *
     * @param cells     target buffer
     * @param href      social profile URL (skipped when blank)
     * @param iconUrl   absolute URL of the PNG icon
     * @param altText   accessible label
     * @param linkStyle inline style of the anchor
     * @param imgStyle  inline style of the image
     */
    private static void appendSocialCell(final StringBuilder cells, final String href, final String iconUrl,
            final String altText, final String linkStyle, final String imgStyle) {
        if (href != null && !href.isBlank()) {
            cells.append(socialIconCell(escapeHtml(href), iconUrl, altText, linkStyle, imgStyle));
        }
    }

    /**
     * Builds a single social icon cell with link and alt text.
     *
     * @param href      social profile URL
     * @param iconUrl   absolute URL of the PNG icon
     * @param altText   accessible label shown when images are blocked
     * @param linkStyle inline style of the anchor
     * @param imgStyle  inline style of the image
     * @return HTML table cell
     */
    private static String socialIconCell(
            final String href, final String iconUrl, final String altText,
            final String linkStyle, final String imgStyle) {
        return "<td style=\"padding:0 4px;\">\n"
                + "<a href=\"" + href + "\" target=\"_blank\" rel=\"noopener noreferrer\" "
                + "style=\"" + linkStyle + "\">"
                + "<img src=\"" + escapeHtml(iconUrl) + "\" alt=\"" + altText + "\" "
                + "width=\"20\" height=\"20\" style=\"" + imgStyle + "\" "
                + "border=\"0\"></a>\n"
                + "</td>\n";
    }

    /**
     * Checks whether the context contains a non-null tracking_url.
     * Used to conditionally include the tracking CTA button.
     */
    private static boolean hasTracking(final Map<String, Object> context) {
        return hasContextValue(context, "tracking_url");
    }

    /**
     * Checks whether the context map contains a non-blank value for the given key.
     * Safely handles null context and null values.
     */
    private static boolean hasContextValue(final Map<String, Object> context, final String contextKey) {
        return context != null && context.containsKey(contextKey)
                && context.get(contextKey) != null
                && !context.get(contextKey).toString().isBlank();
    }

    /** Formats a BigDecimal as Brazilian currency (R$ 99,90) */
    public static String formatCurrency(final java.math.BigDecimal value) {
        if (value == null) {
            return CURRENCY.format(java.math.BigDecimal.ZERO);
        }
        return CURRENCY.format(value);
    }

    /** Formats a BigDecimal to Brazilian price string without R$ prefix (25,47) */
    public static String formatPriceWithoutSymbol(final java.math.BigDecimal value) {
        if (value == null) {
            return "0,00";
        }
        return String.format("%,.2f", value).replace(",", "X").replace(".", ",").replace("X", ".");
    }

    /** Builds a label with color and/or size details if present */
    private static String itemDetailsLabel(final OrderItem item) {
        StringBuilder label = new StringBuilder();
        if (item.getColor() != null && !item.getColor().isBlank()) {
            label.append(item.getColor());
        }
        if (item.getSize() != null && !item.getSize().isBlank()) {
            if (!label.isEmpty()) {
                label.append(" / ");
            }
            label.append(item.getSize());
        }
        return label.toString();
    }

    /**
     * Builds the product thumbnail tag for an order item row.
     * Items without a photo get an empty 56x56 spacer instead of an
     * {@code <img src="">}, which e-mail clients render as a broken image.
     *
     * @param itemImage absolute image URL (may be blank)
     * @param itemName  product name used as alt text
     * @return HTML for the thumbnail cell content
     */
    private static String buildItemImageTag(final String itemImage, final String itemName) {
        if (itemImage == null || itemImage.isBlank()) {
            return "<div style=\"width:56px;height:56px;\">&nbsp;</div>\n";
        }
        return "<img src=\"" + escapeHtml(itemImage) + "\" "
                + "alt=\"" + escapeHtml(itemName) + "\" "
                + "width=\"56\" height=\"56\" "
                + "style=\"display:block;width:56px;height:56px;object-fit:contain;"
                + "max-width:56px;max-height:56px;\">\n";
    }

    /**
     * Minimal HTML escaping to prevent injection in email content.
     *
     * @param value raw text (may be null)
     * @return text with &amp;, &lt;, &gt; and &quot; escaped; empty string when null
     */
    public static String escapeHtml(final String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
