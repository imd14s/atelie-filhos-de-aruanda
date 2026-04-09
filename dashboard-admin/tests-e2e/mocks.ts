import { Page } from '@playwright/test';

/**
 * Mock data for Customer Messages
 */
export const mockCustomerMessages = [
  {
    id: 'msg-001',
    name: 'João Silva',
    email: 'joao@exemplo.com',
    subject: 'Dúvida sobre pedido',
    message: 'Gostaria de saber o status do meu pedido #12345',
    reply: '',
    createdAt: '2026-04-08T10:30:00Z',
    repliedAt: null,
    replied: false
  },
  {
    id: 'msg-002',
    name: 'Maria Santos',
    email: 'maria@exemplo.com',
    subject: 'Produto danificado',
    message: 'Meu produto chegou danificado, preciso de ajuda',
    reply: '',
    createdAt: '2026-04-07T15:45:00Z',
    repliedAt: null,
    replied: false
  },
  {
    id: 'msg-003',
    name: 'Pedro Oliveira',
    email: 'pedro@exemplo.com',
    subject: 'Elogio',
    message: 'Adorei o atendimento! Parabéns à equipe.',
    reply: 'Obrigado pelo elogio! Ficamos felizes em atender.',
    createdAt: '2026-04-06T09:00:00Z',
    repliedAt: '2026-04-06T14:00:00Z',
    replied: true
  }
];

/**
 * Mock data for Product Reviews
 */
export const mockProductReviews = [
  {
    id: 'rev-001',
    userName: 'Ana Costa',
    userPhotoUrl: '',
    rating: 5,
    comment: 'Produto excelente! Superou expectativas.',
    productName: 'Boneco Personalizado',
    productImage: '/images/produtos/prod-001.jpg',
    createdAt: '2026-04-08T11:00:00Z',
    approved: false,
    reply: ''
  },
  {
    id: 'rev-002',
    userName: 'Carlos Ferreira',
    userPhotoUrl: '',
    rating: 4,
    comment: 'Bom produto, mas demorou para chegar.',
    productName: 'Chaveiro Personalizado',
    productImage: '/images/produtos/prod-002.jpg',
    createdAt: '2026-04-07T16:20:00Z',
    approved: false,
    reply: ''
  },
  {
    id: 'rev-003',
    userName: 'Beatriz Lima',
    userPhotoUrl: '/images/users/user-003.jpg',
    rating: 5,
    comment: 'Maravilhoso! Vou comprar novamente.',
    productName: 'Quadro Decorativo',
    productImage: '/images/produtos/prod-003.jpg',
    mediaUrls: ['/images/reviews/rev-003-1.jpg'],
    createdAt: '2026-04-06T10:15:00Z',
    approved: true,
    reply: 'Obrigado pelo feedback! Ficamos muito felizes!'
  }
];

/**
 * Mock data for Newsletter Subscribers
 */
export const mockSubscribers = [
  {
    id: 'sub-001',
    email: 'cliente1@email.com',
    subscribedAt: '2026-04-01T10:00:00Z',
    verified: true,
    unsubscribedAt: null
  },
  {
    id: 'sub-002',
    email: 'cliente2@email.com',
    subscribedAt: '2026-04-02T14:30:00Z',
    verified: true,
    unsubscribedAt: null
  },
  {
    id: 'sub-003',
    email: 'cliente3@email.com',
    subscribedAt: '2026-04-03T09:15:00Z',
    verified: false,
    unsubscribedAt: null
  },
  {
    id: 'sub-004',
    email: 'cliente4@email.com',
    subscribedAt: '2026-03-15T11:45:00Z',
    verified: true,
    unsubscribedAt: '2026-04-05T16:00:00Z'
  }
];

/**
 * Setup API mocks for E2E tests
 */
