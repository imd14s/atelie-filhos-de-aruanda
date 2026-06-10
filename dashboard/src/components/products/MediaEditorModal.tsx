import { useState, useRef, useEffect, useCallback } from 'react';
import { Wand2, Eraser, Brush, Undo2, Check, Star, ZoomIn, Move } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import Spinner from '../ui/Spinner';
import type { ProductMedia } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';
import {
    removeImageBackground,
    resolveSourceBlob,
    compositeOnWhite,
    canvasToFile,
    clampDimensions,
} from '../../utils/backgroundRemoval';

/** Maior lado (px) usado no processamento/edição — equilibra qualidade e custo de memória no browser. */
const MAX_SIDE = 1600;
/** Limite da pilha de desfazer para conter o uso de memória. */
const MAX_UNDO = 15;

interface MediaEditorModalProps {
    /** Mídia em edição; null fecha o modal. */
    item: ProductMedia | null;
    /** Marca a mídia como capa principal. */
    onSetMain: (_id: string) => void;
    /** Substitui o arquivo da mídia pelo resultado processado (fundo branco). */
    onReplace: (_id: string, _file: File) => void;
    /** Fecha o modal. */
    onClose: () => void;
}

type EditorPhase = 'view' | 'processing' | 'editing';
type Tool = 'restore' | 'erase' | 'pan';

/**
 * Modal de visualização e edição de mídia do produto.
 *
 * Vídeo: apenas reproduz. Imagem: visualização inteira + ações (Definir Capa,
 * Remover Fundo). A remoção de fundo roda 100% no browser (client-side) e, ao
 * concluir, abre um editor com pincel para restaurar/apagar bordas, com desfazer
 * e aprovar. O resultado (fundo branco) substitui o arquivo da mídia e sobe pelo
 * pipeline de upload existente (que aplica marca d'água + WebP no backend).
 */
