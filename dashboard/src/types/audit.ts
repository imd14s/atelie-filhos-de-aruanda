export interface AuditLog {
    id: string;
    action: 'CREATE' | 'UPDATE' | 'DELETE' | 'LOGIN' | 'LOGOUT' | 'ERROR' | 'WARN' | 'INFO';
    resource: 'PRODUCT' | 'ORDER' | 'CONFIG' | 'USER' | 'TENANT' | 'MARKETING' | 'SYSTEM';
    resourceId?: string;
    details: string;
    performedBy: {
        id: string;
        name: string;
        email: string;
    };
    timestamp: string;
    tenantId: string;
}
