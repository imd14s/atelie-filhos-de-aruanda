import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { CompanySettingsPage } from './CompanySettingsPage';
import { CompanyService } from '../../services/CompanyService';
import { OrderService } from '../../services/OrderService';
import { EMPTY_COMPANY_ADDRESS, type CompanyProfile } from '../../types/company';

jest.mock('../../services/CompanyService', () => ({
  CompanyService: { getProfile: jest.fn(), updateProfile: jest.fn() }
}));
jest.mock('../../services/OrderService', () => ({
  OrderService: { getSellerInfo: jest.fn() }
}));

const mockedCompany = CompanyService as unknown as { getProfile: jest.Mock; updateProfile: jest.Mock };
const mockedOrder = OrderService as unknown as { getSellerInfo: jest.Mock };

/**
 * Monta um cadastro parcialmente preenchido.
 *
 * @returns cadastro
 */
const buildProfile = (): CompanyProfile => ({
  legalName: 'Ateliê Filhos de Aruanda LTDA',
  tradeName: null,
  companyDocument: null,
  stateRegistration: null,
  ownerDocument: null,
  address: { ...EMPTY_COMPANY_ADDRESS },
  contactEmail: null,
  phone: null,
  whatsapp: null,
  siteUrl: null,
  logoUrl: null,
  instagramUrl: null,
  tiktokUrl: null,
  youtubeUrl: null,
  marketplaceUrl: null
});

beforeEach(() => {
  mockedCompany.getProfile.mockResolvedValue(buildProfile());
});

afterEach(() => {
  cleanup();
  jest.clearAllMocks();
});

describe('CompanySettingsPage', () => {
  it('salva os dados da empresa digitados', async () => {
    mockedCompany.updateProfile.mockImplementation(async (profile: CompanyProfile) => profile);
    render(<CompanySettingsPage />);

    fireEvent.change(await screen.findByLabelText('CNPJ'), { target: { value: '11.222.333/0001-81' } });
    fireEvent.change(screen.getByLabelText('E-mail de contato'), { target: { value: 'contato@loja.com.br' } });
    fireEvent.click(screen.getByRole('button', { name: /salvar dados da empresa/i }));

    await waitFor(() =>
      expect(mockedCompany.updateProfile).toHaveBeenCalledWith(
        expect.objectContaining({ companyDocument: '11.222.333/0001-81', contactEmail: 'contato@loja.com.br' })
      )
    );
  });

  it('mostra a mensagem do servidor quando o dado é recusado', async () => {
    mockedCompany.updateProfile.mockRejectedValue({ response: { data: { message: 'CNPJ inválido.' } } });
    render(<CompanySettingsPage />);

    fireEvent.click(await screen.findByRole('button', { name: /salvar dados da empresa/i }));

    expect(await screen.findByRole('alert')).toHaveTextContent('CNPJ inválido.');
  });

  it('importa da conta Melhor Envio só os campos vazios', async () => {
    mockedOrder.getSellerInfo.mockResolvedValue({
      user: { firstname: 'Outro', lastname: 'Nome', email: 'me@conta.com', company_document: '11222333000181', state_register: 'ISENTO' },
      addresses: [{ postal_code: '01001000', city: { city: 'São Paulo' }, state_abbr: 'SP' }]
    });
    render(<CompanySettingsPage />);

    fireEvent.click(await screen.findByRole('button', { name: /importar da conta melhor envio/i }));

    await waitFor(() => expect(screen.getByLabelText('CNPJ')).toHaveValue('11222333000181'));
    expect(screen.getByLabelText('Razão social')).toHaveValue('Ateliê Filhos de Aruanda LTDA');
    expect(screen.getByLabelText('Inscrição estadual')).toHaveValue('');
    expect(screen.getByLabelText('Cidade')).toHaveValue('São Paulo');
    expect(screen.getByLabelText('CEP')).toHaveValue('01001000');
  });

  it('oferece tentar de novo quando não carrega', async () => {
    mockedCompany.getProfile.mockRejectedValue(new Error('rede'));
    render(<CompanySettingsPage />);

    expect(await screen.findByRole('button', { name: /tentar novamente/i })).toBeInTheDocument();
  });
});
