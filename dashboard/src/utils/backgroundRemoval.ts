/**
 * Utilitários de remoção de fundo client-side (browser do admin).
 *
 * A inferência roda 100% no browser via @imgly/background-removal (ONNX/WASM),
 * de modo que o VPS não gasta CPU/RAM. A lib pesada é carregada via import()
 * dinâmico apenas quando o editor é aberto, mantendo o bundle inicial leve.
 */

/** Callback de progresso do download/processamento do modelo (0..1 por etapa). */
export type RemovalProgress = (stageKey: string, current: number, total: number) => void;

/**
 * Remove o fundo de uma imagem, retornando um PNG com fundo TRANSPARENTE.
 * Carrega a lib sob demanda (import dinâmico).
 *
 * @param source    blob/arquivo da imagem original.
 * @param onProgress callback opcional de progresso (download do modelo + inferência).
 * @returns blob PNG com canal alfa (fundo transparente).
 */
export async function removeImageBackground(source: Blob, onProgress?: RemovalProgress): Promise<Blob> {
    const { removeBackground } = await import('@imgly/background-removal');
    return removeBackground(source, {
        output: { format: 'image/png' },
        progress: onProgress,
    });
}

/**
 * Resolve o blob editável da mídia: prefere o File já em memória (upload diferido);
 * caso contrário busca a URL remota como blob (evita "taint" do canvas em imagem já salva).
 *
 * @param file arquivo local pendente de upload, se houver.
 * @param url  URL exibível da imagem (objectURL ou remota já resolvida por getImageUrl).
 * @returns blob da imagem original.
 */
export async function resolveSourceBlob(file: File | undefined, url: string): Promise<Blob> {
    if (file) return file;
    const response = await fetch(url);
    if (!response.ok) throw new Error(`Falha ao carregar a imagem (HTTP ${response.status})`);
    return response.blob();
}

/**
 * Calcula dimensões limitadas a maxSide preservando proporção (função pura, testável).
 *
 * @param width   largura original.
 * @param height  altura original.
 * @param maxSide maior lado permitido.
 * @returns dimensões ajustadas (iguais às originais se já couberem).
 */
export function clampDimensions(width: number, height: number, maxSide: number): { width: number; height: number } {
    const largest = Math.max(width, height);
    if (largest <= maxSide || largest === 0) return { width, height };
    const scale = maxSide / largest;
    return { width: Math.round(width * scale), height: Math.round(height * scale) };
}

/**
 * Compõe um blob com fundo transparente sobre um canvas branco do mesmo tamanho.
 * É isso que transforma "fundo removido" em "fundo branco" pedido pelo produto.
 *
 * @param transparentBlob PNG com canal alfa.
 * @returns canvas com a imagem sobre fundo branco sólido.
 */
export async function compositeOnWhite(transparentBlob: Blob): Promise<HTMLCanvasElement> {
    const bitmap = await createImageBitmap(transparentBlob);
    const canvas = document.createElement('canvas');
    canvas.width = bitmap.width;
    canvas.height = bitmap.height;
    const context = canvas.getContext('2d');
    if (!context) throw new Error('Canvas 2D indisponível neste navegador.');
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(bitmap, 0, 0);
    bitmap.close?.();
    return canvas;
}

/**
 * Converte um canvas em File para reaproveitar o pipeline de upload existente
 * (ProductService.uploadImage → backend aplica marca d'água + WebP da Fase 2).
 *
 * @param canvas   canvas de origem.
 * @param fileName nome do arquivo resultante.
 * @param type     mime de saída (default PNG para preservar bordas do recorte).
 * @returns File pronto para upload diferido.
 */
export function canvasToFile(canvas: HTMLCanvasElement, fileName: string, type = 'image/png'): Promise<File> {
    return new Promise((resolve, reject) => {
        canvas.toBlob((blob) => {
            if (!blob) {
                reject(new Error('Falha ao gerar a imagem do canvas.'));
                return;
            }
            resolve(new File([blob], fileName, { type }));
        }, type);
    });
}
