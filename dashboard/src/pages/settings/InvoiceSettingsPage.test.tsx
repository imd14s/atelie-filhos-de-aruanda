import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { InvoiceSettingsPage } from './InvoiceSettingsPage';
import { FiscalService } from '../../services/FiscalService';
import type { FiscalSettings } from '../../types/fiscal';

jest.mock('../../services/FiscalService', () => ({
  FiscalService: {
    getSettings: jest.fn(),
    updateSettings: jest.fn(),
    uploadCertificate: jest.fn(),
    listInvoices: jest.fn(),
    prepare: jest.fn()
  },
  fiscalErrorMessage: (error: { response?: { data?: { detail?: string } } }, fallback: string) =>
    error?.response?.data?.detail ?? fallback,
  invoiceIdFromUrl: () => null
}));

const mockedService = FiscalService as unknown as {
  getSettings: jest.Mock;
  updateSettings: jest.Mock;
  uploadCertificate: jest.Mock;
  listInvoices: jest.Mock;
};

/**
 * Monta a configuração ainda sem certificado.
 *
 * @returns configuração
 */
const buildSettings = (): FiscalSettings => ({
  automaticEmission: false,
  environment: 'HOMOLOGATION',
  invoiceSeries: 1,
  nextInvoiceNumber: 1,
  legalName: 'Ateliê Filhos de Aruanda',
  tradeName: null,
  companyDocument: '11222333000181',
  stateRegistration: '123456789012',
  address: {
    street: 'Rua A',
    streetNumber: '10',
    complement: null,
    district: 'Centro',
    cityName: 'São Paulo',
    cityIbgeCode: '3550308',
    stateCode: 'SP',
    zipCode: '01001000'
  },
  phone: null,
  defaultNcm: null,
  operationNature: 'Venda de mercadoria',
  additionalInfo: null,
  certificateConfigured: false,
  certificateHolder: null,
  certificateExpiresAt: null,
  ready: false,
  missing: [{ field: 'certificate', message: 'Envie o certificado digital A1.' }]
});

beforeEach(() => {
  mockedService.getSettings.mockResolvedValue(buildSettings());
  mockedService.listInvoices.mockResolvedValue({ content: [], totalElements: 0, totalPages: 0, number: 0, last: true });
});

afterEach(() => {
  cleanup();
  jest.clearAllMocks();
});

describe('InvoiceSettingsPage', () => {
  it('mostra o que falta para emitir', async () => {
    render(<InvoiceSettingsPage />);

    expect(await screen.findByText('Falta pouco para emitir')).toBeInTheDocument();
    expect(screen.getByText('Envie o certificado digital A1.')).toBeInTheDocument();
    expect(await screen.findByText(/Nenhuma nota por aqui ainda/)).toBeInTheDocument();
  });

  it('liga a emissão automática e salva', async () => {
    mockedService.updateSettings.mockImplementation(async (payload) => ({ ...buildSettings(), ...payload }));
    render(<InvoiceSettingsPage />);

    const toggle = await screen.findByRole('switch', { name: /emissão automática/i });
    expect(toggle).toHaveAttribute('aria-checked', 'false');
    fireEvent.click(toggle);
    fireEvent.click(screen.getByRole('button', { name: /salvar configuração/i }));

    await waitFor(() =>
      expect(mockedService.updateSettings).toHaveBeenCalledWith(expect.objectContaining({ automaticEmission: true }))
    );
  });

  it('pede confirmação antes de passar para produção', async () => {
    render(<InvoiceSettingsPage />);

    fireEvent.click(await screen.findByLabelText('Produção (valor fiscal)'));
    expect(screen.getByText('Passar para produção?')).toBeInTheDocument();
    expect(screen.getByLabelText('Produção (valor fiscal)')).not.toBeChecked();

    fireEvent.click(screen.getByRole('button', { name: 'Usar produção' }));
    expect(screen.getByLabelText('Produção (valor fiscal)')).toBeChecked();
  });

  it('mostra o erro do servidor ao recusar o certificado', async () => {
    mockedService.uploadCertificate.mockRejectedValue({
      response: { data: { detail: 'Não foi possível abrir o certificado. Confira o arquivo e a senha.' } }
    });
    render(<InvoiceSettingsPage />);

    const fileInput = await screen.findByLabelText('Arquivo do certificado (.pfx/.p12)');
    fireEvent.change(fileInput, { target: { files: [new File(['x'], 'empresa.pfx')] } });
    fireEvent.change(screen.getByLabelText('Senha do certificado'), { target: { value: 'errada' } });
    fireEvent.click(screen.getByRole('button', { name: /enviar certificado/i }));

    expect(await screen.findByText('Não foi possível abrir o certificado. Confira o arquivo e a senha.')).toBeInTheDocument();
  });
});
