/* eslint-disable react-refresh/only-export-components */
import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import type { Tenant } from '../types/tenant';
import { TenantService } from '../services/TenantService';
import { api } from '../api/axios';
import { useAuth } from './AuthContext';

interface TenantContextType {
    currentTenant: Tenant | null;
    tenants: Tenant[];
    isLoading: boolean;
    switchTenant: (_tenantId: string) => void;
    refreshTenants: () => Promise<void>;
}

const TenantContext = createContext<TenantContextType>({} as TenantContextType);

export function TenantProvider({ children }: { children: ReactNode }) {
    const { isAuthenticated, isLoading: authLoading } = useAuth();
    const [tenants, setTenants] = useState<Tenant[]>([]);
    const [currentTenant, setCurrentTenant] = useState<Tenant | null>(null);
    const [isLoading, setIsLoading] = useState(true);

    const selectTenant = useCallback((tenant: Tenant) => {
        setCurrentTenant(tenant);
        localStorage.setItem('current_tenant_id', tenant.id);
        // Configurar header global para futuras requisições
        api.defaults.headers.common['X-Tenant-ID'] = tenant.id;
    }, []);

  const loadTenants = useCallback(async () => {
    try {
      const data = await TenantService.getAll();
      setTenants(data);

            // Restaurar seleção anterior ou selecionar o primeiro
            const savedId = localStorage.getItem('current_tenant_id');
            const selected = data.find(tenant => tenant.id === savedId) || data[0];

            if (selected) {
                selectTenant(selected);
            }
        } catch (error) {
            console.error('Failed to load tenants', error);
        } finally {
            setIsLoading(false);
        }
    }, [selectTenant]);

    // Só busca tenants quando há sessão válida. Deslogado (ex.: na tela de /login),
    // não dispara GET /admin/tenants — era a chamada que, ao tomar 401, fazia o
    // interceptor redirecionar/recarregar em loop.
    useEffect(() => {
        if (authLoading) return;
        if (isAuthenticated) {
            loadTenants();
        } else {
            setTenants([]);
            setCurrentTenant(null);
            setIsLoading(false);
        }
    }, [authLoading, isAuthenticated, loadTenants]);

    const switchTenant = (tenantId: string) => {
        const tenant = tenants.find(tenant => tenant.id === tenantId);
        if (tenant) {
            selectTenant(tenant);
            // Opcional: Recarregar a página para limpar estados antigos de produtos/pedidos
            window.location.reload();
        }
    };

    return (
        <TenantContext.Provider value={{ currentTenant, tenants, isLoading, switchTenant, refreshTenants: loadTenants }}>
            {children}
        </TenantContext.Provider>
    );
}

export const useTenant = () => useContext(TenantContext);
