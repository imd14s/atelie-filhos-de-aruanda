import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import { AiConfigPage } from './AiConfigPage';
import { api } from '../../api/axios';

jest.mock('../../api/axios', () => ({
    api: { get: jest.fn(), post: jest.fn() },
}));

const mockedApi = api as unknown as { get: jest.Mock; post: jest.Mock };

afterEach(() => {
    cleanup();
    jest.clearAllMocks();
});

describe('AiConfigPage (Vertex)', () => {
    it('carrega a config existente e indica que o Service Account está configurado (sem expor o segredo)', async () => {
        mockedApi.get.mockResolvedValue({
            data: [{ nomeIa: 'Gemini', provider: 'vertex', projectId: 'proj-123', location: 'us-central1', model: 'gemini-1.5-flash-002', serviceAccountConfigured: true }],
        });
        mockedApi.post.mockResolvedValue({ data: {} });

        render(<AiConfigPage />);

        expect(await screen.findByDisplayValue('proj-123')).toBeInTheDocument();
        expect(screen.getByText(/configurado/i)).toBeInTheDocument();
        // o segredo nunca é exibido: o textarea do SA JSON começa vazio
        const saField = screen.getByPlaceholderText(/rotacionar a credencial/i) as HTMLTextAreaElement;
        expect(saField.value).toBe('');
    });

    it('ao salvar com novo Service Account, envia ao backend e limpa o campo (rotação)', async () => {
        mockedApi.get.mockResolvedValue({ data: [] });
        mockedApi.post.mockResolvedValue({ data: {} });

        render(<AiConfigPage />);

        const saField = await screen.findByPlaceholderText(/Service Account/i);
        fireEvent.change(saField, { target: { value: '{"type":"service_account"}', name: 'serviceAccountJson' } });
        fireEvent.click(screen.getByRole('button', { name: /salvar/i }));

        await waitFor(() => expect(mockedApi.post).toHaveBeenCalledWith('/configs/ai',
            expect.objectContaining({ serviceAccountJson: '{"type":"service_account"}', provider: 'vertex' })));
        // depois de salvar a rotação, o campo do segredo é limpo
        await waitFor(() => expect((saField as HTMLTextAreaElement).value).toBe(''));
    });
});
