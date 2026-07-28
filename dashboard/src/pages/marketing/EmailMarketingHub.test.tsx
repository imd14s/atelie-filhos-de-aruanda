import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import EmailMarketingHub from './EmailMarketingHub';
import { api } from '../../api/axios';
import { MediaService } from '../../services/MediaService';

jest.mock('../../api/axios', () => ({
    api: {
        get: jest.fn(),
        post: jest.fn(),
        put: jest.fn(),
        delete: jest.fn(),
    }
}));

jest.mock('../../services/MediaService', () => ({
    MediaService: {
        upload: jest.fn(),
    }
}));

jest.mock('../../components/common/RichTextEditor', () => ({
    RichTextEditor: ({ value, onChange }: { value: string; onChange: (value: string) => void }) => (
        <textarea data-testid="rich-text-editor" value={value} onChange={event => onChange(event.target.value)} />
    )
}));

jest.mock('../../utils/imageUtils', () => ({
    getImageUrl: (url: string) => url,
}));

const flushPromises = () => new Promise(resolve => setTimeout(resolve, 0));

const renderHub = () => render(
    <MemoryRouter>
        <EmailMarketingHub />
    </MemoryRouter>
);

describe('EmailMarketingHub', () => {
    beforeEach(() => {
        jest.clearAllMocks();
        (api.get as jest.Mock).mockImplementation((url: string) => {
            if (url.includes('/marketing/metrics')) return Promise.resolve({ data: { emailsSent: 0, verifiedUsers: 0, totalNewsletter: 0 } });
            if (url.includes('/marketing/email-queue')) return Promise.resolve({ data: { content: [] } });
            if (url.includes('/marketing/email-templates')) return Promise.resolve({ data: { content: [] } });
            if (url.includes('/marketing/signatures')) return Promise.resolve({ data: { content: [] } });
            if (url.includes('/marketing/campaigns')) return Promise.resolve({ data: { content: [] } });
            if (url.includes('/admin/smtp-config')) return Promise.resolve({ data: { content: [] } });
            if (url.includes('/default-html/')) return Promise.resolve({ data: '<p>Default content</p>' });
            return Promise.resolve({ data: {} });
        });
    });

    const openDesignTab = async () => {
        const designTab = await screen.findByRole('button', { name: /Criação/i });
        fireEvent.click(designTab);
    };

    const openSignaturesSubTab = async () => {
        const subTab = await screen.findByRole('button', { name: /Assinaturas Digitais/i });
        fireEvent.click(subTab);
    };

    const openAutomationsSubTab = async () => {
        const subTab = await screen.findByRole('button', { name: /Automações/i });
        fireEvent.click(subTab);
    };

    describe('Logo upload (deferred to save)', () => {
        it('does not call MediaService.upload when a file is selected', async () => {
            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const fileInputs = document.querySelectorAll('input[type="file"]');
            const logoInput = fileInputs[0] as HTMLInputElement;
            const fakeFile = new File(['(binary)'], 'logo.png', { type: 'image/png' });

            Object.defineProperty(logoInput, 'files', { value: [fakeFile], configurable: true });
            fireEvent.change(logoInput);
            await flushPromises();

            expect(MediaService.upload).not.toHaveBeenCalled();
        });

        it('calls MediaService.upload once when the user submits the signature form', async () => {
            (MediaService.upload as jest.Mock).mockResolvedValue({ url: 'https://cdn.local/logo.png' });
            (api.post as jest.Mock).mockResolvedValue({ data: { id: 'sig-1' } });

            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const fileInputs = document.querySelectorAll('input[type="file"]');
            const logoInput = fileInputs[0] as HTMLInputElement;
            const fakeFile = new File(['(binary)'], 'logo.png', { type: 'image/png' });
            Object.defineProperty(logoInput, 'files', { value: [fakeFile], configurable: true });
            fireEvent.change(logoInput);

            expect(MediaService.upload).not.toHaveBeenCalled();

            // Submit via form (evita bloqueio por inputs required no jsdom).
            const saveButton = await screen.findByRole('button', { name: /Salvar Assinatura/i });
            const form = saveButton.closest('form');
            if (!form) throw new Error('Signature form not found');
            fireEvent.submit(form);

            await waitFor(() => {
                expect(MediaService.upload).toHaveBeenCalledTimes(1);
                expect(MediaService.upload).toHaveBeenCalledWith(fakeFile, expect.any(Function));
            });
            await waitFor(() => {
                expect(api.post).toHaveBeenCalledWith(
                    '/marketing/signatures',
                    expect.objectContaining({ logoUrl: 'https://cdn.local/logo.png' })
                );
            });
        });
    });

    describe('Signature list edit and delete', () => {
        const existingSignature = {
            id: 'sig-1',
            name: 'Assinatura Principal',
            ownerName: 'Everson',
            role: 'Direção',
            storeName: 'Ateliê',
            whatsapp: '(11) 90000-0000',
            email: 'admin@atelie.com',
            storeUrl: 'https://mundodearuanda.com.br',
            logoUrl: '',
            motto: 'Axé'
        };

        const mockListWithOneSignature = () => {
            (api.get as jest.Mock).mockImplementation((url: string) => {
                if (url.includes('/marketing/signatures')) {
                    return Promise.resolve({ data: { content: [existingSignature] } });
                }
                if (url.includes('/marketing/email-templates')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/marketing/metrics')) return Promise.resolve({ data: { emailsSent: 0, verifiedUsers: 0, totalNewsletter: 0 } });
                if (url.includes('/marketing/email-queue')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/marketing/campaigns')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/admin/smtp-config')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/default-html/')) return Promise.resolve({ data: '<p>Default content</p>' });
                return Promise.resolve({ data: {} });
            });
        };

        it('loads signature into form when edit button is clicked', async () => {
            mockListWithOneSignature();
            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const editButton = await screen.findByTestId('signature-edit-sig-1');
            fireEvent.click(editButton);

            const ownerInput = await screen.findByDisplayValue('Everson');
            expect(ownerInput).toBeInTheDocument();
        });

        it('submitting after edit triggers PUT with selectedSignatureId', async () => {
            mockListWithOneSignature();
            (MediaService.upload as jest.Mock).mockResolvedValue({ url: '' });
            (api.put as jest.Mock).mockResolvedValue({ data: { ...existingSignature, ownerName: 'Outro Nome' } });

            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const editButton = await screen.findByTestId('signature-edit-sig-1');
            fireEvent.click(editButton);

            const ownerInput = await screen.findByDisplayValue('Everson') as HTMLInputElement;
            fireEvent.change(ownerInput, { target: { value: 'Outro Nome' } });

            const saveButton = await screen.findByRole('button', { name: /Salvar Assinatura/i });
            const form = saveButton.closest('form');
            if (!form) throw new Error('Signature form not found');
            fireEvent.submit(form);

            await waitFor(() => {
                expect(api.put).toHaveBeenCalledWith(
                    '/marketing/signatures/sig-1',
                    expect.objectContaining({ ownerName: 'Outro Nome' })
                );
            });
            expect(api.post).not.toHaveBeenCalledWith('/marketing/signatures', expect.anything());
        });

        it('clicking delete asks for confirmation and calls DELETE', async () => {
            mockListWithOneSignature();
            (api.delete as jest.Mock).mockResolvedValue({});
            const confirmSpy = jest.spyOn(window, 'confirm').mockReturnValue(true);

            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const deleteButton = await screen.findByTestId('signature-delete-sig-1');
            fireEvent.click(deleteButton);

            await waitFor(() => {
                expect(confirmSpy).toHaveBeenCalled();
                expect(api.delete).toHaveBeenCalledWith('/marketing/signatures/sig-1');
            });

            confirmSpy.mockRestore();
        });

        it('cancels delete when user dismisses confirmation', async () => {
            mockListWithOneSignature();
            (api.delete as jest.Mock).mockResolvedValue({});
            const confirmSpy = jest.spyOn(window, 'confirm').mockReturnValue(false);

            renderHub();
            await openDesignTab();
            await openSignaturesSubTab();

            const deleteButton = await screen.findByTestId('signature-delete-sig-1');
            fireEvent.click(deleteButton);

            await flushPromises();
            expect(api.delete).not.toHaveBeenCalled();

            confirmSpy.mockRestore();
        });
    });

    describe('Automation trigger template selector', () => {
        it('renders a select with existing templates and assigns on change', async () => {
            const existingTemplate = {
                id: 'tpl-1',
                name: 'Boas-vindas Customizado',
                subject: 'Bem-vindo!',
                content: '<p>Olá</p>',
                signatureId: null,
                automationType: '',
                active: true,
            };
            (api.get as jest.Mock).mockImplementation((url: string) => {
                if (url.includes('/marketing/email-templates')) {
                    return Promise.resolve({ data: { content: [existingTemplate] } });
                }
                if (url.includes('/marketing/signatures')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/marketing/metrics')) return Promise.resolve({ data: { emailsSent: 0, verifiedUsers: 0, totalNewsletter: 0 } });
                if (url.includes('/marketing/email-queue')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/marketing/campaigns')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/admin/smtp-config')) return Promise.resolve({ data: { content: [] } });
                if (url.includes('/default-html/')) return Promise.resolve({ data: '<p>Default content</p>' });
                return Promise.resolve({ data: {} });
            });
            (api.put as jest.Mock).mockResolvedValue({ data: { ...existingTemplate, automationType: 'USER_VERIFY' } });

            renderHub();
            await openDesignTab();
            await openAutomationsSubTab();

            const triggerSelect = await screen.findByTestId('trigger-select-USER_VERIFY') as HTMLSelectElement;
            expect(triggerSelect).toBeInTheDocument();
            expect(triggerSelect.value).toBe('');

            fireEvent.change(triggerSelect, { target: { value: 'tpl-1' } });

            await waitFor(() => {
                expect(api.put).toHaveBeenCalledWith(
                    '/marketing/email-templates/tpl-1',
                    expect.objectContaining({ automationType: 'USER_VERIFY' })
                );
            });
        });
    });
});
