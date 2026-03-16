export interface User {
    id: string;
    name: string;
    email: string;
    role: string;
    emailVerified: boolean;
    photoUrl?: string;
    googleId?: string;
    subscribedNewsletter?: boolean;
    phone?: string;
    cellphone?: string;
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
    phone?: string;
    cellphone?: string;
}

export interface AuthState {
    user: User | null;
    token: string | null;
    isAuthenticated: boolean;
}
