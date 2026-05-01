import { api } from '../api/axios';

export interface CustomerMessage {
    id: string;
    name: string;
    email: string;
    subject: string;
    message: string;
    reply?: string;
    createdAt: string;
    repliedAt?: string;
    replied: boolean;
}

const MessageService = {
    getMessages: async (replied?: boolean): Promise<CustomerMessage[]> => {
        const response = await api.get('/admin/messages', {
            params: { replied }
        });
        return response.data;
    },

    replyMessage: async (id: string, reply: string): Promise<CustomerMessage> => {
        const response = await api.post(`/admin/messages/${id}/reply`, { reply });
        return response.data;
    }
};

export default MessageService;
