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
     */
    list: (): Promise<Address[]> =>
        api.get('/addresses', { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Creates amount new address
     * @param address - Address data
     */
    create: (address: Address): Promise<Address> =>
        api.post('/addresses', address, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Updates an existing address
     * @param addressId - ID of the address to update
     * @param address - New address data
     */
    update: (addressId: string, address: Address): Promise<Address> =>
        api.put(`/addresses/${addressId}`, address, { headers: TENANT_HEADER }).then(response => response.data),

    /**
     * Deletes an address
     * @param addressId - ID of the address to delete
     */
    delete: (addressId: string): Promise<void> =>
        api.delete(`/addresses/${addressId}`, { headers: TENANT_HEADER }).then(response => response.data),
};

export default addressService;
