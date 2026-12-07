/**
 * DDT — EmailPreviewPanel com texto de prévia escrito pelo admin.
 * Scenario id legend: T## happy path · BV## boundary.
 */
import { render, screen, waitFor } from '@testing-library/react';
import { EmailPreviewPanel } from '../EmailPreviewPanel';
import { api } from '../../../api/axios';

jest.mock('../../../api/axios', () => ({
    api: {
        get: jest.fn(),
        post: jest.fn(),
    },
}));

const mockedGet = api.get as jest.Mock;
const mockedPost = api.post as jest.Mock;
const RENDER_URL = '/marketing/email-preview/render';

/**
 * Renders the panel with the given inbox preview text.
 * @param preheader text typed by the admin
 * @returns testing-library render result
 */
const renderPanel = (preheader: string) => render(
    <EmailPreviewPanel
        automationType="USER_VERIFY"
        subject="Verificação de Conta"
        content="<p>Olá {{name}}</p>"
        signatureId={null}
        preheader={preheader}
        onClose={jest.fn()}
        debounceMs={0}
    />
);

/** Returns the body of the last render request. */
const lastRenderBody = (): Record<string, unknown> => {
    const calls = mockedPost.mock.calls.filter(call => call[0] === RENDER_URL);
    return calls[calls.length - 1][1] as Record<string, unknown>;
};

describe('EmailPreviewPanel — texto de prévia', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        mockedGet.mockResolvedValue({ data: [{ id: 'default', label: 'Padrão' }] });
        mockedPost.mockResolvedValue({
            data: {
                subject: 'Verificação de Conta',
                html: '<html></html>',
                preheader: 'Maria, seu código chegou',
                unfilledPlaceholders: [],
                sizeBytes: 1024,
            },
        });
    });

    it('T01: envia o texto escrito para a prévia e mostra o resultado na caixa de entrada', async () => {
        renderPanel('{{name}}, seu código chegou');

        expect(await screen.findByText('Maria, seu código chegou')).toBeInTheDocument();
        expect(lastRenderBody().preheader).toBe('{{name}}, seu código chegou');
    });

    it('BV01: texto em branco não é enviado (prévia usa o texto automático)', async () => {
        renderPanel('   ');

        await waitFor(() => expect(mockedPost).toHaveBeenCalled());
        expect(lastRenderBody()).not.toHaveProperty('preheader', expect.anything());
    });
});
