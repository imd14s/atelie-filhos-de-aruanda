import type { NSFWJS } from 'nsfwjs';

let modelPromise: Promise<NSFWJS> | null = null;

/**
 * Loads the NSFW model once, dynamically importing heavy dependencies.
 */
export const loadModel = async (): Promise<NSFWJS> => {
    if (!modelPromise) {
        // Carregamento dinâmico para evitar triplicar o tamanho do bundle inicial
        const [nsfwjs, tf] = await Promise.all([
            import('nsfwjs'),
            import('@tensorflow/tfjs')
        ]);

        // Necessário para evitar problemas com webgl em alguns ambientes
        await tf.ready();
        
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
    predictions.forEach((p: { className: string; probability: number }) => {
        results[p.className] = p.probability;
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
        reader.onload = (e) => {
            const img = new Image();
            img.onload = () => resolve(img);
            img.onerror = reject;
            if (e.target?.result) {
                img.src = e.target.result as string;
            } else {
                reject(new Error('Failed to read file target result'));
            }
        };
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
};
