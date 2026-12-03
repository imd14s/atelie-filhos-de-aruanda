import { useCallback, useState } from 'react';

interface ProductImageLightboxState {
    isOpen: boolean;
    images: string[];
    initialIndex: number;
    title: string;
}

const initialState: ProductImageLightboxState = {
    isOpen: false,
    images: [],
    initialIndex: 0,
    title: '',
};

export function useProductImageLightbox() {
    const [state, setState] = useState<ProductImageLightboxState>(initialState);

    const open = useCallback((images: string[], title = '', initialIndex = 0) => {
        if (!images || images.length === 0) return;
        setState({
            isOpen: true,
            images,
            initialIndex: Math.min(Math.max(initialIndex, 0), images.length - 1),
            title,
        });
    }, []);

    const close = useCallback(() => {
        setState(initialState);
    }, []);

    return {
        ...state,
        open,
        close,
    };
}
