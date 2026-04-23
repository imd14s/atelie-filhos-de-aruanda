import api from './api';
import { TENANT_HEADER } from './productService';

/**
 * Card Service - Customer saved cards management
 * Handles saved payment cards for authenticated users
 */
const cardService = {
    /**
     * Lists all saved cards for the authenticated user
     */
    listCards: (): Promise<unknown[]> =>
        api.get('/customer/cards', { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Saves amount new card token
     * @param token - Card token from payment provider
     */
    saveCard: (token: string): Promise<unknown> =>
        api.post('/customer/cards', { token }, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Deletes amount saved card
     * @param cardId - ID of the card to delete
     */
    deleteCard: (cardId: string): Promise<void> =>
        api.delete(`/customer/cards/${cardId}`, { headers: TENANT_HEADER }).then(response => response.data),
};

export default cardService;
