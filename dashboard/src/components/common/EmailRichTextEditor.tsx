import { useMemo, useRef, useState, useCallback } from 'react';
import { useEditor, EditorContent } from '@tiptap/react';
import { TableKit } from '@tiptap/extension-table';
import StarterKit from '@tiptap/starter-kit';
import ImageExtension from '@tiptap/extension-image';
import YoutubeExtension from '@tiptap/extension-youtube';
import LinkExtension from '@tiptap/extension-link';
import { TextStyle } from '@tiptap/extension-text-style';
import Underline from '@tiptap/extension-underline';
import Placeholder from '@tiptap/extension-placeholder';
import { Extension } from '@tiptap/core';
import { Plugin, PluginKey } from '@tiptap/pm/state';
import { Decoration, DecorationSet } from '@tiptap/pm/view';
import {
    Bold, Italic, Underline as UnderlineIcon, Strikethrough, List, ListOrdered,
    Heading1, Heading2, Heading3, Link, Image, Youtube, Table,
    Minus, Trash2, TableCellsMerge, Columns as ColumnsIcon,
    Rows as RowsIcon, CornerDownRight
} from 'lucide-react';
import { MediaService } from '../../services/MediaService';

// ---------------------------------------------------------------------------
// Custom extension that preserves email-specific HTML attributes
// ---------------------------------------------------------------------------
const EmailAttributesExtension = Extension.create({
    name: 'emailAttributes',
    addGlobalAttributes() {
        return [
            {
                types: ['paragraph', 'heading', 'table', 'tableRow', 'tableCell',
                        'tableHeader', 'image', 'textStyle'],
                attributes: {
                    style: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('style'),
                        renderHTML: (attrs) => {
                            if (!attrs.style) return {};
                            return { style: attrs.style };
                        },
                    },
                },
            },
            {
                types: ['table', 'tableRow', 'tableCell', 'tableHeader'],
                attributes: {
                    bgcolor: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('bgcolor'),
                        renderHTML: (attrs) => {
                            if (!attrs.bgcolor) return {};
                            return { bgcolor: attrs.bgcolor };
                        },
                    },
                    width: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('width'),
                        renderHTML: (attrs) => {
                            if (!attrs.width) return {};
                            return { width: attrs.width };
                        },
                    },
                    height: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('height'),
                        renderHTML: (attrs) => {
                            if (!attrs.height) return {};
                            return { height: attrs.height };
                        },
                    },
                    valign: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('valign'),
                        renderHTML: (attrs) => {
                            if (!attrs.valign) return {};
                            return { valign: attrs.valign };
                        },
                    },
                    align: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('align'),
                        renderHTML: (attrs) => {
                            if (!attrs.align) return {};
                            return { align: attrs.align };
                        },
                    },
                },
            },
            {
                types: ['table'],
                attributes: {
                    cellpadding: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('cellpadding'),
                        renderHTML: (attrs) => {
                            if (!attrs.cellpadding) return {};
                            return { cellpadding: attrs.cellpadding };
                        },
                    },
                    cellspacing: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('cellspacing'),
                        renderHTML: (attrs) => {
                            if (!attrs.cellspacing) return {};
                            return { cellspacing: attrs.cellspacing };
                        },
                    },
                    border: {
                        default: null,
                        parseHTML: (element) => element.getAttribute('border'),
                        renderHTML: (attrs) => {
                            if (!attrs.border) return {};
                            return { border: attrs.border };
                        },
                    },
                },
            },
        ];
    },
});

// ---------------------------------------------------------------------------
// Extension that highlights {{{placeholder}}} tags in the editor
// ---------------------------------------------------------------------------
const PlaceholderHighlightExtension = Extension.create({
    name: 'placeholderHighlight',
    addProseMirrorPlugins() {
        return [
            new Plugin({
                key: new PluginKey('placeholderHighlight'),
                props: {
                    decorations: state => {
                        const decorations: Decoration[] = [];
                        state.doc.descendants((node, position) => {
                            if (!node.isText) return;
                            const text = node.text || '';
                            const regex = /\{\{\{([a-zA-Z0-9_]+)\}\}\}/g;
                            let match: RegExpExecArray | null;
                            while ((match = regex.exec(text)) !== null) {
                                decorations.push(
                                    Decoration.inline(
                                        position + match.index,
                                        position + match.index + match[0].length,
                                        { class: 'email-placeholder-tag' },
                                    ),
                                );
                            }
                        });
                        return DecorationSet.create(state.doc, decorations);
                    },
                },
            }),
        ];
    },
});

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface EmailRichTextEditorProps {
    value: string;
    onChange: (_content: string) => void;
    placeholder?: string;
    label?: string;
    testId?: string;
}

// ---------------------------------------------------------------------------
// Toolbar button helper
// ---------------------------------------------------------------------------
interface ToolbarButtonProps {
    onClick: () => void;
    active?: boolean;
    disabled?: boolean;
    title: string;
    icon: React.ReactNode;
}

