import ReactQuill from 'react-quill-new';
import 'react-quill-new/dist/quill.snow.css';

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
        ['link', 'image'],
        ['clean']
    ],
};

const formats = [
    'header',
    'bold', 'italic', 'underline', 'strike',
    'list',
    'link', 'image'
];

export function RichTextEditor({ value, onChange, placeholder, testId }: RichTextEditorProps) {
    return (
        <div className="gmail-editor-container" data-testid={testId}>
            {/* Adicionamos um elemento invisível ou usamos o container para garantir que o teste encontre o campo */}
            <ReactQuill
                theme="snow"
                value={value}
                onChange={onChange}
                modules={modules}
                formats={formats}
                placeholder={placeholder || 'Escreva sua mensagem aqui...'}
            />
        </div>
    );
}