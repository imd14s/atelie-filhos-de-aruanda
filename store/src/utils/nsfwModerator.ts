import type { NSFWJS } from 'nsfwjs';

let modelPromise: Promise<NSFWJS> | null = null;

/**
 * Loads the NSFW model once, dynamically importing heavy dependencies.
 */
export const loadModel = async (): Promise<NSFWJS> => {
    if (!modelPromise) {
        // Carregamento dinâmico para evitar triplicar o tamanho do bundle inicial
        const [nsfwjs, tensorFlow] = await Promise.all([
            import('nsfwjs'),
            import('@tensorflow/tfjs')
        ]);

        // Necessário para evitar problemas com webgl em alguns ambientes
        await tensorFlow.ready();
        
        // Carrega modelos localmente para evitar latência de rede externa
        modelPromise = nsfwjs.load('/models/');
    }
    return modelPromise;
};

export interface ModerationResult {
    safe: boolean;
    reason: string | null;
    predictions: Record<string, number>;
}

/**
 * Classifies an image and returns whether it's safe.
 * Blocks if Porn or Hentai > threshold.
 */
export const isSafeImage = async (
    imageElement: HTMLImageElement | HTMLCanvasElement | ImageData,
    threshold: number = 0.6
): Promise<ModerationResult> => {
    const model = await loadModel();
    const predictions = await model.classify(imageElement);

    // Predictions are sorted by probability
    const results: Record<string, number> = {};
    predictions.forEach((prediction: { className: string; probability: number }) => {
        results[prediction.className] = prediction.probability;
    });

    const isUnsafe = results['Porn'] > threshold || results['Hentai'] > threshold;

    return {
        safe: !isUnsafe,
        reason: isUnsafe ? 'A imagem contém conteúdo inadequado e não pode ser enviada.' : null,
        predictions: results
    };
};

/**
 * Helper to convert a File to an HTMLImageElement
 */
export const fileToImage = (file: File | Blob): Promise<HTMLImageElement> => {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = (event) => {
            const image = new Image();
            image.onload = () => resolve(image);
            image.onerror = reject;
            if (event.target?.result) {
                image.src = event.target.result as string;
            } else {
                reject(new Error('Falha ao ler resultado do arquivo'));
            }
        };
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
};
