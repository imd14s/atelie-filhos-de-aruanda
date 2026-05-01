import { describe, it, expect } from '@jest/globals';
import { normalizeYoutubeUrl } from '../../../utils/videoUtils';

interface VideoNormalizationScenario {
    readonly description: string;
    readonly input: string;
    readonly expected: string;
}

const scenarios: readonly VideoNormalizationScenario[] = [
    {
        description: 'URL Padrão Desktop',
        input: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ',
        expected: 'https://www.youtube.com/embed/dQw4w9WgXcQ'
    },
    {
        description: 'URL Curta Mobile (youtu.be)',
        input: 'https://youtu.be/dQw4w9WgXcQ',
        expected: 'https://www.youtube.com/embed/dQw4w9WgXcQ'
    },
    {
        description: 'URL Shorts',
        input: 'https://www.youtube.com/shorts/30O2uLhO_vM',
        expected: 'https://www.youtube.com/embed/30O2uLhO_vM'
    },
    {
        description: 'URL com parâmetros extras (time)',
        input: 'https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=30s',
        expected: 'https://www.youtube.com/embed/dQw4w9WgXcQ'
    },
    {
        description: 'URL já no formato Embed',
        input: 'https://www.youtube.com/embed/dQw4w9WgXcQ',
        expected: 'https://www.youtube.com/embed/dQw4w9WgXcQ'
    },
    {
        description: 'URL sem protocolo (auto-fix)',
        input: 'www.youtube.com/watch?v=dQw4w9WgXcQ',
        expected: 'https://www.youtube.com/embed/dQw4w9WgXcQ'
    },
    {
        description: 'Link não-YouTube (noop)',
        input: 'https://google.com',
        expected: 'https://google.com'
    },
    {
        description: 'String vazia',
        input: '',
        expected: ''
    }
];

describe('DDT: Video Utility Normalization', () => {
    it.each(scenarios)('$description', ({ input, expected }) => {
        expect(normalizeYoutubeUrl(input)).toBe(expected);
    });
});
