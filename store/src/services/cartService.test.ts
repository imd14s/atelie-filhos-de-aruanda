import { cartService } from './cartService';
import { Product, CartItem } from '../types';
import api from './api';

describe('cartService', () => {
    const mockProduct: Product = {
        id: '1',
        name: 'Vela de Sete Linhas',
        price: 45.90,
        images: ['/images/velas.webp'],
        description: 'Vela artesanal',
        categoryId: 'cat1',
        stock: 10,
        active: true,
        slug: 'vela-sete-linhas',
        averageRating: 0,
        totalReviews: 0,
        variants: []
    };

beforeEach(() => {
  localStorage.clear();
  jest.resetAllMocks();
  // jest.jest.Mock default for api calls
  (api.get as jest.Mock).mockResolvedValue({ data: { items: [] } });
  (api.post as jest.Mock).mockResolvedValue({ data: {} });
  (api.put as jest.Mock).mockResolvedValue({ data: {} });
  (api.delete as jest.Mock).mockResolvedValue({ data: {} });
});

    it('should start with an empty cart for guest', async () => {
        const items = await cartService.get();
        expect(items).toEqual([]);
        expect(localStorage.getItem('cart_guest')).toBe(null);
    });

    it('should add a product and save to localStorage (guest)', async () => {
        await cartService.add(mockProduct, 2);
        const items = await cartService.get();
        
        expect(items).toHaveLength(1);
        expect(items[0]).toMatchObject({
            id: '1',
            quantity: 2,
            variantId: ''
        });
        
        const stored = JSON.parse(localStorage.getItem('cart_guest') || '[]');
        expect(stored).toHaveLength(1);
    });

    it('should handle different variants of the same product', async () => {
        await cartService.add(mockProduct, 1, 'v1');
        await cartService.add(mockProduct, 2, 'v2');
        
        const items = await cartService.get();
        expect(items).toHaveLength(2);
        expect(items.find(item => item.variantId === 'v1')?.quantity).toBe(1);
        expect(items.find(item => item.variantId === 'v2')?.quantity).toBe(2);
    });

    it('should sync with API when user is logged in', async () => {
        const user = { id: 'user123', email: 'test@test.com' };
        localStorage.setItem('user', JSON.stringify(user));
        localStorage.setItem('token', 'fake-token');
        
        const remoteItems: CartItem[] = [
            { id: '1', name: 'Remote', price: 10, images: [], quantity: 5, variantId: '' }
        ];
        (api.get as jest.Mock).mockResolvedValue({ data: { items: remoteItems } });

        const items = await cartService.get();
        
        expect(api.get).toHaveBeenCalledWith('/cart', expect.anything());
        expect(items).toEqual(remoteItems);
        
        // Should also save to user-specific local storage
        const stored = JSON.parse(localStorage.getItem('cart_user_user123') || '[]');
        expect(stored).toEqual(remoteItems);
    });

  it('should call sync API on save if user is logged in', async () => {
    const user = { id: 'user123' };
    localStorage.setItem('user', JSON.stringify(user));
    localStorage.setItem('token', 'fake-token');

    const items: CartItem[] = [{ id: '1', name: 'Item', price: 10, images: [], quantity: 1, variantId: '' }];
    await cartService.save(items);

    expect(api.put).toHaveBeenCalledWith('/cart', { items: expect.arrayContaining([
      expect.objectContaining({ id: '1', quantity: 1 })
    ]) }, expect.anything());
  });

    it('should migrate old image schema (string to array)', async () => {
        const oldCart = [
            { id: '1', name: 'Old', price: 10, image: 'img.png', quantity: 1, variantId: '' }
        ];
        localStorage.setItem('cart_guest', JSON.stringify(oldCart));

        const items = await cartService.get();
        expect(items[0].images).toEqual(['img.png']);
        expect((items[0] as unknown as { image?: string }).image).toBeUndefined();
    });

    it('should update quantity correctly', async () => {
        await cartService.add(mockProduct, 1);
        await cartService.updateQuantity('1', 5);
        
        const items = await cartService.get();
        expect(items[0].quantity).toBe(5);
    });

    it('should remove item accurately with variantId', async () => {
        await cartService.add(mockProduct, 1, 'v1');
        await cartService.add(mockProduct, 1, 'v2');
        
        await cartService.remove('1', 'v1');
        
        const items = await cartService.get();
        expect(items).toHaveLength(1);
        expect(items[0].variantId).toBe('v2');
    });

    it('should clear cart and call API (user)', async () => {
        const user = { id: 'user123' };
        localStorage.setItem('user', JSON.stringify(user));
        localStorage.setItem('token', 'fake-token');
        localStorage.setItem('cart_user_user123', JSON.stringify([{ id: '1' }]));

        await cartService.clear();
        
        expect(localStorage.getItem('cart_user_user123')).toBe(null);
        expect(api.delete).toHaveBeenCalledWith('/cart', expect.anything());
    });

  it('should migrate guest cart to user cart on migrate()', async () => {
    const guestItems = [{ id: '1', name: 'Guest', price: 10, images: [], quantity: 1, variantId: '' }];
    localStorage.setItem('cart_guest', JSON.stringify(guestItems));

    // Simular login
    localStorage.setItem('user', JSON.stringify({ id: 'user123' }));
    localStorage.setItem('token', 'fake-token');

    await cartService.migrate('user123');

    const storedUser = JSON.parse(localStorage.getItem('cart_user_user123') || '[]');
    expect(storedUser).toEqual(guestItems);
    expect(localStorage.getItem('cart_guest')).toBe(null);
    expect(api.put).toHaveBeenCalledWith('/cart', { items: expect.arrayContaining([
      expect.objectContaining({ id: '1', quantity: 1 })
    ]) }, expect.anything());
  });
});
