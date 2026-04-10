import { Page } from '@playwright/test';

/**
 * Helper function to perform mock login for E2E tests
 * Use this in beforeEach or at the start of tests that require authentication
 * @param page - Playwright page object
 * @param additionalMocks - Optional function to setup additional mocks before navigation
 */
export async function mockLogin(page: Page, additionalMocks?: (page: Page) => Promise<void>) {
  // Setup auth mocks FIRST before any navigation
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
      }),
      headers: {
        'Set-Cookie': 'auth_token_admin=mock-jwt-token-for-testing; Path=/; HttpOnly; SameSite=Lax'
      }
    });
  });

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

  // Setup additional mocks if provided
  if (additionalMocks) {
    await additionalMocks(page);
  }

  // Navigate to login and perform login
  await page.goto('/login');
  await page.waitForLoadState('domcontentloaded');

  const emailInput = page.getByPlaceholder("admin@atelie.com");
  await emailInput.fill('admin@atelie.com');
  await page.getByPlaceholder("••••••").fill('***REMOVED***');
  await page.getByRole('button', { name: /Entrar|Acessar/i }).click();

  // Wait for navigation to complete
  try {
    await page.waitForURL(/\/dashboard|\/$/, { timeout: 15000 });
  } catch {
    // Continue anyway if redirect doesn't happen
  }

  // Wait for page to stabilize
  await page.waitForLoadState('networkidle').catch(() => {});
}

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

  // Mock Favorites Ranking API
  await page.route('**/api/favorites/ranking', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([
        { productId: 'prod-001', productName: 'Vestido Floral Vermelho', productImage: '', productPrice: 189.90, favCount: 150 },
        { productId: 'prod-002', productName: 'Saia Midi Azul', productImage: '', productPrice: 129.90, favCount: 98 },
        { productId: 'prod-003', productName: 'Blusa de Seda Branca', productImage: '', productPrice: 159.90, favCount: 75 },
        { productId: 'prod-004', productName: 'Calça Pantalona Preta', productImage: '', productPrice: 199.90, favCount: 45 }
      ])
    });
  });

  // Mock Products API for dashboard (admin)
  await page.route('**/api/admin/products*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 'prod-001', title: 'Produto 1', slug: 'produto-1', price: 99.90, active: true, category: 'Categoria 1', variants: [] },
          { id: 'prod-002', title: 'Produto 2', slug: 'produto-2', price: 149.90, active: true, category: 'Categoria 2', variants: [] }
        ],
        totalPages: 1,
        totalElements: 2
      })
    });
  });

  // Mock Products API for public store
  await page.route('**/api/products*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 'prod-001', title: 'Produto 1', slug: 'produto-1', price: 99.90, active: true },
          { id: 'prod-002', title: 'Produto 2', slug: 'produto-2', price: 149.90, active: true }
        ],
        totalPages: 1,
        totalElements: 2
      })
    });
  });

  // Mock Marketing Campaigns API
  await page.route('**/api/marketing/campaigns*', async (route) => {
    const method = route.request().method();
    if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'campaign-new-001',
          name: 'Nova Campanha',
          subject: 'Assunto da campanha',
          status: 'PENDING',
          createdAt: new Date().toISOString()
        })
      });
    } else {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [],
          totalElements: 0
        })
      });
    }
  });

  // Mock Categories API
  await page.route('**/api/categories*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 'cat-001', name: 'Guias', slug: 'guias', active: true },
          { id: 'cat-002', name: 'Velas', slug: 'velas', active: true }
        ],
        totalPages: 1,
