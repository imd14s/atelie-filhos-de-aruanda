/**
 * Normaliza URLs do YouTube para o formato de embed.
 * Suporta formatos: watch?v=, youtu.be/, shorts/, embed/, etc.
 * 
 * @param url A URL original do vídeo.
 * @returns A URL formatada para embed ou a original se não for reconhecida.
 */
export const normalizeYoutubeUrl = (url: string): string => {
    if (!url) return url;
    
    // Regex robusto para capturar ID de 11 caracteres do YouTube
    const regExp = /^.*(youtu.be\/|v\/|u\/\w\/|embed\/|watch\?v=|&v=|shorts\/)([^#&?]*).*/;
    const match = url.match(regExp);
    
    if (match && match[2].length === 11) {
        return `https://www.youtube.com/embed/${match[2]}`;
    }
    
    // Fallback: se a URL for "www.youtube.com/watch..." sem protocolo
    if (url.includes('youtube.com') && !url.includes('://')) {
        return normalizeYoutubeUrl(`https://${url}`);
    }
    
    return url;
};
