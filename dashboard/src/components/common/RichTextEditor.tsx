import { useCallback, useMemo, useRef } from 'react';
import ReactQuill, { Quill } from 'react-quill-new';
import 'react-quill-new/dist/quill.snow.css';

import { resolveImageUploader, type ImageUploadMode } from '../../utils/imageUploadMode';

// Interface estrita para a base do Quill Blot
interface QuillBlotConstructor {
  new(..._args: unknown[]): { setAttribute: (_name: string, _value: string) => void };
  create(_url: string | { url: string }): HTMLElement;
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
  onChange: (_content: string) => void;
  placeholder?: string;
  label?: string;
  testId?: string;
  /** `plain` salva sem logo e sem remoção de fundo (usado pelo blog). */
  imageUpload?: ImageUploadMode;
}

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
export function RichTextEditor({ value, onChange, placeholder, testId, imageUpload = 'branded' }: RichTextEditorProps) {
    const quillRef = useRef<ReactQuill>(null);

    // Handler customizado para o botão "image" da toolbar. O Quill default lê
    // o arquivo como base64 e embute no HTML — isso quebra dois invariantes:
    // (1) o backend strip-a <img src="data:..."> na sanitização; (2) o arquivo
    // nunca vira asset físico em /uploads. Aqui fazemos upload pelo serviço
    // escolhido (com logo por padrão, sem logo no blog) e inserimos a URL real.
    const imageHandler = useCallback(() => {
        const uploader = resolveImageUploader(imageUpload);
        const input = document.createElement('input');
        input.setAttribute('type', 'file');
        input.setAttribute('accept', 'image/*');
        input.click();

        input.onchange = async () => {
            const file = input.files?.[0];
            if (!file) return;

            const editor = quillRef.current?.getEditor();
            if (!editor) return;

            const range = editor.getSelection(true);
            // Insere um placeholder textual enquanto faz upload — evita UI travada
            // sem feedback. Substituímos pelo <img> assim que o upload terminar.
            const placeholderText = '[enviando imagem...]';
            editor.insertText(range.index, placeholderText, 'user');

            try {
                const { url } = await uploader.upload(file);
                editor.deleteText(range.index, placeholderText.length, 'user');
                editor.insertEmbed(range.index, 'image', url, 'user');
                editor.setSelection(range.index + 1, 0, 'user');
            } catch (error) {
                console.error('Falha no upload de imagem do editor:', error);
                editor.deleteText(range.index, placeholderText.length, 'user');
                editor.insertText(range.index, '[falha no upload]', 'user');
            }
        };
    }, [imageUpload]);

    const modules = useMemo(() => ({
        toolbar: {
            container: [
                [{ 'header': [1, 2, 3, false] }],
                ['bold', 'italic', 'underline', 'strike'],
                [{ 'list': 'ordered' }, { 'list': 'bullet' }],
                ['link', 'image', 'video'],
                ['clean']
            ],
            handlers: {
                image: imageHandler
            }
        },
        clipboard: {
            matchVisual: false,
            matchers: [
                ['a', (node: HTMLElement, _delta: unknown) => {
                    const url = node.getAttribute('href');
                    if (url && (url.includes('youtube.com') || url.includes('youtu.be'))) {
                        const Delta = Quill.import('delta');
                        return new Delta().insert({ video: url });
                    }
                    return _delta;
                }]
            ]
        }
}), [imageHandler]);

    return (
        <div className="gmail-editor-container" data-testid={testId}>
            <ReactQuill
                ref={quillRef}
                theme="snow"
                value={value}
                onChange={(content: string) => {
                    const cleaned = content
                        .replace(/[\u200B-\u200D\uFEFF]/g, '')
                        .replace(/\u00A0/g, ' ');
                    onChange(cleaned);
                }}
                modules={modules}
                formats={formats}
                placeholder={placeholder || 'Escreva seu conteúdo aqui...'}
            />
        </div>
    );
}
