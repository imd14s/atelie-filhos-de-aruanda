export interface User {
    id: string;
    name: string;
    email: string;
    role: string;
    emailVerified: boolean;
    photoUrl?: string;
    googleId?: string;
    subscribedNewsletter?: boolean;
    cellphone?: string;
    birthDate?: string;
    gender?: string;
    document?: string;
    documentType?: string;
}

export interface LoginResponse {
    token: string;
    id: string;
    name: string;
    email: string;
    role: string;
    emailVerified: boolean;
    photoUrl?: string;
    googleId?: string;
    subscribedNewsletter?: boolean;
    cellphone?: string;
    birthDate?: string;
    gender?: string;
    document?: string;
    documentType?: string;
}

export interface AuthState {
    user: User | null;
    token: string | null;
    isAuthenticated: boolean;
}
