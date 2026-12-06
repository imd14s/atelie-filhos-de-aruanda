import { MemoryRouter } from 'react-router-dom';
import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { InvoiceEmissionModal } from './InvoiceEmissionModal';
import { FiscalService } from '../../services/FiscalService';
import type { FiscalInvoice, InvoicePreparation } from '../../types/fiscal';

jest.mock('../../services/FiscalService', () => ({
  FiscalService: { prepare: jest.fn(), emit: jest.fn(), openDanfe: jest.fn() },
  fiscalErrorMessage: (_error: unknown, fallback: string) => fallback,
  invoiceIdFromUrl: () => null
}));

const mockedService = FiscalService as unknown as { prepare: jest.Mock; emit: jest.Mock };

/**
 * Monta a preparação de uma venda manual faltando o NCM do item.
 *
 * @returns preparação
 */
const buildPreparation = (): InvoicePreparation => ({
  draft: {
    sourceType: 'MANUAL_SALE',
    sourceId: '11111111-1111-1111-1111-111111111111',
    sourceLabel: 'Venda manual - Vela',
    recipient: {
      name: 'Maria Souza',
      document: '52998224725',
      email: null,
      phone: null,
      address: {
        street: 'Rua A',
        streetNumber: '10',
        complement: null,
        district: 'Centro',
        cityName: 'São Paulo',
        cityIbgeCode: '3550308',
        stateCode: 'SP',
        zipCode: '01001000'
      }
    },
    items: [{ variantId: null, code: 'VELA', description: 'Vela', gtin: null, ncmCode: null, quantity: 2, unitPrice: 15 }],
    shippingAmount: 0,
    discountAmount: 0,
    paymentMethod: 'PIX',
    inPerson: true,
    additionalInfo: null
  },
  missingFields: [{ field: 'items[0].ncmCode', message: 'Informe o NCM (8 dígitos) de "Vela".' }],
  settingsMissing: [],
  existingInvoices: []
});

/**
 * Monta uma nota com a situação informada.
 *
 * @param status situação
 * @returns nota
 */
const buildInvoice = (status: FiscalInvoice['status']): FiscalInvoice => ({
  id: 'invoice-1',
  sourceType: 'MANUAL_SALE',
  sourceId: '11111111-1111-1111-1111-111111111111',
  sourceLabel: 'Venda manual - Vela',
  environment: 'HOMOLOGATION',
  invoiceSeries: 1,
  invoiceNumber: 7,
  accessKey: '3526',
  protocolNumber: '135',
  status,
  statusCode: status === 'AUTHORIZED' ? '100' : '778',
  statusMessage: status === 'AUTHORIZED' ? 'Autorizado o uso da NF-e' : 'NCM inexistente',
  recipientName: 'Maria Souza',
  recipientDocument: '52998224725',
  totalAmount: 30,
  issuedAt: null,
  canceledAt: null,
  cancelReason: null,
  createdBy: 'admin',
  canRetry: status !== 'AUTHORIZED'
});

/**
 * Renderiza o modal aberto dentro de um roteador.
 *
 * @param onAuthorized callback de nota autorizada
 */
const renderModal = (onAuthorized = jest.fn()) =>
  render(
    <MemoryRouter>
      <InvoiceEmissionModal
        isOpen
        onClose={jest.fn()}
        sourceType="MANUAL_SALE"
        sourceId="11111111-1111-1111-1111-111111111111"
        onAuthorized={onAuthorized}
      />
    </MemoryRouter>
  );

afterEach(() => {
  cleanup();
  jest.clearAllMocks();
});

describe('InvoiceEmissionModal', () => {
  it('abre somente a seção com dado faltando e resume as demais', async () => {
    mockedService.prepare.mockResolvedValue(buildPreparation());

    renderModal();

    expect(await screen.findByLabelText('NCM (8 dígitos)')).toBeInTheDocument();
    expect(screen.getByText('Informe o NCM (8 dígitos) de "Vela".')).toBeInTheDocument();
    expect(screen.queryByLabelText('CPF ou CNPJ')).not.toBeInTheDocument();
    expect(screen.getByText(/Maria Souza · 529\.982\.247-25/)).toBeInTheDocument();
  });

  it('não envia à Sefaz enquanto houver campo obrigatório vazio', async () => {
    mockedService.prepare.mockResolvedValue(buildPreparation());

    renderModal();
    fireEvent.click(await screen.findByRole('button', { name: /emitir nota fiscal/i }));

    expect(await screen.findByText('Complete os campos destacados para emitir a nota.')).toBeInTheDocument();
    expect(mockedService.emit).not.toHaveBeenCalled();
  });

  it('emite com o NCM preenchido e mostra a nota autorizada', async () => {
    const onAuthorized = jest.fn();
    mockedService.prepare.mockResolvedValue(buildPreparation());
    mockedService.emit.mockResolvedValue(buildInvoice('AUTHORIZED'));

    renderModal(onAuthorized);
    fireEvent.change(await screen.findByLabelText('NCM (8 dígitos)'), { target: { value: '34060000' } });
    fireEvent.click(screen.getByRole('button', { name: /emitir nota fiscal/i }));

    expect(await screen.findByText(/NF-e nº 7 \(série 1\): Autorizada/)).toBeInTheDocument();
    expect(mockedService.emit).toHaveBeenCalledWith(
      expect.objectContaining({ items: [expect.objectContaining({ ncmCode: '34060000' })] })
    );
    expect(onAuthorized).toHaveBeenCalled();
    expect(screen.getByRole('button', { name: /abrir danfe/i })).toBeInTheDocument();
  });

  it('mostra o motivo da rejeição da Sefaz e permite corrigir', async () => {
    mockedService.prepare.mockResolvedValue(buildPreparation());
    mockedService.emit.mockResolvedValue(buildInvoice('REJECTED'));

    renderModal();
    fireEvent.change(await screen.findByLabelText('NCM (8 dígitos)'), { target: { value: '99999999' } });
    fireEvent.click(screen.getByRole('button', { name: /emitir nota fiscal/i }));

    expect(await screen.findByText(/Sefaz 778: NCM inexistente/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /corrigir e reenviar/i })).toBeInTheDocument();
  });

  it('com a configuração incompleta, leva o admin para a tela de configuração', async () => {
    mockedService.prepare.mockResolvedValue({
      ...buildPreparation(),
      settingsMissing: [{ field: 'certificate', message: 'Envie o certificado digital A1.' }]
    });

    renderModal();

    expect(await screen.findByText('Envie o certificado digital A1.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /abrir configuração da nota/i })).toHaveAttribute('href', '/settings/nota-fiscal');
    await waitFor(() => expect(screen.queryByRole('button', { name: /emitir nota fiscal/i })).not.toBeInTheDocument());
  });
});
