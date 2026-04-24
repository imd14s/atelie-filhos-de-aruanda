import api from './api';
import { Address } from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Address Service - User address management
 * Handles saved addresses for authenticated users
 */
const addressService = {
  /**
   * Lists all saved addresses
   * @returns Promise with list of addresses
   */
  list: async (): Promise<Address[]> => {
    try {
      const response = await api.get('/addresses', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[addressService] Error fetching addresses:', error);
      throw error;
    }
  },

  /**
   * Creates a new address
   * @param address - Address data
   * @returns Promise with created address
   */
  create: async (address: Address): Promise<Address> => {
    try {
      const response = await api.post('/addresses', address, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[addressService] Error creating address:', error);
      throw error;
    }
  },

  /**
   * Updates an existing address
   * @param addressId - ID of the address to update
   * @param address - New address data
   * @returns Promise with updated address
   */
  update: async (addressId: string, address: Address): Promise<Address> => {
    try {
      const response = await api.put(`/addresses/${addressId}`, address, { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[addressService] Error updating address:', error);
      throw error;
    }
  },

  /**
   * Deletes an address
   * @param addressId - ID of the address to delete
   */
  deleteAddress: async (addressId: string): Promise<void> => {
    try {
      await api.delete(`/addresses/${addressId}`, { headers: TENANT_HEADER });
    } catch (error) {
      console.error('[addressService] Error deleting address:', error);
      throw error;
    }
  },
};

export default addressService;
