import { test as base, Page } from '@playwright/test';

const mockOrders = [
  {
    id: 'ORDER-123',
    customerName: 'João Silva',
    customerEmail: 'joao@email.com',
    total: 150.00,
    status: 'PENDING',
    createdAt: '2024-01-15T10:30:00Z',
    items: [
      { id: '1', name: 'Produto Teste', quantity: 2, price: 75.00 }
    ],
    shippingAddress: {
      street: 'Rua Teste',
      city: 'São Paulo',
      state: 'SP',
      zipCode: '01001000'
    }
  },
  {
    id: 'ORDER-456',
    customerName: 'Maria Santos',
    customerEmail: 'maria@email.com',
    total: 200.00,
    status: 'PAID',
    createdAt: '2024-01-14T15:45:00Z',
    items: [
      { id: '2', name: 'Produto Exemplo', quantity: 1, price: 200.00 }
    ],
    shippingAddress: {
      street: 'Av. Example',
      city: 'Rio de Janeiro',
      state: 'RJ',
      zipCode: '20010000'
    }
  },
  {
    id: 'ORDER-789',
    customerName: 'Pedro Oliveira',
    customerEmail: 'pedro@email.com',
    total: 89.90,
    status: 'SHIPPED',
    createdAt: '2024-01-13T09:00:00Z',
    items: [
      { id: '3', name: 'Item Qualquer', quantity: 3, price: 29.97 }
    ],
    shippingAddress: {
      street: 'Rua ABC',
      city: 'Belo Horizonte',
      state: 'MG',
      zipCode: '30110000'
    }
  }
];

export function setupOrderMocks(page: Page) {
  page.on('route', (route) => {
    const url = route.request().url();
    
    if (url.includes('/api/orders') || url.endsWith('/orders')) {
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: mockOrders,
          totalElements: mockOrders.length,
          totalPages: 1
        })
      });
    }
  });
}

export const test = base.extend<{ setupOrderMocks: void }>({
  setupOrderMocks: async ({ page }, use) => {
    setupOrderMocks(page);
    await use();
  }
});
