/**
 * DDT — EmailPreviewPanel: prévia fiel com dados simulados.
 * Scenario id legend: T## happy path · BV## boundary · SEC## security.
 */
import type { ComponentProps } from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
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

interface RenderResponse {
    subject: string;
    html: string;
    preheader: string;
    unfilledPlaceholders: string[];
    sizeBytes: number;
}

const baseRender: RenderResponse = {
    subject: 'Recebemos seu pedido #AFA-1',
    html: '<html><body><p>Olá Maria</p></body></html>',
    preheader: 'Olá Maria, recebemos seu pedido',
    unfilledPlaceholders: [],
    sizeBytes: 2048,
};

const scenarios = [
    { id: 'default', label: 'Pedido padrão (2 itens)' },
    { id: 'large_order', label: 'Pedido grande (10 itens, cupom e frete)' },
];

const renderPanel = (overrides: Partial<ComponentProps<typeof EmailPreviewPanel>> = {}) => render(
    <EmailPreviewPanel
        automationType="ORDER_CONFIRM"
        subject="Recebemos seu pedido #{{{order_id}}}"
        content="<p>Olá {{{customer_name}}}</p>"
        signatureId={null}
        onClose={jest.fn()}
        debounceMs={0}
        {...overrides}
    />
);

/** Returns the body of the last POST sent to the given URL. */
const lastPostBody = (url: string): Record<string, unknown> => {
    const calls = mockedPost.mock.calls.filter(call => call[0] === url);
    return calls[calls.length - 1][1] as Record<string, unknown>;
};

describe('EmailPreviewPanel', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        mockedGet.mockResolvedValue({ data: scenarios });
        mockedPost.mockImplementation((url: string) => url.endsWith('/render')
            ? Promise.resolve({ data: baseRender })
            : Promise.resolve({ data: { recipient: 'admin@test.com', subject: '[TESTE] Recebemos' } }));
    });

    it('T01: carrega cenários e renderiza o conteúdo em edição em segundo plano', async () => {
        renderPanel();

        await screen.findByText('Recebemos seu pedido #AFA-1');
        expect(mockedGet).toHaveBeenCalledWith('/marketing/email-preview/scenarios/ORDER_CONFIRM');
        const renderCall = mockedPost.mock.calls.find(call => call[0] === '/marketing/email-preview/render');
        expect(renderCall?.[1]).toEqual({
            automationType: 'ORDER_CONFIRM',
            subject: 'Recebemos seu pedido #{{{order_id}}}',
            content: '<p>Olá {{{customer_name}}}</p>',
            signatureId: null,
            scenarioId: 'default',
        });
        expect(renderCall?.[2]).toEqual({ backgroundRequest: true });
        expect(screen.getByText('Olá Maria, recebemos seu pedido')).toBeInTheDocument();
    });

    it('T02: trocar cenário renderiza de novo com o cenário escolhido', async () => {
        renderPanel();
        await screen.findByText('Recebemos seu pedido #AFA-1');

        fireEvent.change(await screen.findByLabelText('Cenário de dados'), { target: { value: 'large_order' } });

        await waitFor(() => expect(lastPostBody('/marketing/email-preview/render').scenarioId).toBe('large_order'));
    });

    it('T03: alterna largura entre computador (700px) e celular (375px)', async () => {
        renderPanel();
        const frame = await screen.findByTitle('Prévia do e-mail');
        expect(frame).toHaveStyle({ width: '700px' });

        fireEvent.click(screen.getByRole('button', { name: 'Celular' }));

        expect(screen.getByTitle('Prévia do e-mail')).toHaveStyle({ width: '375px' });
    });

    it('T04: avisa sobre campos não preenchidos', async () => {
        mockedPost.mockResolvedValue({ data: { ...baseRender, unfilledPlaceholders: ['tracking_url', 'cupom'] } });
        renderPanel();

        expect(await screen.findByText(/Campos sem valor/)).toHaveTextContent('{{{tracking_url}}}');
        expect(screen.getByText(/Campos sem valor/)).toHaveTextContent('{{{cupom}}}');
    });

    it('BV01: avisa quando o e-mail passa de 102KB (Gmail corta)', async () => {
        mockedPost.mockResolvedValue({ data: { ...baseRender, sizeBytes: 110 * 1024 } });
        renderPanel();

        expect(await screen.findByText(/Gmail corta/)).toBeInTheDocument();
    });

    it('T05: enviar teste mostra o e-mail de destino', async () => {
        renderPanel();
        await screen.findByText('Recebemos seu pedido #AFA-1');

        fireEvent.click(screen.getByRole('button', { name: /Enviar teste para meu e-mail/ }));

        expect(await screen.findByText(/admin@test\.com/)).toBeInTheDocument();
        expect(lastPostBody('/marketing/email-preview/send-test').scenarioId).toBe('default');
    });

    it('T06: erro no envio de teste mostra a mensagem do servidor', async () => {
        mockedPost.mockImplementation((url: string) => url.endsWith('/render')
            ? Promise.resolve({ data: baseRender })
            : Promise.reject({
                isAxiosError: true,
                response: { data: { detail: 'Aguarde 30 segundos entre um e-mail de teste e outro.' } },
            }));
        renderPanel();
        await screen.findByText('Recebemos seu pedido #AFA-1');

        fireEvent.click(screen.getByRole('button', { name: /Enviar teste para meu e-mail/ }));

        expect(await screen.findByText(/Aguarde 30 segundos/)).toBeInTheDocument();
    });

    it('T07: sem tipo de automação usa cenário padrão local, sem buscar cenários', async () => {
        renderPanel({ automationType: null });

        await screen.findByText('Recebemos seu pedido #AFA-1');
        expect(mockedGet).not.toHaveBeenCalled();
        expect(lastPostBody('/marketing/email-preview/render').automationType).toBeNull();
    });

    it('T08: falha ao renderizar mostra erro na prévia', async () => {
        mockedPost.mockRejectedValue(new Error('rede'));
        renderPanel();

        expect(await screen.findByText(/Não foi possível gerar a prévia/)).toBeInTheDocument();
    });

    it('SEC01: iframe não permite scripts', async () => {
        renderPanel();
        const frame = await screen.findByTitle('Prévia do e-mail');

        expect(frame.getAttribute('sandbox')).not.toContain('allow-scripts');
    });
});
