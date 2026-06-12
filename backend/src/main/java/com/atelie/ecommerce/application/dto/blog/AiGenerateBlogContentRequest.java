package com.atelie.ecommerce.application.dto.blog;

/**
 * Entrada para gerar/melhorar o título e o artigo de um post de blog via IA.
 * Diferente do produto, a geração parte apenas do título (sem imagem); o conteúdo
 * atual é opcional e, quando enviado, é melhorado preservando suas imagens.
 *
 * @param title          título atual informado pelo admin (base da geração).
 * @param content        conteúdo atual do artigo (HTML; pode conter `<img>`), opcional.
 * @param instrucaoExtra instrução pontual opcional para esta geração.
 */
public record AiGenerateBlogContentRequest(String title, String content, String instrucaoExtra) {
}