export async function setupApiMocks(page: Page) {
  // Mock Auth API - login endpoint
  await page.route('**/api/auth/login*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        token: 'mock-jwt-token-for-testing',
        user: {
          id: 'user-001',
          email: 'admin@atelie.com',
          name: 'Admin',
          role: 'ADMIN'
        }
      })
    });
  });

  // Mock User/me endpoint for auth state
  await page.route('**/api/auth/me*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        id: 'user-001',
        email: 'admin@atelie.com',
        name: 'Admin',
        role: 'ADMIN'
      })
    });
  });

  // Mock Customer Messages API - matches MessageService.getMessages()
  // Endpoint: /api/admin/messages?replied=true|false
  await page.route('**/api/admin/messages*', async (route) => {
    const url = new URL(route.request().url());
    const repliedParam = url.searchParams.get('replied');
    
    // Skip auth-related requests
    if (route.request().url().includes('/api/auth/')) {
      await route.continue();
      return;
    }
    
    // Handle reply endpoint: POST /api/admin/messages/{id}/reply
    if (route.request().url().includes('/reply')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          ...mockCustomerMessages[0],
          replied: true,
          reply: 'Resposta enviada via teste',
          repliedAt: new Date().toISOString()
        })
      });
      return;
    }
    
    // Filter messages based on replied parameter
    let filteredMessages = [...mockCustomerMessages];
    if (repliedParam === 'true') {
      filteredMessages = mockCustomerMessages.filter(m => m.replied);
    } else if (repliedParam === 'false') {
      filteredMessages = mockCustomerMessages.filter(m => !m.replied);
    }
    
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(filteredMessages)
    });
  });

  // Mock Product Reviews API - matches ReviewService.getReviews()
  // Endpoint: /api/admin/reviews?status=all|pending|approved&size=100
  await page.route('**/api/admin/reviews*', async (route) => {
    const url = new URL(route.request().url());
    const statusParam = url.searchParams.get('status') || 'all';
    const sizeParam = url.searchParams.get('size') || '100';
    
    // Handle action endpoints (approve, reply, delete)
    if (route.request().url().includes('/approve') || 
        route.request().url().includes('/reply') ||
        (route.request().method() === 'PUT' && route.request().url().match(/\/api\/admin\/reviews\/[^/]+$/))) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true })
      });
      return;
    }
    
    // Handle delete endpoint
    if (route.request().method() === 'DELETE') {
      await route.fulfill({
        status: 204
      });
      return;
    }
    
    // Filter reviews based on status parameter
    let filteredReviews = [...mockProductReviews];
    if (statusParam === 'pending') {
      filteredReviews = mockProductReviews.filter(r => !r.approved);
    } else if (statusParam === 'approved') {
      filteredReviews = mockProductReviews.filter(r => r.approved);
    }
    
    const response = {
      content: filteredReviews,
      totalElements: filteredReviews.length,
      totalPages: 1,
      size: parseInt(sizeParam),
      number: 0
    };
    
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(response)
    });
  });

  // Mock Newsletter Subscribers API
  await page.route('**/api/newsletter/subscribers*', async (route) => {
    const url = route.request().url();
    
    if (url.includes('/api/newsletter/subscribers')) {
      const response = {
        content: mockSubscribers,
        totalElements: mockSubscribers.length,
        totalPages: 1,
        size: 20,
        number: 0
      };
      
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify(response)
      });
      return;
    }
    
    await route.continue();
  });

  // Mock Content/FAQ API
  await page.route('**/api/content*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        faq: [{ id: '1', question: 'Pergunta frequente', answer: 'Resposta' }],
        policy: [{ id: '1', title: 'Política', content: 'Conteúdo' }],
        terms: [{ id: '1', title: 'Termos', content: 'Conteúdo' }]
      })
    });
  });

  // Mock Email Queue API
  await page.route('**/api/marketing/email-queue*', async (route) => {
    const url = route.request().url();
    
    // Handle retry endpoint
    if (url.includes('/retries') && route.request().method() === 'POST') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true, message: 'E-mail(s) reenviado(s) com sucesso' })
      });
      return;
    }
    
    // Handle delete endpoint
    if (url.includes('/marketing/email-queue/') && route.request().method() === 'DELETE') {
      await route.fulfill({
        status: 204
      });
      return;
    }
    
    // Return mock email queue data
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          {
            id: 'eq-001',
            recipient: 'cliente1@example.com',
            subject: 'Promoção de Páscoa - 50%OFF',
            status: 'PENDING',
            type: 'CAMPAIGN',
            scheduledAt: '2026-04-09T10:00:00Z',
            retryCount: 0
          },
          {
            id: 'eq-002',
            recipient: 'cliente2@example.com',
            subject: 'Seu pedido foi confirmado',
            status: 'SENT',
            type: 'ORDER_CONFIRMATION',
            scheduledAt: '2026-04-08T14:00:00Z',
            sentAt: '2026-04-08T14:00:05Z',
            retryCount: 0
          },
          {
            id: 'eq-003',
            recipient: 'cliente3@example.com',
            subject: 'Você esqueceu algo no carrinho!',
            status: 'FAILED',
            type: 'ABANDONED_CART',
            scheduledAt: '2026-04-07T16:00:00Z',
            retryCount: 3,
            lastError: 'Mailbox full'
          }
        ],
        totalElements: 3,
        totalPages: 1,
        size: 20,
        number: 0
      })
    });
  });

  // Mock Abandoned Cart Settings API
  await page.route('**/api/marketing/abandoned-carts*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        enabled: true,
        triggers: [
          {
            delayMinutes: 60,
            subject: 'Você esqueceu algo especial no seu carrinho! 🛍️',
            content: '<p>Olá! Notamos que você deixou alguns itens incríveis no seu carrinho.</p>',
            signatureId: ''
          }
        ]
      })
    });
  });
}

/**
 * Setup mocks for Setup Wizard
 */
export async function setupSetupMocks(page: Page) {
  // Mock Setup Wizard API - POST /api/setup
  await page.route('**/api/setup*', async (route) => {
    if (route.request().method() === 'POST') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          success: true,
          message: 'Setup concluído com sucesso'
        })
      });
      return;
    }
    await route.continue();
  });
}

/**
 * Setup empty state mocks
 */
export async function setupEmptyMocks(page: Page) {
  await page.route('**/api/admin/messages*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([])
    });
  });

  await page.route('**/api/admin/reviews*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [],
        totalElements: 0,
        totalPages: 0,
        size: 100,
        number: 0
      })
    });
  });
}
