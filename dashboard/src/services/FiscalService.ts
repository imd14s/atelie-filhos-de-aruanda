import { api } from '../api/axios';
import type {
  FiscalInvoice,
  FiscalInvoicePage,
  FiscalInvoiceStatus,
  FiscalSettings,
  FiscalSettingsPayload,
  InvoiceDraft,
  InvoicePreparation
} from '../types/fiscal';

const BASE_PATH = '/admin/fiscal';

/**
 * Abre um arquivo binário (PDF/XML) recebido da API numa nova aba ou baixa.
 *
 * @param content conteúdo recebido
 * @param fileName nome sugerido do arquivo
 * @param download quando verdadeiro, baixa em vez de abrir
 */
const openBlob = (content: Blob, fileName: string, download: boolean): void => {
  const objectUrl = URL.createObjectURL(content);
  if (download) {
    const link = document.createElement('a');
    link.href = objectUrl;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
  } else {
    window.open(objectUrl, '_blank', 'noopener');
  }
  window.setTimeout(() => URL.revokeObjectURL(objectUrl), 60_000);
};

/**
 * Converte o link da nota gravado no pedido (ex.: /api/admin/fiscal/invoices/{id}/danfe)
 * no identificador da nota.
 *
 * @param invoiceUrl link gravado no pedido
 * @returns identificador da nota, ou nulo quando o link não é de uma NF-e da loja
 */
export const invoiceIdFromUrl = (invoiceUrl?: string | null): string | null => {
  if (!invoiceUrl) {
    return null;
  }
  const match = /\/admin\/fiscal\/invoices\/([0-9a-fA-F-]{36})\/danfe/.exec(invoiceUrl);
  return match ? match[1] : null;
};

export const FiscalService = {
  /**
   * Lê a configuração da NF-e com as pendências para emitir.
   *
   * @returns configuração atual
   */
  getSettings: async (): Promise<FiscalSettings> => {
    const { data } = await api.get<FiscalSettings>(`${BASE_PATH}/settings`);
    return data;
  },

  /**
   * Salva a configuração da NF-e.
   *
   * @param payload nova configuração
   * @returns configuração salva
   */
  updateSettings: async (payload: FiscalSettingsPayload): Promise<FiscalSettings> => {
    const { data } = await api.put<FiscalSettings>(`${BASE_PATH}/settings`, payload);
    return data;
  },

  /**
   * Envia o certificado digital A1.
   *
   * @param file arquivo .pfx/.p12
   * @param password senha do certificado
   * @returns configuração atualizada
   */
  uploadCertificate: async (file: File, password: string): Promise<FiscalSettings> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('password', password);
    const { data } = await api.post<FiscalSettings>(`${BASE_PATH}/certificate`, formData);
    return data;
  },

  /**
   * Prepara a nota de um pedido ou de uma venda manual.
   *
   * @param sourceType origem
   * @param sourceId pedido ou venda
   * @returns rascunho com pendências
   */
  prepare: async (sourceType: 'ORDER' | 'MANUAL_SALE', sourceId: string): Promise<InvoicePreparation> => {
    const segment = sourceType === 'ORDER' ? 'order' : 'manual-sale';
    const { data } = await api.get<InvoicePreparation>(`${BASE_PATH}/drafts/${segment}/${sourceId}`);
    return data;
  },

  /**
   * Emite a nota.
   *
   * @param draft dados completados
   * @returns nota com o resultado da Sefaz
   */
  emit: async (draft: InvoiceDraft): Promise<FiscalInvoice> => {
    const { data } = await api.post<FiscalInvoice>(`${BASE_PATH}/invoices`, draft);
    return data;
  },

  /**
   * Lista as notas emitidas.
   *
   * @param page página (a partir de 0)
   * @param status filtro opcional de situação
   * @returns página de notas
   */
  listInvoices: async (page = 0, status?: FiscalInvoiceStatus): Promise<FiscalInvoicePage> => {
    const { data } = await api.get<FiscalInvoicePage>(`${BASE_PATH}/invoices`, {
      params: { page, size: 20, status }
    });
    return data;
  },

  /**
   * Cancela uma nota autorizada.
   *
   * @param invoiceId nota
   * @param reason motivo (15 a 255 caracteres)
   * @returns nota cancelada
   */
  cancel: async (invoiceId: string, reason: string): Promise<FiscalInvoice> => {
    const { data } = await api.post<FiscalInvoice>(`${BASE_PATH}/invoices/${invoiceId}/cancel`, { reason });
    return data;
  },

  /**
   * Abre o DANFE (PDF) numa nova aba.
   *
   * @param invoiceId nota
   */
  openDanfe: async (invoiceId: string): Promise<void> => {
    const { data } = await api.get<Blob>(`${BASE_PATH}/invoices/${invoiceId}/danfe`, { responseType: 'blob' });
    openBlob(data, `danfe-${invoiceId}.pdf`, false);
  },

  /**
   * Baixa o XML autorizado.
   *
   * @param invoice nota
   */
  downloadXml: async (invoice: FiscalInvoice): Promise<void> => {
    const { data } = await api.get<Blob>(`${BASE_PATH}/invoices/${invoice.id}/xml`, { responseType: 'blob' });
    openBlob(data, `${invoice.accessKey ?? invoice.id}-nfe.xml`, true);
  }
};

/**
 * Extrai a mensagem de erro amigável de uma resposta da API.
 *
 * @param error erro capturado
 * @param fallback mensagem padrão
 * @returns mensagem para o admin
 */
export const fiscalErrorMessage = (error: unknown, fallback: string): string => {
  const response = (error as { response?: { data?: { message?: string; detail?: string } } })?.response;
  return response?.data?.message || response?.data?.detail || fallback;
};
