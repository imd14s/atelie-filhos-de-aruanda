package com.atelie.ecommerce.application.dto.catalog.product;

/**
 * Entrada para gerar/melhorar título e descrição via IA. A imagem de capa vai em
 * base64 (resolvida no frontend a partir do arquivo local ou da URL), evitando
 * depender de um produto já salvo.
 *
 * @param title         título atual.
 * @param description   descrição atual (HTML; pode conter `<img>`).
 * @param imageBase64   imagem de capa em base64 (sem o prefixo data:), opcional.
 * @param imageMimeType mime da imagem, opcional.
 * @param instrucaoExtra instrução pontual opcional para esta geração.
 */
public record AiGenerateContentRequest(String title, String description, String imageBase64, String imageMimeType,
		String instrucaoExtra) {
}
