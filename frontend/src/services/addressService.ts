import api from './api';
import { Address } from '../types';
import { TENANT_HEADER } from './productService';

const addressService = {
    list: (): Promise<Address[]> =>
        api.get('/addresses', { headers: TENANT_HEADER }).then(r => r.data),

    create: (address: Address): Promise<Address> =>
        api.post('/addresses', address, { headers: TENANT_HEADER }).then(r => r.data),

    update: (addressId: string, address: Address): Promise<Address> =>
        api.put(`/addresses/${addressId}`, address, { headers: TENANT_HEADER }).then(r => r.data),

    delete: (addressId: string): Promise<void> =>
        api.delete(`/addresses/${addressId}`, { headers: TENANT_HEADER }).then(r => r.data),
};

export default addressService;
