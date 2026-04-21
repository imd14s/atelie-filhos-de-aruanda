import axios, { AxiosError } from 'axios';
import api from './api';
import { TENANT_HEADER } from './productService';

export interface ContactMessage {
    name: string;
    email: string;
    subject: string;
    message: string;
}

/**
 * Contact Service - Contact form submission
 * Handles contact form submissions to admin
 */
const contactService = {
    /**
     * Sends contact form to backend
     * Backend queues an email to admin
     * @param data - Contact message data
     */
    send: async (data: ContactMessage): Promise<void> => {
        try {
            await api.post('/contact', data, { headers: TENANT_HEADER });
        } catch (error: unknown) {
            if (axios.isAxiosError(error)) {
                throw error.response?.data || { message: 'Error sending message' };
            }
            throw { message: 'Error sending message' };
        }
    },
};

export default contactService;
