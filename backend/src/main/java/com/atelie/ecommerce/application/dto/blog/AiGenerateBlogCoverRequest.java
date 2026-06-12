package com.atelie.ecommerce.application.dto.blog;

/**
 * Entrada para gerar a imagem de capa de um artigo de blog via IA (Imagen), a
 * partir do título + conteúdo do artigo + pré-prompt de capa configurado.
 *
 * @param title          título do artigo (base da geração da imagem).
 * @param content        conteúdo do artigo (HTML; opcional). É convertido em texto
 *                       e truncado pelo fim para não estourar o limite do Imagen.
 * @param instrucaoExtra instrução pontual opcional para esta geração.
 */
public record AiGenerateBlogCoverRequest(String title, String content, String instrucaoExtra) {
}
