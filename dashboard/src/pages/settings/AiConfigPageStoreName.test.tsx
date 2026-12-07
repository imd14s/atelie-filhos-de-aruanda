import { render, waitFor, cleanup } from '../../test-utils';
import { AiConfigPage } from './AiConfigPage';
import { api } from '../../api/axios';
import { CompanyService } from '../../services/CompanyService';

jest.mock('../../api/axios', () => ({
    api: { get: jest.fn(), post: jest.fn() },
}));

jest.mock('../../services/CompanyService', () => ({
    CompanyService: { getProfile: jest.fn() },
}));

const mockedApi = api as unknown as { get: jest.Mock; post: jest.Mock };
const mockedCompany = CompanyService as unknown as { getProfile: jest.Mock };

/**
 * Lê o valor atual de um campo de texto da tela pelo atributo name.
 *
 * @param container elemento raiz renderizado
 * @param fieldName nome do campo
 * @returns valor do campo
 */
const fieldValue = (container: HTMLElement, fieldName: string): string =>
    (container.querySelector(`[name="${fieldName}"]`) as HTMLTextAreaElement).value;

afterEach(() => {
    cleanup();
    jest.clearAllMocks();
});

describe('AiConfigPage - nome da loja nos prompts padrão', () => {
    const scenarios = [
        { label: 'usa o nome fantasia da empresa', profile: { tradeName: 'Loja Cadastrada', legalName: 'Razão LTDA' }, expected: 'Loja Cadastrada' },
        { label: 'sem nome fantasia usa a razão social', profile: { tradeName: null, legalName: 'Razão LTDA' }, expected: 'Razão LTDA' },
        { label: 'empresa vazia mantém o nome padrão', profile: { tradeName: null, legalName: null }, expected: 'Ateliê Filhos de Aruanda' },
    ];

    it.each(scenarios)('$label', async ({ profile, expected }) => {
        mockedCompany.getProfile.mockResolvedValue(profile);
        mockedApi.get.mockResolvedValue({ data: [] });

        const { container } = render(<AiConfigPage />);

        await waitFor(() => expect(fieldValue(container, 'blogPrePrompt')).toContain(`redator do ${expected}`));
        expect(fieldValue(container, 'coverPrePrompt')).toContain(`blog do ${expected}`);
    });

    it('falha ao ler a empresa mantém o nome padrão', async () => {
        mockedCompany.getProfile.mockRejectedValue(new Error('offline'));
        mockedApi.get.mockResolvedValue({ data: [] });

        const { container } = render(<AiConfigPage />);

        await waitFor(() => expect(mockedApi.get).toHaveBeenCalledWith('/configs/ai'));
        expect(fieldValue(container, 'blogPrePrompt')).toContain('redator do Ateliê Filhos de Aruanda');
    });

    it('prompt salvo vence o padrão com o nome da empresa', async () => {
        mockedCompany.getProfile.mockResolvedValue({ tradeName: 'Loja Cadastrada', legalName: null });
        mockedApi.get.mockResolvedValue({ data: [{ nomeIa: 'Gemini', blogPrePrompt: 'REGRAS PRÓPRIAS' }] });

        const { container } = render(<AiConfigPage />);

        await waitFor(() => expect(fieldValue(container, 'blogPrePrompt')).toBe('REGRAS PRÓPRIAS'));
        expect(fieldValue(container, 'coverPrePrompt')).toContain('blog do Loja Cadastrada');
    });
});
