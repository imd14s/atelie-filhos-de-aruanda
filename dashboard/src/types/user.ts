export type Role = 'ADMIN' | 'EMPLOYEE' | 'CUSTOMER';

export interface User {
    id: string;
    name: string;
    email: string;
    role: Role;
    active: boolean;
    subscribedNewsletter?: boolean;
    createdAt: string;
    cellphone?: string;
    birthDate?: string;
    gender?: string;
    permissions?: string[];
    lastLogin?: string;
    avatarUrl?: string;
}

export interface CreateUserDTO {
    name: string;
    email: string;
    password?: string;
    role: Role;
    cellphone?: string;
    birthDate?: string;
    gender?: string;
}
