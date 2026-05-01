import { describe, it, expect } from 'vitest';

/**
 * Extract YouTube Video ID from various URL formats.
 * @param url The YouTube URL string.
 * @returns The 11-char video ID or null if invalid.
 */
export const getYoutubeVideoId = (url: string): string | null => {
    if (!url) return null;
    const regExp = /^.*(youtu.be\/|v\/|u\/\w\/|embed\/|watch\?v=|&v=|shorts\/)([^#&?]*).*/;
    const match = url.match(regExp);
    return (match && match[2].length === 11) ? match[2] : null;
};

interface VideoTestScenario {
    readonly description: string;
    readonly videoUrl: string;
    readonly expectedId: string | null;
}

const videoScenarios: readonly VideoTestScenario[] = [
    { description: 'URL Padrão (watch?v=)', videoUrl: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ', expectedId: 'dQw4w9WgXcQ' },
    { description: 'URL Curta (youtu.be)', videoUrl: 'https://youtu.be/dQw4w9WgXcQ', expectedId: 'dQw4w9WgXcQ' },
    { description: 'URL com Timestamp', videoUrl: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=30s', expectedId: 'dQw4w9WgXcQ' },
    { description: 'URL Shorts', videoUrl: 'https://www.youtube.com/shorts/30O2uLhO_vM', expectedId: '30O2uLhO_vM' },
    { description: 'URL Embed', videoUrl: 'https://www.youtube.com/embed/dQw4w9WgXcQ', expectedId: 'dQw4w9WgXcQ' },
    { description: 'URL sem HTTPS', videoUrl: 'www.youtube.com/watch?v=dQw4w9WgXcQ', expectedId: 'dQw4w9WgXcQ' },
    { description: 'Link Externo (Google)', videoUrl: 'https://google.com', expectedId: null },
    { description: 'Link com ID muito curto', videoUrl: 'https://youtu.be/abc', expectedId: null },
    { description: 'String Vazia', videoUrl: '', expectedId: null }
];

describe('DDT: YouTube ID Extraction', () => {
    it.each(videoScenarios)('$description -> $expectedId', ({ videoUrl, expectedId }: VideoTestScenario) => {
        expect(getYoutubeVideoId(videoUrl)).toBe(expectedId);
    });
});
