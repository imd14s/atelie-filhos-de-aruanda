import { api } from '../api/axios';
import type { Tenant, CreateTenantDTO } from '../types/tenant';

export interface TenantSetupRequest {
  name: string;
  description?: string;
  address?: string;
  city?: string;
  phone?: string;
  logoUrl?: string;
}

export interface TenantSetupResponse {
  id: string;
  name: string;
  description?: string;
  address?: string;
  city?: string;
  phone?: string;
  logoUrl?: string;
  setupComplete: boolean;
  createdAt: string;
  updatedAt: string;
}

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
  },

  getSetupStatus: async (): Promise<TenantSetupResponse> => {
    const { data } = await api.get<TenantSetupResponse>('/admin/tenant-setup');
    return data;
  },

  saveSetup: async (request: TenantSetupRequest): Promise<TenantSetupResponse> => {
    const { data } = await api.post<TenantSetupResponse>('/admin/tenant-setup', request);
    return data;
  },

  updateSetup: async (request: TenantSetupRequest): Promise<TenantSetupResponse> => {
    const { data } = await api.put<TenantSetupResponse>('/admin/tenant-setup', request);
    return data;
  },

  validateSetup: async (): Promise<{ complete: boolean }> => {
    const { data } = await api.get<{ complete: boolean }>('/admin/tenant-setup/validate');
    return data;
  }
};