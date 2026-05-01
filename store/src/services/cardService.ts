import api from './api';
import { TENANT_HEADER } from './productService';

/**
 * Card Service - Customer saved cards management
 * Handles saved payment cards for authenticated users
 */
const cardService = {
  /**
   * Lists all saved cards for the authenticated user
   * @returns Promise with list of saved cards
   */
  listCards: async (): Promise<unknown[]> => {
    try {
      const response = await api.get('/customer/cards', { headers: TENANT_HEADER });
      return Array.isArray(response.data) ? response.data : [];
    } catch (error) {
      console.error('[cardService] Error fetching cards:', error);
      throw error;
    }
  },

  /**
   * Saves a new card token
   * @param token - Card token from payment provider
   * @returns Promise with saved card data
   */
  saveCard: async (token: string): Promise<unknown> => {
    try {
      const response = await api.post('/customer/cards', { token }, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[cardService] Error saving card:', error);
      throw error;
    }
  },

  /**
   * Deletes a saved card
   * @param cardId - ID of the card to delete
   */
  deleteCard: async (cardId: string): Promise<void> => {
    try {
      await api.delete(`/customer/cards/${cardId}`, { headers: TENANT_HEADER });
    } catch (error) {
      console.error('[cardService] Error deleting card:', error);
      throw error;
    }
  },
};

export default cardService;
