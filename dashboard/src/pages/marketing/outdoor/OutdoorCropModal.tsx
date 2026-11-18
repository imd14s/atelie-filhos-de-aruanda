import { useCallback, useEffect, useMemo, useState } from 'react';
import Cropper, { type Area } from 'react-easy-crop';
import 'react-easy-crop/react-easy-crop.css';
import { RotateCcw, ZoomIn } from 'lucide-react';
import BaseModal from '../../../components/ui/BaseModal';
import Button from '../../../components/ui/Button';

interface OutdoorCropModalProps {
  isOpen: boolean;
  imageUrl: string;
  targetWidth: number;
  targetHeight: number;
  onCancel: () => void;
  onConfirm: (_file: File) => void;
}

/** Props obrigatórias do Cropper: posição absoluta para preencher o painel. */
const cropperContainerStyle = { position: 'absolute' as const, width: '100%', height: '100%' };

/**
 * Editor de recorte das artes do outdoor. Permite arrastar, ampliar, girar e
 * recortar na proporção exata pedida (desktop 1920x600 ou mobile 800x600).
 *
 * @param props - Configuração da arte e callbacks de confirmação/cancelamento.
 * @returns Modal com a moldura de recorte e os controles de zoom/rotação.
 */
export function OutdoorCropModal({
  isOpen,
  imageUrl,
  targetWidth,
  targetHeight,
  onCancel,
  onConfirm
}: OutdoorCropModalProps) {
  const [crop, setCrop] = useState({ x: 0, y: 0 });
  const [zoom, setZoom] = useState(1);
  const [rotation, setRotation] = useState(0);
  const [croppedAreaPixels, setCroppedAreaPixels] = useState<Area | null>(null);
  const [processing, setProcessing] = useState(false);

  useEffect(() => {
    if (isOpen) {
      setCrop({ x: 0, y: 0 });
      setZoom(1);
      setRotation(0);
      setCroppedAreaPixels(null);
    }
  }, [isOpen, imageUrl]);

  const aspect = useMemo(() => targetWidth / targetHeight, [targetWidth, targetHeight]);

  /**
   * Guarda a área recortada em pixels sempre que o administrador move a moldura.
   *
   * @param _croppedArea - Área em porcentagem (ignorada).
   * @param croppedAreaPixels - Área em pixels usada no canvas.
   */
  const handleCropComplete = useCallback((_croppedArea: Area, croppedAreaPixels: Area) => {
    setCroppedAreaPixels(croppedAreaPixels);
  }, []);

  /**
   * Recorta e redimensiona a imagem para o tamanho exato da arte e devolve um
   * arquivo JPEG pronto para upload.
   *
   * @returns Promise resolvida com o arquivo recortado.
   */
  const buildCroppedFile = async (): Promise<File> => {
    if (!croppedAreaPixels) {
      throw new Error('Aguarde o carregamento da imagem para recortar.');
    }
    const response = await fetch(imageUrl);
    const sourceBlob = await response.blob();
    const bitmap = await createImageBitmap(sourceBlob);
    const canvas = document.createElement('canvas');
    canvas.width = targetWidth;
    canvas.height = targetHeight;
    const context = canvas.getContext('2d');
    if (!context) {
      throw new Error('Não foi possível processar a imagem.');
    }
    context.drawImage(
      bitmap,
      croppedAreaPixels.x,
      croppedAreaPixels.y,
      croppedAreaPixels.width,
      croppedAreaPixels.height,
      0,
      0,
      targetWidth,
      targetHeight
    );
    bitmap.close();
    const outputBlob = await new Promise<Blob>((resolve, reject) => {
      canvas.toBlob(blob => (blob ? resolve(blob) : reject(new Error('Falha ao gerar a imagem.'))), 'image/jpeg', 0.92);
    });
    return new File([outputBlob], `outdoor-${targetWidth}x${targetHeight}.jpg`, { type: 'image/jpeg' });
  };

  /**
   * Confirma o recorte, gerando o arquivo no tamanho exato da arte.
   *
   * @returns Promise<void> - Notifica a página com o arquivo final.
   */
  const handleConfirm = async () => {
    try {
      setProcessing(true);
      onConfirm(await buildCroppedFile());
    } catch (error) {
      console.error('Erro ao recortar imagem do outdoor', error);
    } finally {
      setProcessing(false);
    }
  };

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onCancel}
      title={`Recortar arte ${targetWidth}x${targetHeight}`}
      maxWidth="max-w-3xl"
    >
      <div className="space-y-4">
        <div className="relative h-[320px] w-full overflow-hidden rounded-lg bg-black" data-testid="outdoor-crop-area">
          <Cropper
            image={imageUrl}
            crop={crop}
            zoom={zoom}
            rotation={rotation}
            aspect={aspect}
            onCropChange={setCrop}
            onCropComplete={handleCropComplete}
            onZoomChange={setZoom}
            onRotationChange={setRotation}
            style={{ containerStyle: cropperContainerStyle }}
          />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <label className="block text-sm font-medium text-gray-700">
            <span className="mb-1 flex items-center gap-2"><ZoomIn size={16} /> Ampliar</span>
            <input
              type="range"
              min={1}
              max={3}
              step={0.05}
              value={zoom}
              onChange={event => setZoom(Number(event.target.value))}
              className="w-full"
              aria-label="Ampliar imagem"
            />
          </label>
          <label className="block text-sm font-medium text-gray-700">
            <span className="mb-1 flex items-center gap-2"><RotateCcw size={16} /> Girar</span>
            <input
              type="range"
              min={-180}
              max={180}
              step={1}
              value={rotation}
              onChange={event => setRotation(Number(event.target.value))}
              className="w-full"
              aria-label="Girar imagem"
            />
          </label>
        </div>

        <p className="text-xs text-gray-500">
          Arraste a imagem para posicionar. Use os controles para ampliar, girar e recortar exatamente no tamanho da arte.
        </p>

        <div className="flex gap-3 pt-2">
          <Button type="button" variant="secondary" className="flex-1" onClick={onCancel}>
            Cancelar
          </Button>
          <Button type="button" className="flex-1" isLoading={processing} onClick={handleConfirm}>
            Aplicar recorte
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
