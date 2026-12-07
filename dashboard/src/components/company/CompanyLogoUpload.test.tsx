import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { CompanyLogoUpload } from './CompanyLogoUpload';
import { LOGO_MAX_BYTES, validateLogoFile } from '../../utils/companyLogo';
import { MediaService } from '../../services/MediaService';

jest.mock('../../services/MediaService', () => ({
  MediaService: { upload: jest.fn() },
}));

const mockedMedia = MediaService as unknown as { upload: jest.Mock };

/**
 * Cria um arquivo de teste com tipo e tamanho informados.
 *
 * @param type tipo MIME
 * @param size tamanho em bytes
 * @returns arquivo
 */
const makeFile = (type: string, size = 1024): File => {
  const file = new File(['logo'], 'logo', { type });
  Object.defineProperty(file, 'size', { value: size });
  return file;
};

/**
 * Seleciona um arquivo no campo de envio.
 *
 * @param file arquivo
 */
const chooseFile = (file: File) => {
  fireEvent.change(screen.getByTestId('company-logo-input'), { target: { files: [file] } });
};

afterEach(() => {
  cleanup();
  jest.clearAllMocks();
});

describe('validateLogoFile', () => {
  const scenarios = [
    { label: 'PNG aceito', file: makeFile('image/png'), expected: null },
    { label: 'JPEG aceito', file: makeFile('image/jpeg'), expected: null },
    { label: 'WebP aceito', file: makeFile('image/webp'), expected: null },
    { label: 'exatamente 2 MB aceito', file: makeFile('image/png', LOGO_MAX_BYTES), expected: null },
    { label: 'SVG recusado', file: makeFile('image/svg+xml'), expected: 'Envie uma imagem PNG, JPG ou WebP.' },
    { label: 'PDF recusado', file: makeFile('application/pdf'), expected: 'Envie uma imagem PNG, JPG ou WebP.' },
    { label: 'acima de 2 MB recusado', file: makeFile('image/png', LOGO_MAX_BYTES + 1), expected: 'A imagem deve ter no máximo 2 MB.' },
  ];

  it.each(scenarios)('$label', ({ file, expected }) => {
    expect(validateLogoFile(file)).toBe(expected);
  });
});

describe('CompanyLogoUpload', () => {
  it('sem logo mostra "Enviar logo" e explica o logo padrão', () => {
    render(<CompanyLogoUpload logoUrl={null} onChange={jest.fn()} />);

    expect(screen.getByRole('button', { name: /enviar logo/i })).toBeInTheDocument();
    expect(screen.getByText(/os e-mails usam o logo padrão/i)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /remover/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
  });

  it('envia a imagem ao servidor e devolve o endereço salvo', async () => {
    mockedMedia.upload.mockResolvedValue({ id: 'media-1', url: 'https://api.loja.example/uploads/logo.webp' });
    const onChange = jest.fn();
    render(<CompanyLogoUpload logoUrl={null} onChange={onChange} />);

    const file = makeFile('image/png');
    chooseFile(file);

    await waitFor(() => expect(onChange).toHaveBeenCalledWith('https://api.loja.example/uploads/logo.webp'));
    expect(mockedMedia.upload).toHaveBeenCalledWith(file);
  });

  it('arquivo inválido é recusado sem chamar o servidor', async () => {
    const onChange = jest.fn();
    render(<CompanyLogoUpload logoUrl={null} onChange={onChange} />);

    chooseFile(makeFile('image/gif'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Envie uma imagem PNG, JPG ou WebP.');
    expect(mockedMedia.upload).not.toHaveBeenCalled();
    expect(onChange).not.toHaveBeenCalled();
  });

  it('falha no envio mostra erro e mantém o logo atual', async () => {
    mockedMedia.upload.mockRejectedValue(new Error('offline'));
    const onChange = jest.fn();
    render(<CompanyLogoUpload logoUrl="https://api.loja.example/uploads/antigo.png" onChange={onChange} />);

    chooseFile(makeFile('image/png'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível enviar o logo');
    expect(onChange).not.toHaveBeenCalled();
    expect(screen.getByAltText('Logo atual da empresa')).toHaveAttribute('src', 'https://api.loja.example/uploads/antigo.png');
  });

  it('com logo mostra prévia, "Trocar logo" e "Remover" limpa o logo', () => {
    const onChange = jest.fn();
    render(<CompanyLogoUpload logoUrl="https://api.loja.example/uploads/logo.png" onChange={onChange} />);

    expect(screen.getByAltText('Logo atual da empresa')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /trocar logo/i })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /remover/i }));

    expect(onChange).toHaveBeenCalledWith(null);
  });
});