totalElements: 2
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

  // Mock Blog Posts API
  await page.route('**/api/admin/blog/posts*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'post-001', title: 'Post de teste', slug: 'post-teste', content: '<p>Conteúdo</p>', categoryId: 'cat-001', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'post-new-001',
          title: 'Novo Post',
          slug: 'novo-post',
          content: '<p>Novo conteúdo</p>',
          categoryId: 'cat-001',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'post-001',
          title: 'Post Atualizado',
          slug: 'post-atualizado',
          content: '<p>Conteúdo atualizado</p>',
          categoryId: 'cat-001',
          active: true,
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({ status: 204, contentType: 'application/json', body: '' });
    }
  });

  // Mock Blog Categories API
  await page.route('**/api/admin/blog/categories*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'cat-001', name: 'Geral', slug: 'geral', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' },
            { id: 'cat-002', name: 'Guias', slug: 'guias', active: true, createdAt: '2026-04-02T10:00:00Z', updatedAt: '2026-04-02T10:00:00Z' },
            { id: 'cat-003', name: 'Velas', slug: 'velas', active: true, createdAt: '2026-04-03T10:00:00Z', updatedAt: '2026-04-03T10:00:00Z' }
          ],
          totalElements: 3,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-new-' + Date.now(),
          name: 'Nova Categoria',
          slug: 'nova-categoria',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-001',
          name: 'Categoria Atualizada',
          slug: 'categoria-atualizada',
          active: true,
          createdAt: '2026-04-01T10:00:00Z',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({ status: 204, contentType: 'application/json', body: '' });
    }
  });

  // Mock Blog Comments API
  await page.route('**/api/admin/blog/comments*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'comment-001', postId: 'post-001', postTitle: 'Post de teste', postSlug: 'post-teste', userId: 'user-001', userName: 'João', content: 'Ótimo artigo!', status: 'PENDING', createdAt: '2026-04-01T10:00:00Z' },
            { id: 'comment-002', postId: 'post-001', postTitle: 'Post de teste', postSlug: 'post-teste', userId: 'user-002', userName: 'Maria', content: 'Muito bom!', status: 'APPROVED', createdAt: '2026-04-02T10:00:00Z' },
            { id: 'comment-003', postId: 'post-001', postTitle: 'Post de teste', postSlug: 'post-teste', userId: 'user-003', userName: 'Pedro', content: 'Conteúdo ruim', status: 'REJECTED', createdAt: '2026-04-03T10:00:00Z' }
          ],
          totalElements: 3,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'PUT' || method === 'PATCH') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'comment-001',
          status: 'APPROVED',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({ status: 204, contentType: 'application/json', body: '' });
    }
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

  // Mock Stock Alert Settings API - StockAlertService.getSettings() calls /admin/configs
  await page.route('**/api/admin/configs*', async (route) => {
    const url = new URL(route.request().url());
    const sizeParam = url.searchParams.get('size') || '100';
    
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { key: 'inventory.alert_settings', value: JSON.stringify({ threshold: 10, priorities: [] }) }
        ],
        totalElements: 1,
        totalPages: 1,
        size: parseInt(sizeParam),
        number: 0
      })
    });
  });

  // Mock Admin Provider Service API - listProviders() calls /admin/providers
  await page.route('**/api/admin/providers*', async (route) => {
    const url = new URL(route.request().url());
    const sizeParam = url.searchParams.get('size') || '100';
    
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 'prov-001', name: 'Loja Virtual', code: 'LOJA_VIRTUAL', serviceType: 'MARKETPLACE', enabled: true, active: true },
          { id: 'prov-002', name: 'Mercado Livre', code: 'mercadolivre', serviceType: 'MARKETPLACE', enabled: false, active: true }
        ],
        totalElements: 2,
        totalPages: 1,
        size: parseInt(sizeParam),
        number: 0
      })
    });
  });

  // Mock Category Service API - ProductForm calls /categories
  await page.route('**/api/categories*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([
        { id: 'cat-001', name: 'Guias', slug: 'guias', active: true },
        { id: 'cat-002', name: 'Velas', slug: 'velas', active: true }
      ])
    });
  });

  // Mock Users/Team API - TeamPage calls /api/admin/users
  await page.route('**/api/admin/users*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          { id: 'user-001', name: 'Admin Principal', email: 'admin@atelie.com', role: 'ADMIN', active: true, createdAt: '2026-01-01T00:00:00Z' },
          { id: 'user-002', name: 'João Funcionário', email: 'joao@atelie.com', role: 'EMPLOYEE', active: true, createdAt: '2026-02-01T00:00:00Z' },
          { id: 'user-003', name: 'Maria Gerente', email: 'maria@atelie.com', role: 'ADMIN', active: true, createdAt: '2026-03-01T00:00:00Z' }
        ])
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({ id: 'user-new-001', name: 'New User', email: 'new@atelie.com', role: 'EMPLOYEE', active: true, createdAt: new Date().toISOString() })
      });
    } else if (method === 'PUT' || method === 'PATCH') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ id: 'user-001', name: 'Updated User', email: 'admin@atelie.com', role: 'ADMIN', active: true })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({ status: 204 });
    }
  });

  // Mock Orders API - OrdersPage calls /api/orders
  await page.route('**/api/orders*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          { id: 'ORDER-123', customerName: 'João Silva', customerEmail: 'joao@email.com', total: 150.00, totalAmount: 150.00, shippingCost: 0, discount: 0, status: 'PENDING', createdAt: '2024-01-15T10:30:00Z', items: [] },
          { id: 'ORDER-456', customerName: 'Maria Santos', customerEmail: 'maria@email.com', total: 200.00, totalAmount: 200.00, shippingCost: 0, discount: 0, status: 'PAID', createdAt: '2024-01-14T15:45:00Z', items: [] },
          { id: 'ORDER-789', customerName: 'Pedro Oliveira', customerEmail: 'pedro@email.com', total: 89.90, totalAmount: 89.90, shippingCost: 0, discount: 0, status: 'SHIPPED', createdAt: '2024-01-13T09:00:00Z', items: [] }
        ])
      });
    } else if (method === 'PATCH') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ success: true })
      });
    }
  });

  // Mock Orders Status API
  await page.route('**/api/orders/*/status*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ success: true })
    });
  });

  // Mock Staff Notifications API
  await page.route('**/api/admin/staff-notifications/users', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify([
        { id: 'user-001', name: 'Admin Principal', email: 'admin@atelie.com', role: 'ADMIN' },
        { id: 'user-002', name: 'João Funcionário', email: 'joao@atelie.com', role: 'EMPLOYEE' },
        { id: 'user-003', name: 'Maria Gerente', email: 'maria@atelie.com', role: 'ADMIN' }
      ])
    });
  });

  await page.route('**/api/admin/staff-notifications/*', async (route) => {
    const method = route.request().method();
    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          { userId: 'user-001', eventType: 'ORDER_PLACED', enabled: true },
          { userId: 'user-001', eventType: 'ORDER_CANCELLED', enabled: false },
          { userId: 'user-001', eventType: 'NEW_BLOG_COMMENT', enabled: true },
          { userId: 'user-001', eventType: 'NEW_PRODUCT_REVIEW', enabled: false }
        ])
      });
    } else if (method === 'PUT') {
      await route.fulfill({ status: 204 });
    }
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

  // Mock Blog Posts API
  await page.route('**/api/admin/blog/posts*', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'post-001', title: 'Post de teste', slug: 'post-teste', content: '<p>Conteúdo</p>', categoryId: 'cat-001', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'post-new-001',
          title: 'Novo Post',
          slug: 'novo-post',
          content: '<p>Novo conteúdo</p>',
          categoryId: 'cat-001',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    }
  });

  // Mock Blog Categories API
  await page.route('**/api/admin/blog/categories*', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'cat-001', name: 'Geral', slug: 'geral', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-new-001',
          name: 'Nova Categoria',
          slug: 'nova-categoria',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-001',
          name: 'Categoria Atualizada',
          slug: 'categoria-atualizada',
          active: true,
          createdAt: '2026-04-01T10:00:00Z',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });

  // Mock Blog Comments API
  await page.route('**/api/admin/blog/comments*', async (route) => {
    const url = route.request().url();
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'comment-001', postId: 'post-001', postTitle: 'Post de teste', postSlug: 'post-teste', userId: 'user-001', userName: 'João', content: 'Ótimo artigo!', status: 'PENDING', createdAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'comment-001',
          status: 'APPROVED',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });

  // Mock Marketing Coupon API - /admin/marketing/coupons
  await page.route('**/api/admin/marketing/coupons*', async (route) => {
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'coupon-001', code: 'TEST10', type: 'PERCENTAGE', value: 10, minPurchaseValue: 0, maxUsage: 100, usageCount: 0, usageLimitPerUser: 1, active: true, expiresAt: null, createdAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'coupon-new-001',
          code: 'NEWCOUPON',
          type: 'PERCENTAGE',
          value: 10,
          minPurchaseValue: 0,
          maxUsage: 100,
          usageCount: 0,
          usageLimitPerUser: 1,
          active: true,
          expiresAt: null,
          createdAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT' || method === 'PATCH') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'coupon-001',
          code: 'UPDATED',
          type: 'PERCENTAGE',
          value: 20,
          active: true
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });

  // Mock Content Management API - FAQ, Policy, Terms
  await page.route('**/api/admin/content*', async (route) => {
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'content-001',
          type: 'faq',
          content: 'Pergunta frequente de teste',
          active: true,
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'content-001',
          content: 'Conteúdo atualizado',
          updatedAt: new Date().toISOString()
        })
      });
    }
  });

  // Mock Products API - for product selection in coupons
  await page.route('**/api/products*', async (route) => {
    await route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({
        content: [
          { id: 'prod-001', title: 'Produto 1', slug: 'produto-1', price: 99.90, active: true },
          { id: 'prod-002', title: 'Produto 2', slug: 'produto-2', price: 149.90, active: true }
        ],
        totalPages: 1,
        totalElements: 2
      })
    });
  });

  // Mock Blog Posts API
  await page.route('**/api/admin/blog/posts*', async (route) => {
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'post-001', title: 'Post de teste', slug: 'post-teste', content: '<p>Conteúdo</p>', categoryId: 'cat-001', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'post-new-001',
          title: 'Novo Post',
          slug: 'novo-post',
          content: '<p>Novo conteúdo</p>',
          categoryId: 'cat-001',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    }
  });

  // Mock Blog Categories API
  await page.route('**/api/admin/blog/categories*', async (route) => {
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'cat-001', name: 'Geral', slug: 'geral', active: true, createdAt: '2026-04-01T10:00:00Z', updatedAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-new-001',
          name: 'Nova Categoria',
          slug: 'nova-categoria',
          active: true,
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'cat-001',
          name: 'Categoria Atualizada',
          slug: 'categoria-atualizada',
          active: true,
          createdAt: '2026-04-01T10:00:00Z',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });

  // Mock Blog Comments API
  await page.route('**/api/admin/blog/comments*', async (route) => {
    const method = route.request().method();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'comment-001', postId: 'post-001', postTitle: 'Post de teste', postSlug: 'post-teste', userId: 'user-001', userName: 'João', content: 'Ótimo artigo!', status: 'PENDING', createdAt: '2026-04-01T10:00:00Z' }
          ],
          totalElements: 1,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'comment-001',
          status: 'APPROVED',
          updatedAt: new Date().toISOString()
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });

  // Mock Marketing Coupon API - /admin/marketing/coupons
  await page.route('**/api/admin/marketing/coupons*', async (route) => {
    const method = route.request().method();
    const url = route.request().url();

    if (method === 'GET') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          content: [
            { id: 'user-001', name: 'Admin User', email: 'admin@atelie.com', role: 'ADMIN', active: true, createdAt: '2026-01-01T00:00:00Z' },
            { id: 'user-002', name: 'Team Member', email: 'member@atelie.com', role: 'EMPLOYEE', active: true, createdAt: '2026-02-01T00:00:00Z' }
          ],
          totalElements: 2,
          totalPages: 1,
          size: 20,
          number: 0
        })
      });
    } else if (method === 'POST') {
      await route.fulfill({
        status: 201,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'user-new-001',
          name: 'New User',
          email: 'new@atelie.com',
          role: 'EMPLOYEE',
          active: true,
          createdAt: new Date().toISOString()
        })
      });
    } else if (method === 'PUT') {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 'user-001',
          name: 'Updated User',
          email: 'admin@atelie.com',
          role: 'ADMIN',
          active: true
        })
      });
    } else if (method === 'DELETE') {
      await route.fulfill({
        status: 204,
        contentType: 'application/json',
        body: ''
      });
    }
  });
}