export default function MediaEditorModal({ item, onSetMain, onReplace, onClose }: MediaEditorModalProps) {
    const [phase, setPhase] = useState<EditorPhase>('view');
    const [progress, setProgress] = useState(0);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);
    const [tool, setTool] = useState<Tool>('erase');
    const [brushSize, setBrushSize] = useState(40);
    const [canUndo, setCanUndo] = useState(false);
    // Zoom (scroll do mouse, centrado no cursor) + deslocamento para facilitar o refino de bordas.
    const [zoom, setZoom] = useState(1);
    const [offset, setOffset] = useState({ posX: 0, posY: 0 });

    // Canvas visível (resultado editável) + overlay (rastro azul) + original offscreen (para restaurar).
    const workingCanvasRef = useRef<HTMLCanvasElement>(null);
    const overlayCanvasRef = useRef<HTMLCanvasElement>(null);
    const originalCanvasRef = useRef<HTMLCanvasElement>(document.createElement('canvas'));
    const zoomAreaRef = useRef<HTMLDivElement>(null);
    const undoStackRef = useRef<ImageData[]>([]);
    const isDrawingRef = useRef(false);
    // Estado do arraste para mover a imagem (ferramenta "Mover") após o zoom.
    const panStartRef = useRef<{ clientX: number; clientY: number; offsetX: number; offsetY: number } | null>(null);

    /** Calcula o deslocamento que centraliza a imagem (em escala 1) dentro da área de zoom. */
    const computeCenteredOffset = useCallback(() => {
        const area = zoomAreaRef.current;
        const working = workingCanvasRef.current;
        if (!area || !working || !working.height) return { posX: 0, posY: 0 };
        const areaRect = area.getBoundingClientRect();
        const displayHeight = Math.min(working.height, areaRect.height);
        const displayWidth = (working.width / working.height) * displayHeight;
        return { posX: (areaRect.width - displayWidth) / 2, posY: (areaRect.height - displayHeight) / 2 };
    }, []);

    // O reset de estado entre mídias é garantido pelo `key` no pai (remonta o modal).
    const isOpen = item !== null;
    const isVideo = item?.type === 'VIDEO';

    /**
     * Executa a remoção de fundo: baixa/roda o modelo no browser, compõe sobre
     * branco e prepara os canvas (trabalho + original) para o editor de pincel.
     */
    const handleRemoveBackground = useCallback(async () => {
        if (!item) return;
        setErrorMessage(null);
        setPhase('processing');
        setProgress(0);
        setZoom(1);
        setOffset({ posX: 0, posY: 0 });
        try {
            const sourceBlob = await resolveSourceBlob(item.file, getImageUrl(item.url));
            const originalBitmap = await createImageBitmap(sourceBlob);
            const { width, height } = clampDimensions(originalBitmap.width, originalBitmap.height, MAX_SIDE);

            // Original (escalado) — fonte do pincel "restaurar".
            const originalCanvas = originalCanvasRef.current;
            originalCanvas.width = width;
            originalCanvas.height = height;
            originalCanvas.getContext('2d')?.drawImage(originalBitmap, 0, 0, width, height);
            originalBitmap.close?.();

            const transparentBlob = await removeImageBackground(sourceBlob, (_stage, current, total) => {
                if (total > 0) setProgress(Math.round((current / total) * 100));
            });
            const whiteCanvas = await compositeOnWhite(transparentBlob);

            setPhase('editing');
            // O canvas só existe no DOM após a fase 'editing'; aguarda o paint.
            requestAnimationFrame(() => {
                const working = workingCanvasRef.current;
                const overlay = overlayCanvasRef.current;
                if (!working || !overlay) return;
                working.width = width;
                working.height = height;
                overlay.width = width;
                overlay.height = height;
                working.getContext('2d')?.drawImage(whiteCanvas, 0, 0, width, height);
                setOffset(computeCenteredOffset());
            });
        } catch (caught) {
            setErrorMessage(caught instanceof Error ? caught.message : 'Falha ao remover o fundo.');
            setPhase('view');
        }
    }, [item, computeCenteredOffset]);

    /** Converte coordenadas do ponteiro para coordenadas internas do canvas. */
    const toCanvasPoint = (event: React.PointerEvent<HTMLCanvasElement>) => {
        const canvas = overlayCanvasRef.current;
        if (!canvas) return { posX: 0, posY: 0 };
        const rect = canvas.getBoundingClientRect();
        return {
            posX: ((event.clientX - rect.left) / rect.width) * canvas.width,
            posY: ((event.clientY - rect.top) / rect.height) * canvas.height,
        };
    };

    /** Aplica uma pincelada (restaurar pixels originais ou pintar branco). */
    const paintAt = (posX: number, posY: number) => {
        const working = workingCanvasRef.current;
        const context = working?.getContext('2d');
        if (!working || !context) return;
        context.save();
        context.beginPath();
        context.arc(posX, posY, brushSize / 2, 0, Math.PI * 2);
        context.closePath();
        context.clip();
        if (tool === 'restore') {
            context.drawImage(originalCanvasRef.current, 0, 0);
        } else {
            context.fillStyle = '#ffffff';
            context.fillRect(0, 0, working.width, working.height);
        }
        context.restore();
    };

    /** Desenha o rastro azul translúcido de feedback no overlay. */
    const drawTrail = (posX: number, posY: number) => {
        const overlay = overlayCanvasRef.current;
        const context = overlay?.getContext('2d');
        if (!overlay || !context) return;
        context.beginPath();
        context.arc(posX, posY, brushSize / 2, 0, Math.PI * 2);
        context.fillStyle = 'rgba(59, 130, 246, 0.35)';
        context.fill();
    };

    const handlePointerDown = (event: React.PointerEvent<HTMLCanvasElement>) => {
        const working = workingCanvasRef.current;
        const context = working?.getContext('2d');
        if (!working || !context) return;
        event.currentTarget.setPointerCapture?.(event.pointerId);
        // Ferramenta Mover: inicia o arraste de deslocamento da imagem (sem pincelar).
        if (tool === 'pan') {
            panStartRef.current = { clientX: event.clientX, clientY: event.clientY, offsetX: offset.posX, offsetY: offset.posY };
            return;
        }
        // Snapshot para desfazer (limitado).
        const snapshot = context.getImageData(0, 0, working.width, working.height);
        undoStackRef.current.push(snapshot);
        if (undoStackRef.current.length > MAX_UNDO) undoStackRef.current.shift();
        setCanUndo(true);
        isDrawingRef.current = true;
        const point = toCanvasPoint(event);
        paintAt(point.posX, point.posY);
        drawTrail(point.posX, point.posY);
    };

    const handlePointerMove = (event: React.PointerEvent<HTMLCanvasElement>) => {
        // Pan: o translate é em px de tela (fora da escala), então move 1:1 com o cursor.
        if (panStartRef.current) {
            setOffset({
                posX: panStartRef.current.offsetX + (event.clientX - panStartRef.current.clientX),
                posY: panStartRef.current.offsetY + (event.clientY - panStartRef.current.clientY),
            });
            return;
        }
        if (!isDrawingRef.current) return;
        const point = toCanvasPoint(event);
        paintAt(point.posX, point.posY);
        drawTrail(point.posX, point.posY);
    };

    const handlePointerUp = () => {
        panStartRef.current = null;
        isDrawingRef.current = false;
        overlayCanvasRef.current?.getContext('2d')?.clearRect(
            0, 0, overlayCanvasRef.current.width, overlayCanvasRef.current.height,
        );
    };

    /** Desfaz a última pincelada. */
    const handleUndo = () => {
        const working = workingCanvasRef.current;
        const context = working?.getContext('2d');
        const previous = undoStackRef.current.pop();
        if (!working || !context || !previous) return;
        context.putImageData(previous, 0, 0);
        setCanUndo(undoStackRef.current.length > 0);
    };

    /** Restaura o zoom e recentraliza a imagem. */
    const resetZoom = () => {
        setZoom(1);
        setOffset(computeCenteredOffset());
    };

    // Zoom com a roda do mouse, centrado no cursor (mantém o ponto sob o cursor fixo).
    // Listener nativo com { passive: false } para poder chamar preventDefault e não rolar a página.
    useEffect(() => {
        const area = zoomAreaRef.current;
        if (!area) return;
        const onWheel = (event: WheelEvent) => {
            event.preventDefault();
            const rect = area.getBoundingClientRect();
            const cursorX = event.clientX - rect.left;
            const cursorY = event.clientY - rect.top;
            setZoom((previousZoom) => {
                const factor = event.deltaY < 0 ? 1.15 : 1 / 1.15;
                const nextZoom = Math.min(8, Math.max(1, previousZoom * factor));
                const ratio = nextZoom / previousZoom;
                setOffset((previousOffset) => (nextZoom === 1
                    ? computeCenteredOffset()
                    : {
                        posX: cursorX - (cursorX - previousOffset.posX) * ratio,
                        posY: cursorY - (cursorY - previousOffset.posY) * ratio,
                    }));
                return nextZoom;
            });
        };
        area.addEventListener('wheel', onWheel, { passive: false });
        return () => area.removeEventListener('wheel', onWheel);
    }, [phase, computeCenteredOffset]);

    /** Aprova o resultado: gera o File com fundo branco e devolve ao chamador. */
    const handleApprove = async () => {
        const working = workingCanvasRef.current;
        if (!working || !item) return;
        const file = await canvasToFile(working, `produto-sem-fundo-${Date.now()}.png`, 'image/png');
        onReplace(item.id!, file);
        onClose();
    };

    return (
        <BaseModal isOpen={isOpen} onClose={onClose} title="Editar mídia do produto" maxWidth="max-w-4xl">
            <div className="p-6 space-y-4">
                {isVideo ? (
                    <video
                        src={getImageUrl(item?.url)}
                        className="w-full max-h-[70vh] rounded-lg bg-black"
                        controls
                        autoPlay
                    />
                ) : (
                    <>
                        {errorMessage && (
                            <p className="text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2" role="alert">
                                {errorMessage}
                            </p>
                        )}

                        {phase === 'view' && (
                            <>
                                <div className="relative flex items-center justify-center bg-gray-50 rounded-lg overflow-hidden">
                                    {item?.isMain && (
                                        <span className="absolute top-2 left-2 bg-gradient-to-r from-amber-600 to-amber-400 text-white text-[10px] font-bold px-2 py-1 rounded-md shadow-md z-10 flex items-center gap-1 uppercase tracking-wider">
                                            <Star size={10} strokeWidth={3} /> Capa Principal
                                        </span>
                                    )}
                                    <img
                                        src={getImageUrl(item?.url)}
                                        alt="Pré-visualização da mídia"
                                        className="max-h-[60vh] w-auto object-contain"
                                    />
                                </div>
                                <div className="flex flex-wrap gap-2 justify-end">
                                    <Button
                                        variant={item?.isMain ? 'primary' : 'secondary'}
                                        onClick={() => item && onSetMain(item.id!)}
                                        disabled={item?.isMain}
                                        aria-label="Definir esta imagem como capa principal"
                                    >
                                        <Star size={14} /> {item?.isMain ? 'É a capa' : 'Definir Capa'}
                                    </Button>
                                    <Button
                                        variant="primary"
                                        onClick={handleRemoveBackground}
                                        aria-label="Remover o fundo desta imagem"
                                    >
                                        <Wand2 size={14} /> Remover Fundo
                                    </Button>
                                </div>
                            </>
                        )}

                        {phase === 'processing' && (
                            <div className="flex flex-col items-center justify-center gap-3 py-16 text-gray-600">
                                <Spinner size={36} className="text-indigo-600" />
                                <p className="text-sm font-medium">Removendo o fundo no seu navegador…</p>
                                <p className="text-xs text-gray-400">
                                    {progress > 0 ? `Processando (${progress}%)` : 'Preparando o modelo (apenas na primeira vez)…'}
                                </p>
                            </div>
                        )}

                        {phase === 'editing' && (
                            <>
                                <div className="flex flex-wrap items-center gap-2 border-b pb-3">
                                    <Button
                                        size="sm"
                                        variant={tool === 'erase' ? 'primary' : 'secondary'}
                                        onClick={() => setTool('erase')}
                                        aria-label="Pincel para apagar (pintar de branco)"
                                    >
                                        <Eraser size={14} /> Apagar
                                    </Button>
                                    <Button
                                        size="sm"
                                        variant={tool === 'restore' ? 'primary' : 'secondary'}
                                        onClick={() => setTool('restore')}
                                        aria-label="Pincel para restaurar a imagem original"
                                    >
                                        <Brush size={14} /> Restaurar
                                    </Button>
                                    <Button
                                        size="sm"
                                        variant={tool === 'pan' ? 'primary' : 'secondary'}
                                        onClick={() => setTool('pan')}
                                        aria-label="Mover a imagem (arrastar após o zoom)"
                                    >
                                        <Move size={14} /> Mover
                                    </Button>
                                    <label className="flex items-center gap-2 text-xs text-gray-500 ml-2">
                                        Pincel
                                        <input
                                            type="range"
                                            min={10}
                                            max={120}
                                            value={brushSize}
                                            onChange={(event) => setBrushSize(Number(event.target.value))}
                                            aria-label="Tamanho do pincel"
                                        />
                                    </label>
                                    <Button
                                        size="sm"
                                        variant="ghost"
                                        onClick={handleUndo}
                                        disabled={!canUndo}
                                        aria-label="Desfazer última alteração"
                                    >
                                        <Undo2 size={14} /> Desfazer
                                    </Button>
                                    <div className="flex items-center gap-1 text-xs text-gray-500 ml-auto">
                                        <ZoomIn size={14} /> {Math.round(zoom * 100)}%
                                        {zoom > 1 && (
                                            <Button size="sm" variant="ghost" onClick={resetZoom} aria-label="Restaurar zoom">
                                                Reset
                                            </Button>
                                        )}
                                    </div>
                                </div>

                                <p className="text-xs text-gray-400">Use a roda do mouse para dar zoom e mirar as bordas.</p>
                                <div
                                    ref={zoomAreaRef}
                                    className="relative h-[60vh] bg-[conic-gradient(#eee_90deg,transparent_90deg_180deg,#eee_180deg_270deg,transparent_270deg)] bg-[length:20px_20px] rounded-lg overflow-hidden touch-none"
                                >
                                    <div
                                        className="absolute top-0 left-0"
                                        style={{
                                            transform: `translate(${offset.posX}px, ${offset.posY}px) scale(${zoom})`,
                                            transformOrigin: '0 0',
                                        }}
                                    >
                                        <canvas ref={workingCanvasRef} className="block max-h-[60vh] w-auto" />
                                        <canvas
                                            ref={overlayCanvasRef}
                                            className={`absolute top-0 left-0 max-h-[60vh] w-auto ${tool === 'pan' ? 'cursor-grab active:cursor-grabbing' : 'cursor-crosshair'}`}
                                            onPointerDown={handlePointerDown}
                                            onPointerMove={handlePointerMove}
                                            onPointerUp={handlePointerUp}
                                            onPointerLeave={handlePointerUp}
                                        />
                                    </div>
                                </div>

                                <div className="flex flex-wrap gap-2 justify-end">
                                    <Button variant="secondary" onClick={() => setPhase('view')} aria-label="Cancelar edição">
                                        Cancelar
                                    </Button>
                                    <Button variant="primary" onClick={handleApprove} aria-label="Aprovar e aplicar a imagem editada">
                                        <Check size={14} /> Aprovar
                                    </Button>
                                </div>
                            </>
                        )}
                    </>
                )}
            </div>
        </BaseModal>
    );
}