function ToolbarButton({ onClick, active, disabled, title, icon }: ToolbarButtonProps) {
    return (
        <button
            type="button"
            onClick={onClick}
            disabled={disabled}
            title={title}
            className={`p-2 rounded-lg transition-colors
                ${active ? 'bg-indigo-100 text-indigo-700' : 'text-gray-500 hover:bg-gray-100 hover:text-gray-700'}
                ${disabled ? 'opacity-40 cursor-not-allowed' : 'cursor-pointer'}
            `}
        >
            {icon}
        </button>
    );
}

// ---------------------------------------------------------------------------
// Separator for toolbar groups
// ---------------------------------------------------------------------------
function ToolbarSeparator() {
    return <div className="w-px h-5 bg-gray-200 mx-1" />;
}

// ---------------------------------------------------------------------------
// Main component
// ---------------------------------------------------------------------------
export function EmailRichTextEditor({ value, onChange, placeholder, testId }: EmailRichTextEditorProps) {
    const [isUploading, setIsUploading] = useState(false);
    const isProgrammaticChange = useRef(false);

    const editor = useEditor({
        extensions: [
            StarterKit.configure({
                heading: { levels: [1, 2, 3] },
            }),
            TableKit.configure({
                table: { resizable: true },
            }),
            ImageExtension.configure({
                inline: false,
                allowBase64: false,
            }),
            YoutubeExtension.configure({
                inline: false,
                controls: true,
                nocookie: true,
                width: 640,
                height: 480,
            }),
            LinkExtension.configure({
                openOnClick: false,
                HTMLAttributes: { target: '_blank', rel: 'noopener noreferrer' },
            }),
            TextStyle,
            Underline,
            Placeholder.configure({
                placeholder: placeholder || 'Escreva seu conteúdo aqui...',
            }),
            EmailAttributesExtension,
            PlaceholderHighlightExtension,
        ],
        content: value || '',
        onUpdate: ({ editor: currentEditor }) => {
            if (isProgrammaticChange.current) return;
            const html = currentEditor.getHTML();
            onChange(html);
        },
        editorProps: {
            attributes: {
                class: 'email-editor-content focus:outline-none min-h-[400px] px-6 py-4',
            },
        },
        immediatelyRender: false,
    });

    // Sync external value changes into the editor
    // (when switching templates or loading new content)
    const prevValueRef = useRef(value);
    if (editor && value !== prevValueRef.current) {
        prevValueRef.current = value;
        if (editor.getHTML() !== value) {
            isProgrammaticChange.current = true;
            editor.commands.setContent(value || '', { emitUpdate: false });
            isProgrammaticChange.current = false;
        }
    }

    // -----------------------------------------------------------------------
    // Image upload handler (same pattern as RichTextEditor)
    // -----------------------------------------------------------------------
    const imageHandler = useCallback(async () => {
        const input = document.createElement('input');
        input.setAttribute('type', 'file');
        input.setAttribute('accept', 'image/*');
        input.click();

        input.onchange = async () => {
            const file = input.files?.[0];
            if (!file || !editor) return;

            setIsUploading(true);
            try {
                const { url } = await MediaService.upload(file);
                editor.chain().focus().setImage({ src: url }).run();
            } catch (error) {
                console.error('Falha no upload de imagem no editor:', error);
            } finally {
                setIsUploading(false);
            }
        };
    }, [editor]);

    // -----------------------------------------------------------------------
    // Link handler
    // -----------------------------------------------------------------------
    const linkHandler = useCallback(() => {
        if (!editor) return;
        const previousUrl = editor.getAttributes('link').href;
        const url = window.prompt('URL do link:', previousUrl || 'https://');
        if (url === null) return;
        if (url === '') {
            editor.chain().focus().extendMarkRange('link').unsetLink().run();
            return;
        }
        editor.chain().focus().extendMarkRange('link').setLink({ href: url }).run();
    }, [editor]);

    // -----------------------------------------------------------------------
    // YouTube handler
    // -----------------------------------------------------------------------
    const youtubeHandler = useCallback(() => {
        if (!editor) return;
        const url = window.prompt('URL do vídeo YouTube:', 'https://youtube.com/watch?v=');
        if (!url) return;
        editor.chain().focus().setYoutubeVideo({ src: url }).run();
    }, [editor]);

    // -----------------------------------------------------------------------
    // Insert table
    // -----------------------------------------------------------------------
    const insertTableHandler = useCallback(() => {
        if (!editor) return;
        editor.chain().focus().insertTable({ rows: 3, cols: 3, withHeaderRow: true }).run();
    }, [editor]);

    // -----------------------------------------------------------------------
    // Toolbar rendering
    // -----------------------------------------------------------------------
    const toolbar = useMemo(() => {
        if (!editor) return null;

        const buttons = [
            // Headings
            { group: [
                { action: () => editor.chain().focus().toggleHeading({ level: 1 }).run(),
                  active: editor.isActive('heading', { level: 1 }), title: 'Título 1',
                  icon: <Heading1 size={18} /> },
                { action: () => editor.chain().focus().toggleHeading({ level: 2 }).run(),
                  active: editor.isActive('heading', { level: 2 }), title: 'Título 2',
                  icon: <Heading2 size={18} /> },
                { action: () => editor.chain().focus().toggleHeading({ level: 3 }).run(),
                  active: editor.isActive('heading', { level: 3 }), title: 'Título 3',
                  icon: <Heading3 size={18} /> },
            ]},
            // Text formatting
            { group: [
                { action: () => editor.chain().focus().toggleBold().run(),
                  active: editor.isActive('bold'), title: 'Negrito',
                  icon: <Bold size={18} /> },
                { action: () => editor.chain().focus().toggleItalic().run(),
                  active: editor.isActive('italic'), title: 'Itálico',
                  icon: <Italic size={18} /> },
                { action: () => editor.chain().focus().toggleUnderline().run(),
                  active: editor.isActive('underline'), title: 'Sublinhado',
                  icon: <UnderlineIcon size={18} /> },
                { action: () => editor.chain().focus().toggleStrike().run(),
                  active: editor.isActive('strike'), title: 'Riscado',
                  icon: <Strikethrough size={18} /> },
            ]},
            // Lists
            { group: [
                { action: () => editor.chain().focus().toggleBulletList().run(),
                  active: editor.isActive('bulletList'), title: 'Lista',
                  icon: <List size={18} /> },
                { action: () => editor.chain().focus().toggleOrderedList().run(),
                  active: editor.isActive('orderedList'), title: 'Lista Ordenada',
                  icon: <ListOrdered size={18} /> },
            ]},
            // Links + Media
            { group: [
                { action: linkHandler,
                  active: editor.isActive('link'), title: 'Link',
                  icon: <Link size={18} /> },
                { action: imageHandler,
                  active: false, title: isUploading ? 'Enviando...' : 'Imagem',
                  icon: <Image size={18} /> },
                { action: youtubeHandler,
                  active: false, title: 'YouTube',
                  icon: <Youtube size={18} /> },
            ]},
            // Table controls
            { group: [
                { action: insertTableHandler,
                  active: editor.isActive('table'), title: 'Inserir Tabela',
                  icon: <Table size={18} /> },
            ]},
            // When table is active, show row/column controls
            ...(editor.isActive('table') ? [{
                group: [
                    { action: () => editor.chain().focus().addRowAfter().run(),
                      active: false, title: 'Adicionar Linha Abaixo',
                      icon: <CornerDownRight size={18} /> },
                    { action: () => editor.chain().focus().addColumnAfter().run(),
                      active: false, title: 'Adicionar Coluna à Direita',
                      icon: <ColumnsIcon size={18} /> },
                    { action: () => editor.chain().focus().deleteRow().run(),
                      active: false, title: 'Remover Linha',
                      icon: <RowsIcon size={18} /> },
                    { action: () => editor.chain().focus().deleteColumn().run(),
                      active: false, title: 'Remover Coluna',
                      icon: <Minus size={18} /> },
                    { action: () => editor.chain().focus().mergeCells().run(),
                      active: false, title: 'Mesclar Células',
                      icon: <TableCellsMerge size={18} /> },
                    { action: () => editor.chain().focus().deleteTable().run(),
                      active: false, title: 'Remover Tabela',
                      icon: <Trash2 size={18} /> },
                ],
            }] : []),
        ];

        return (
            <div className="flex flex-wrap items-center gap-1 px-4 py-3 border-b bg-white rounded-t-2xl"
                 role="toolbar" aria-label="Formatação de email">
                {buttons.map((section, sectionIndex) => (
                    <div key={sectionIndex} className="flex items-center gap-1">
                        {sectionIndex > 0 && <ToolbarSeparator />}
                        {section.group.map((button, btnIndex) => (
                            <ToolbarButton key={`${sectionIndex}-${btnIndex}`}
                                onClick={button.action}
                                active={button.active}
                                title={button.title}
                                icon={button.icon} />
                        ))}
                    </div>
                ))}
            </div>
        );
    }, [editor, isUploading, imageHandler, linkHandler, youtubeHandler, insertTableHandler]);

    if (!editor) {
        return (
            <div className="flex items-center justify-center h-[400px] bg-gray-50 rounded-2xl border text-gray-400 text-sm">
                Carregando editor...
            </div>
        );
    }

    return (
        <div
            className="bg-white border rounded-2xl overflow-hidden"
            data-testid={testId || 'email-rich-text-editor'}
        >
            {toolbar}
            <div className="bg-white">
                <EditorContent editor={editor} />
            </div>
        </div>
    );
}
