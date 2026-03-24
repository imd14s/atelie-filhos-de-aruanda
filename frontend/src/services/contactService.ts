import axios, { AxiosError } from 'axios';
import api from './api';
import { TENANT_HEADER } from './productService';

export interface ContactMessage {
    name: string;
    email: string;
    subject: string;
    message: string;
}

const contactService = {
    /**
     * Envia formulário de contato para o backend.
     * O backend enfileira um e-mail para o admin.
     */
    send: async (data: ContactMessage): Promise<void> => {
        try {
            await api.post('/contact', data, { headers: TENANT_HEADER });
        } catch (error: unknown) {
            if (axios.isAxiosError(error)) {
                throw error.response?.data || { message: 'Erro ao enviar mensagem' };
            }
            throw { message: 'Erro ao enviar mensagem' };
        }
    },
};

export default contactService;
