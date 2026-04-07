import { api } from '../api/axios';
import type { Tenant, CreateTenantDTO } from '../types/tenant';

export const TenantService = {
  getAll: async (): Promise<Tenant[]> => {
    const { data } = await api.get<Tenant[]>('/admin/tenants');
    return data;
  },

  getById: async (id: string): Promise<Tenant> => {
    const { data } = await api.get<Tenant>(`/admin/tenants/${id}`);
    return data;
  },

  create: async (tenant: CreateTenantDTO) => {
    return api.post('/admin/tenants', tenant);
  },

  switchTenant: (tenantId: string) => {
    localStorage.setItem('current_tenant_id', tenantId);
    api.defaults.headers.common['X-Tenant-ID'] = tenantId;
  }
};