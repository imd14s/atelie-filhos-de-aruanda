import ReactQuill, { Quill } from 'react-quill-new';
import 'react-quill-new/dist/quill.snow.css';

// Interface estrita para a base do Quill Blot
interface QuillBlotConstructor {
    new(...args: unknown[]): { setAttribute: (name: string, value: string) => void };
    create(url: string | { url: string }): HTMLElement;
    blotName: string;
    tagName: string;
    scope: number;
}

const VideoBlotBase = (Quill.import('formats/video') as unknown) as QuillBlotConstructor;

import { normalizeYoutubeUrl } from '../../utils/videoUtils';

/**
 * Extende o Blot de Vídeo padrão para suportar atributos complexos de iframe (YouTube).
 */
class CustomVideoBlot extends VideoBlotBase {
    static blotName = 'video';
    static tagName = 'iframe';
    static scope = VideoBlotBase.scope;

    static create(value: string | { url: string }): HTMLElement {
        const rawUrl = typeof value === 'string' ? value : value.url;
        const url = normalizeYoutubeUrl(rawUrl);
        const node = VideoBlotBase.create(url);

        node.setAttribute('frameborder', '0');
        node.setAttribute('allowfullscreen', 'true');
        node.setAttribute('allow', 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share');
        node.setAttribute('width', '100%');
        node.setAttribute('height', 'auto');
        node.setAttribute('style', 'aspect-ratio: 16/9; width: 100%; border-radius: 12px; margin: 1.5rem 0; box-shadow: 0 4px 12px rgba(0,0,0,0.05);');

        return node;
    }

    static value(node: HTMLElement): string | null {
        return node.getAttribute('src');
    }
}

// Registro explícito vinculando ao formato 'video'
Quill.register({ 'formats/video': CustomVideoBlot }, true);

interface RichTextEditorProps {
    value: string;
    onChange: (content: string) => void;
    placeholder?: string;
    label?: string;
    testId?: string;
}

const modules = {
    toolbar: [
        [{ 'header': [1, 2, 3, false] }],
        ['bold', 'italic', 'underline', 'strike'],
        [{ 'list': 'ordered' }, { 'list': 'bullet' }],
        ['link', 'image', 'video'],
        ['clean']
    ],
    clipboard: {
        matchVisual: false,
        matchers: [
            ['a', (node: HTMLElement, delta: unknown) => {
                const url = node.getAttribute('href');
                if (url && (url.includes('youtube.com') || url.includes('youtu.be'))) {
                    const Delta = Quill.import('delta');
                    // Retorna apenas o vídeo, substituindo TODO o conteúdo do link (evita duplicação de texto)
                    return new Delta().insert({ video: url });
                }
                return delta;
            }]
        ]
    }
};

const formats = [
    'header',
    'bold', 'italic', 'underline', 'strike',
    'list',
    'link', 'image', 'video'
];

/**
 * Editor de texto rico baseado no React Quill.
 * Suporta cabeçalhos, formatação básica, listas, links, imagens e vídeos incorporados.
 */
export function RichTextEditor({ value, onChange, placeholder, testId }: RichTextEditorProps) {
    const handleChange = (content: string) => {
        // Converte &nbsp; em espaços normais para permitir quebras de linha naturais
        const sanitized = content.replace(/&nbsp;/g, ' ');
        onChange(sanitized);
    };

    return (
        <div className="gmail-editor-container" data-testid={testId}>
            <ReactQuill
                theme="snow"
                value={value}
                onChange={handleChange}
                modules={modules}
                formats={formats}
                placeholder={placeholder || 'Escreva seu conteúdo aqui...'}
            />
        </div>
    );
}
