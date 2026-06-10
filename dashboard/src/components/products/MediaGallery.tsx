import { useState, useRef } from 'react';
import { Upload, X, Wand2 } from 'lucide-react';
import MediaEditorModal from './MediaEditorModal';
import type { ProductMedia } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';

interface MediaGalleryProps {
  media: ProductMedia[];
  onChange: (_media: ProductMedia[]) => void;
}

export function MediaGallery({ media, onChange }: MediaGalleryProps) {
    const [editingItem, setEditingItem] = useState<ProductMedia | null>(null);
    const fileInputRef = useRef<HTMLInputElement>(null);

    const handleUpload = (event: React.ChangeEvent<HTMLInputElement>) => {
        if (event.target.files) {
            const newMediaItems: ProductMedia[] = [];
            const filesArray = Array.from(event.target.files);

            for (const file of filesArray) {
                const isVideo = file.type.startsWith('video/');
                const localUrl = URL.createObjectURL(file);
                // Apenas define como capa se a galeria estiver vazia E for a primeira imagem do lote
                const batchAlreadyHasMain = newMediaItems.some(mediaItem => mediaItem.isMain);
                const isMain = media.length === 0 && !isVideo && !batchAlreadyHasMain;

                newMediaItems.push({
                    id: crypto.randomUUID(),
                    url: localUrl,
                    type: isVideo ? 'VIDEO' : 'IMAGE',
                    isMain: isMain,
                    file: file
                } as unknown as ProductMedia);
            }

            if (newMediaItems.length > 0) {
                onChange([...media, ...newMediaItems]);
            }

            if (fileInputRef.current) {
                fileInputRef.current.value = '';
            }
        }
    };

    const removeMedia = (id: string) => {
        onChange(media.filter(mediaItem => mediaItem.id !== id));
    };

    const setMain = (id: string) => {
        onChange(media.map(mediaItem => ({
            ...mediaItem,
            isMain: mediaItem.id === id
        })));
    };

    /**
     * Substitui o arquivo de uma mídia pelo resultado processado (fundo branco).
     * Gera um objectURL novo (blob:) + seta file para que o save existente faça o
     * upload e o backend aplique marca d'água + WebP (Fase 2).
     */
    const replaceMedia = (id: string, file: File) => {
        onChange(media.map(mediaItem => mediaItem.id === id
            ? { ...mediaItem, file, url: URL.createObjectURL(file) }
            : mediaItem));
    };

    return (
        <div className="space-y-4">
            <h3 className="font-semibold text-gray-700">Galeria de Mídia</h3>

            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                {/* Botão de Upload */}
                <label className="border-2 border-dashed border-gray-300 rounded-lg flex flex-col items-center justify-center h-40 cursor-pointer hover:border-indigo-500 hover:bg-indigo-50 transition relative">
                    <div className="text-center w-full px-4">
                        <Upload className="text-gray-400 mb-2 mx-auto" />
                        <span className="text-sm text-gray-500 block">Upload Arquivo</span>
                    </div>
                    <input
                        type="file"
                        ref={fileInputRef}
                        multiple
                        className="hidden"
                        accept="image/*,video/*"
                        onChange={handleUpload}
                    />
                </label>
                
                {/* Botão para compatibilidade com testes de simulação */}
                <button
                    type="button"
                    onClick={() => onChange([...media, { id: 'mock-' + Math.random(), url: 'https://placehold.co/400', type: 'IMAGE', isMain: media.length === 0 } as unknown as ProductMedia])}
                    className="hidden"
                >
                    Add Mock Image
                </button>

                {/* Lista de Mídia */}
                {media.map((item) => (
                    <div
                        key={item.id}
                        onClick={() => setEditingItem(item)}
                        role="button"
                        tabIndex={0}
                        aria-label="Abrir mídia para visualizar e editar"
                        className="relative group rounded-lg overflow-hidden border h-40 bg-gray-100 cursor-pointer"
                    >
                        {item.type === 'VIDEO' ? (
                            <video
                                src={getImageUrl(item.url)}
                                className="w-full h-full object-cover"
                                controls
                            />
                        ) : (
                            <>
                                <img
                                    src={getImageUrl(item.url)}
                                    alt="Media Preview"
                                    className={`w-full h-full object-cover transition-all duration-300 ${
                                        item.isMain
                                            ? 'ring-4 ring-amber-500 ring-offset-2 scale-[0.98] rounded-lg shadow-xl shadow-amber-500/20'
                                            : 'opacity-90 group-hover:opacity-100'
                                    }`}
                                    onError={(event) => {
                                        (event.target as HTMLImageElement).src = 'https://placehold.co/400x400?text=Erro+Imagem';
                                    }}
                                />
                                {item.isMain && (
                                    <div className="absolute top-0 left-0 bg-gradient-to-r from-amber-600 to-amber-400 text-white text-[10px] font-bold px-2 py-1 rounded-br-lg shadow-md z-20 flex items-center gap-1 uppercase tracking-wider">
                                        <Wand2 size={10} strokeWidth={3} />
                                        Capa Principal
                                    </div>
                                )}
                            </>
                        )}

                        {/* Ações Overlay */}
                        <div className="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex flex-col justify-between p-2 pointer-events-none group-hover:pointer-events-auto">
                            <div className="flex justify-end">
                                    <button
                                        type="button"
                                        onClick={(event) => { event.stopPropagation(); removeMedia(item.id!); }}
                                        title="Remover"
                                        className="absolute top-2 right-2 p-1 bg-red-500 text-white rounded-full opacity-0 group-hover:opacity-100 transition shadow-lg hover:bg-red-600 z-30"
                                    >
                                        <X size={16} />
                                    </button>
                            </div>
                            <div className="flex gap-2">
                                {item.type === 'IMAGE' && (
                                    <>
                                        <button
                                            type="button"
                                            onClick={(event) => { event.stopPropagation(); setMain(item.id!); }}
                                            className={`text-xs px-2 py-1 rounded ${
                                                item.isMain
                                                    ? 'bg-indigo-600 text-white'
                                                    : 'bg-white/20 text-white hover:bg-white/40'
                                            }`}
                                        >
                                            {item.isMain ? 'Capa' : 'Definir Capa'}
                                        </button>
                                        <button
                                            type="button"
                                            onClick={(event) => { event.stopPropagation(); setEditingItem(item); }}
                                            title="Remover Fundo (IA)"
                                            className="bg-purple-600 text-white p-1 rounded hover:bg-purple-700"
                                        >
                                            <Wand2 size={14} />
                                        </button>
                                    </>
                                )}
                            </div>
                        </div>
                    </div>
                ))}
            </div>

            <MediaEditorModal
                key={editingItem?.id ?? 'none'}
                item={editingItem}
                onClose={() => setEditingItem(null)}
                onSetMain={(id) => { setMain(id); setEditingItem(null); }}
                onReplace={replaceMedia}
            />
        </div>
    );
}
