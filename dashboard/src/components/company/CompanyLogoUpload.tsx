import { useRef, useState } from 'react';
import type { ChangeEvent } from 'react';
import { AlertTriangle, ImageIcon, Trash2, Upload } from 'lucide-react';
import Button from '../ui/Button';
import { MediaService } from '../../services/MediaService';
import { LOGO_ACCEPTED_TYPES, validateLogoFile } from '../../utils/companyLogo';

interface CompanyLogoUploadProps {
  /** Endereço do logo atual (vazio quando não há logo). */
  logoUrl: string | null;
  /** Recebe o novo endereço após o envio, ou nulo ao remover. */
  onChange: (logoUrl: string | null) => void;
}

/**
 * Envio do logo da empresa: o admin escolhe a imagem, ela é guardada no servidor
 * da loja e o endereço devolvido passa a ser o logo. Não há campo para digitar
 * endereços de imagens de outros sites.
 *
 * @param props logo atual e callback de alteração
 * @returns bloco com prévia, enviar/trocar e remover
 */
export function CompanyLogoUpload({ logoUrl, onChange }: CompanyLogoUploadProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const hasLogo = Boolean(logoUrl && logoUrl.trim());

  /**
   * Valida e envia o arquivo escolhido.
   *
   * @param event troca do campo de arquivo
   */
  const handleFileChange = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    const validationError = validateLogoFile(file);
    if (validationError) {
      setErrorMessage(validationError);
      return;
    }
    setErrorMessage('');
    setUploading(true);
    try {
      const uploaded = await MediaService.upload(file);
      onChange(uploaded.url);
    } catch {
      setErrorMessage('Não foi possível enviar o logo. Tente novamente.');
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="space-y-3">
      <span id="company-logo-label" className="block text-sm font-medium text-gray-700">
        Logo
      </span>
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center">
        <div className="flex h-24 w-24 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-gray-200 bg-gray-50">
          {hasLogo ? (
            <img src={logoUrl ?? ''} alt="Logo atual da empresa" width={96} height={96} className="h-full w-full object-contain" />
          ) : (
            <ImageIcon className="h-8 w-8 text-gray-400" aria-hidden="true" />
          )}
        </div>
        <div className="flex flex-col gap-2 sm:flex-row">
          <input
            ref={fileInputRef}
            type="file"
            className="sr-only"
            accept={LOGO_ACCEPTED_TYPES.join(',')}
            aria-labelledby="company-logo-label"
            data-testid="company-logo-input"
            onChange={handleFileChange}
            disabled={uploading}
          />
          <Button
            type="button"
            variant="secondary"
            className="min-h-[44px] w-full sm:w-auto"
            isLoading={uploading}
            aria-busy={uploading}
            onClick={() => fileInputRef.current?.click()}
          >
            <Upload className="h-4 w-4" aria-hidden="true" />
            {uploading ? 'Enviando...' : hasLogo ? 'Trocar logo' : 'Enviar logo'}
          </Button>
          {hasLogo && (
            <Button type="button" variant="ghost" className="min-h-[44px] w-full sm:w-auto" disabled={uploading} onClick={() => onChange(null)}>
              <Trash2 className="h-4 w-4" aria-hidden="true" />
              Remover
            </Button>
          )}
        </div>
      </div>
      <p className="text-sm text-gray-600">
        {hasLogo
          ? 'Aparece no topo dos e-mails. PNG, JPG ou WebP de até 2 MB. Clique em "Salvar dados da empresa" para gravar.'
          : 'Sem logo enviado, os e-mails usam o logo padrão do site. PNG, JPG ou WebP de até 2 MB.'}
      </p>
      {errorMessage && (
        <p role="alert" className="flex items-start gap-2 text-sm text-red-700">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          {errorMessage}
        </p>
      )}
    </div>
  );
}
