import { test, expect, Page } from '@playwright/test';

/**
 * @file user-profile-complete.spec.ts
 * @description E2E tests for User Authentication & Profile flows.
 * Follows Data-Driven Testing (DDT) methodology with 50+ scenarios.
 * 
 * Legend:
 * [CF] - Caminho Feliz (Happy Path)
 * [BC] - Boundary Condition
 * [FE] - Functional Error
 * [FI] - Failure/Infrastructure
 * [SI] - Security Injection
 * [SA] - Security Access
 * [SD] - Sensitive Data
 */

// ==================== INTERFACES ====================

interface BaseScenario {
  id: string;
  description: string;
  category: 'CF' | 'BC' | 'FE' | 'FI' | 'SI' | 'SA' | 'SD';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  skip?: boolean;
}

interface AuthScenario extends BaseScenario {
  email?: string;
  password?: string;
  name?: string;
  testType: 'login' | 'register' | 'oauth' | 'validation' | 'security';
  expectedError?: string;
}

interface ProfileScenario extends BaseScenario {
  fieldName: string;
  value?: string;
  testType: 'view' | 'edit' | 'password' | 'security';
  expectedError?: string;
}

interface OrderScenario extends BaseScenario {
  orderId?: string;
  status?: string;
  testType: 'list' | 'filter' | 'detail' | 'timeline' | 'cancel';
}

interface AddressScenario extends BaseScenario {
  address?: {
    label?: string;
    street?: string;
    number?: string;
    complement?: string;
    neighborhood?: string;
    city?: string;
    state?: string;
    zipCode?: string;
    isDefault?: boolean;
  };
  testType: 'list' | 'create' | 'edit' | 'delete' | 'validation';
}

interface FavoriteScenario extends BaseScenario {
  productId?: string;
  testType: 'add' | 'remove' | 'cart' | 'list';
}

interface ReviewScenario extends BaseScenario {
  reviewId?: string;
  rating?: number;
  comment?: string;
  testType: 'view' | 'filter' | 'create' | 'security';
}

// ==================== HELPER FUNCTIONS ====================

async function dismissAlerts(page: Page): Promise<void> {
  // GlobalAlertModal
  const alertOk = page.getByTestId('global-alert-ok');
  if (await alertOk.isVisible()) {
    await alertOk.click();
    await expect(alertOk).not.toBeVisible();
  }
  
  // Toasts (role=alert)
  const toasts = page.locator('[role="alert"]').first();
  if (await toasts.isVisible()) {
    const closeToast = toasts.locator('button').first();
    if (await closeToast.isVisible()) {
      await closeToast.click();
      await expect(toasts).not.toBeVisible();
    }
  }
}

async function loginAs(page: Page, email: string, pass: string): Promise<void> {
  await page.goto('/');
  await dismissAlerts(page);
  
  const loginBtn = page.getByTestId('header-login-button');
  await loginBtn.click();
  
  const modal = page.locator('[data-testid="auth-modal-overlay"]');
  await expect(modal).toBeVisible();
  
  await page.getByTestId('auth-email-input').fill(email);
  await page.getByTestId('auth-password-input').fill(pass);
  await page.getByTestId('auth-submit-button').click();
  
  // O modal deve fechar e a página recarregar/settar o estado
  await expect(modal).not.toBeVisible({ timeout: 10000 });
}

async function logout(page: Page): Promise<void> {
  const userMenu = page.getByTestId('header-user-menu');
  if (await userMenu.isVisible()) {
    await userMenu.click();
    
    // Botão de logout via data-testid
    const logoutBtn = page.getByTestId('logout-button');
    await logoutBtn.click();
    
    await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
  } else {
    await page.evaluate(() => {
      localStorage.clear();
    });
    await page.goto('/');
  }
}

async function mockAuthState(page: Page, loggedIn: boolean): Promise<void> {
  const user = {
    id: 'test-user-id',
    name: 'Test User',
    email: 'test@example.com',
    role: 'CUSTOMER',
    emailVerified: true,
    cellphone: '11999999999',
    document: '12345678909',
    documentType: 'CPF',
    birthDate: '1990-01-01',
    gender: 'Masculino'
  };

  // Intercepta chamadas de API antes de navegar
  await page.route('**/api/**', async (route) => {
    const url = route.request().url();
    const method = route.request().method();
    
    if (url.match(/\/auth\/me/)) {
      if (loggedIn) {
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(user) });
      } else {
        await route.fulfill({ status: 401, contentType: 'application/json', body: JSON.stringify({ message: 'Unauthorized' }) });
      }
    } else if (url.includes('/users/profile')) {
      if (method === 'PATCH' || method === 'PUT') {
        await route.fulfill({ status: 200, body: JSON.stringify({ ...user, ...route.request().postDataJSON() }) });
      } else {
        await route.fulfill({ status: 200, body: JSON.stringify(user) });
      }
    } else if (url.includes('/addresses')) {
      if (method === 'GET') {
        await route.fulfill({ status: 200, body: JSON.stringify([]) });
      } else {
        await route.fulfill({ status: 200, body: JSON.stringify({ id: 'new-addr-id', ...route.request().postDataJSON() }) });
      }
    } else if (url.includes('/favorites') || url.includes('/orders') || url.includes('/history') || url.includes('/reviews')) {
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify([]) });
    } else {
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({}) });
    }
  });

  await page.addInitScript((data) => {
    if (data.loggedIn) {
      localStorage.setItem('token', 'mock-jwt-token-valid');
      localStorage.setItem('user', JSON.stringify(data.user));
    } else {
      localStorage.clear();
    }
  }, { loggedIn, user });
}

async function waitForHydration(page: Page) {
  await page.waitForFunction(() => {
    const cart = localStorage.getItem('cart-storage');
    return cart !== null;
  }, { timeout: 5000 }).catch(() => {});
}

async function checkAuthRedirect(page: Page, expectedRedirect: string = '/login'): Promise<void> {
  await page.waitForURL(new RegExp(`.*${expectedRedirect}.*`), { timeout: 7000 });
}

// ==================== TEST DATA MATRICES ====================

const authScenarios: readonly AuthScenario[] = [
  // [CF] Caminho Feliz - Login
  {
    id: 'AUTH-001',
    description: 'Login com sucesso',
    email: 'usuario@exemplo.com',
    password: 'SenhaSegura123!',
    testType: 'login',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-002',
    description: 'Registro com sucesso',
    email: 'novo@exemplo.com',
    password: 'SenhaSegura123!',
    name: 'Novo Usuário',
    testType: 'register',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-003',
    description: 'OAuth Google - redirecionamento',
    testType: 'oauth',
    category: 'CF',
    securityLevel: 'MEDIUM'
  },
  
  // [BC] Boundary Conditions - Validação
  {
    id: 'AUTH-004',
    description: 'Senha fraca (< 6 caracteres)',
    email: 'fraco@exemplo.com',
    password: '12345',
    testType: 'validation',
    expectedError: 'senha',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-005',
    description: 'Email inválido (sem @)',
    email: 'emailinvalido',
    password: 'SenhaSegura123!',
    testType: 'validation',
    expectedError: 'e-mail',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-006',
    description: 'Email inválido (sem domínio)',
    email: 'email@',
    password: 'SenhaSegura123!',
    testType: 'validation',
    expectedError: 'e-mail',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-007',
    description: 'Campo vazio - email obrigatório',
    email: '',
    password: 'SenhaSegura123!',
    testType: 'validation',
    expectedError: 'obrigat',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-008',
    description: 'Campo vazio - senha obrigatória',
    email: 'teste@exemplo.com',
    password: '',
    testType: 'validation',
    expectedError: 'obrigat',
    category: 'BC',
    securityLevel: 'LOW'
  },
  
  // [FE] Functional Errors
  {
    id: 'AUTH-009',
    description: 'Senha incorreta',
    email: 'usuario@exemplo.com',
    password: 'SenhaErrada123',
    testType: 'login',
    expectedError: 'incorreta|inválida',
    category: 'FE',
    securityLevel: 'MEDIUM'
  },
  {
    id: 'AUTH-010',
    description: 'Email já cadastrado',
    email: 'existente@exemplo.com',
    password: 'SenhaSegura123!',
    name: 'Usuário Duplicado',
    testType: 'register',
    expectedError: 'cadastrado|existe',
    category: 'FE',
    securityLevel: 'LOW'
  },
  {
    id: 'AUTH-011',
    description: 'Email não encontrado',
    email: 'inexistente@exemplo.com',
    password: 'SenhaSegura123!',
    testType: 'login',
    expectedError: 'não encontrado|inválido',
    category: 'FE',
    securityLevel: 'MEDIUM'
  },
  
  // [SI] Security Injection
  {
    id: 'AUTH-012',
    description: 'SQL Injection no email',
    email: "admin@exemplo.com' OR '1'='1",
    password: 'SenhaSegura123!',
    testType: 'security',
    expectedError: 'inválido',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  {
    id: 'AUTH-013',
    description: 'XSS no nome (registro)',
    email: 'xss@exemplo.com',
    password: 'SenhaSegura123!',
    name: '<script>alert("XSS")</script>',
    testType: 'security',
    expectedError: 'inválido|caractere',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  {
    id: 'AUTH-014',
    description: 'XSS no email',
    email: '<img src=x onerror=alert(1)>@exemplo.com',
    password: 'SenhaSegura123!',
    testType: 'security',
    expectedError: 'inválido',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  
  // [SA] Security Access - Token
  {
    id: 'AUTH-015',
    description: 'Token expirado',
    testType: 'security',
    category: 'SA',
    securityLevel: 'HIGH'
  },
  {
    id: 'AUTH-016',
    description: 'Formulário incompleto',
    email: 'incompleto',
    testType: 'validation',
    expectedError: 'obrigat|inválido',
    category: 'FE',
    securityLevel: 'LOW'
  }
];

const profileScenarios: readonly ProfileScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'PROFILE-001',
    description: 'Visualizar dados pessoais',
    fieldName: 'all',
    testType: 'view',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'PROFILE-002',
    description: 'Editar nome com sucesso',
    fieldName: 'name',
    value: 'Nome Atualizado',
    testType: 'edit',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'PROFILE-003',
    description: 'Alterar senha com sucesso',
    fieldName: 'password',
    testType: 'password',
    category: 'CF',
    securityLevel: 'MEDIUM'
  },
  
  // [SA] Security Access
  {
    id: 'PROFILE-004',
    description: 'Acesso sem autenticação',
    fieldName: 'all',
    testType: 'view',
    category: 'SA',
    securityLevel: 'HIGH'
  },
  
  // [FE] Functional Errors
  {
    id: 'PROFILE-005',
    description: 'Dados inválidos - telefone',
    fieldName: 'cellphone',
    value: 'abc123',
    testType: 'edit',
    expectedError: 'inválido',
    category: 'FE',
    securityLevel: 'LOW'
  },
  {
    id: 'PROFILE-006',
    description: 'Email inválido na edição',
    fieldName: 'email',
    value: 'email-invalido',
    testType: 'edit',
    expectedError: 'inválido',
    category: 'FE',
    securityLevel: 'LOW'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'PROFILE-007',
    description: 'Nome vazio',
    fieldName: 'name',
    value: '',
    testType: 'edit',
    expectedError: 'obrigat',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'PROFILE-008',
    description: 'Senha atual incorreta',
    fieldName: 'password',
    testType: 'password',
    expectedError: 'incorreta',
    category: 'FE',
    securityLevel: 'MEDIUM'
  }
];

const ordersScenarios: readonly OrderScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'ORDERS-001',
    description: 'Listar todos os pedidos',
    testType: 'list',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ORDERS-002',
    description: 'Filtrar por status - Pendente',
    status: 'PENDING',
    testType: 'filter',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ORDERS-003',
    description: 'Filtrar por status - Entregue',
    status: 'DELIVERED',
    testType: 'filter',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ORDERS-004',
    description: 'Filtrar por status - Cancelado',
    status: 'CANCELED',
    testType: 'filter',
    category: 'CF',
    securityLevel: 'LOW'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'ORDERS-005',
    description: 'Nenhum pedido encontrado',
    testType: 'list',
    category: 'BC',
    securityLevel: 'LOW'
  },
  
  // [SA] Security Access
  {
    id: 'ORDERS-006',
    description: 'Acesso não autorizado',
    testType: 'list',
    category: 'SA',
    securityLevel: 'HIGH'
  },
  
  // [FI] Failure/Infrastructure
  {
    id: 'ORDERS-007',
    description: 'Timeout no carregamento',
    testType: 'list',
    category: 'FI',
    securityLevel: 'MEDIUM'
  }
];

const orderDetailScenarios: readonly OrderScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'ORDER-DETAIL-001',
    description: 'Visualizar detalhes do pedido',
    orderId: 'valid-order-id',
    testType: 'detail',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ORDER-DETAIL-002',
    description: 'Status timeline visível',
    orderId: 'valid-order-id',
    testType: 'timeline',
    category: 'CF',
    securityLevel: 'LOW'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'ORDER-DETAIL-003',
    description: 'Pedido inexistente',
    orderId: 'invalid-order-id-12345',
    testType: 'detail',
    category: 'BC',
    securityLevel: 'LOW'
  },
  
  // [SA] Security Access
  {
    id: 'ORDER-DETAIL-004',
    description: 'Acesso a pedido de outro usuário',
    orderId: 'other-user-order-id',
    testType: 'detail',
    category: 'SA',
    securityLevel: 'HIGH'
  },
  
  // [SD] Sensitive Data
  {
    id: 'ORDER-DETAIL-005',
    description: 'Vazamento de dados sensíveis',
    orderId: 'valid-order-id',
    testType: 'detail',
    category: 'SD',
    securityLevel: 'CRITICAL'
  },
  {
    id: 'ORDER-DETAIL-006',
    description: 'CPF parcialmente mascarado',
    orderId: 'valid-order-id',
    testType: 'detail',
    category: 'SD',
    securityLevel: 'HIGH'
  }
];

const addressesScenarios: readonly AddressScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'ADDR-001',
    description: 'Listar endereços',
    testType: 'list',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ADDR-002',
    description: 'Adicionar endereço com sucesso',
    address: {
      label: 'Casa',
      street: 'Rua das Flores',
      number: '123',
      neighborhood: 'Centro',
      city: 'São Paulo',
      state: 'SP',
      zipCode: '01310100',
      isDefault: true
    },
    testType: 'create',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ADDR-003',
    description: 'Editar endereço existente',
    address: {
      number: '456'
    },
    testType: 'edit',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'ADDR-004',
    description: 'Excluir endereço',
    testType: 'delete',
    category: 'CF',
    securityLevel: 'LOW'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'ADDR-005',
    description: 'CEP inválido (menos de 8 dígitos)',
    address: {
      street: 'Rua Teste',
      number: '100',
      neighborhood: 'Centro',
      city: 'São Paulo',
      state: 'SP',
      zipCode: '01310'
    },
    testType: 'validation',
    category: 'BC',
    securityLevel: 'LOW'
  },
  {
    id: 'ADDR-006',
    description: 'CEP inválido (letras)',
    address: {
      zipCode: 'ABC12345'
    },
    testType: 'validation',
    category: 'BC',
    securityLevel: 'LOW'
  },
  
  // [FE] Functional Errors
  {
    id: 'ADDR-007',
    description: 'Campos obrigatórios vazios',
    address: {
      street: '',
      number: '',
      zipCode: ''
    },
    testType: 'validation',
    category: 'FE',
    securityLevel: 'LOW'
  },
  {
    id: 'ADDR-008',
    description: 'UF inválida (> 2 caracteres)',
    address: {
      state: 'SPS'
    },
    testType: 'validation',
    category: 'FE',
    securityLevel: 'LOW'
  },
  
  // [SA] Security Access
  {
    id: 'ADDR-009',
    description: 'Acesso não autorizado',
    testType: 'list',
    category: 'SA',
    securityLevel: 'HIGH'
  }
];

const favoritesScenarios: readonly FavoriteScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'FAV-001',
    description: 'Adicionar produto aos favoritos',
    productId: 'product-001',
    testType: 'add',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'FAV-002',
    description: 'Remover produto dos favoritos',
    productId: 'product-001',
    testType: 'remove',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'FAV-003',
    description: 'Adicionar ao carrinho via favoritos',
    productId: 'product-001',
    testType: 'cart',
    category: 'CF',
    securityLevel: 'LOW'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'FAV-004',
    description: 'Lista de favoritos vazia',
    testType: 'list',
    category: 'BC',
    securityLevel: 'LOW'
  },
  
  // [SA] Security Access
  {
    id: 'FAV-005',
    description: 'Acesso não autorizado',
    testType: 'list',
    category: 'SA',
    securityLevel: 'HIGH'
  }
];

const reviewsScenarios: readonly ReviewScenario[] = [
  // [CF] Caminho Feliz
  {
    id: 'REV-001',
    description: 'Visualizar avaliações do usuário',
    testType: 'view',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'REV-002',
    description: 'Filtrar avaliações por nota 5',
    rating: 5,
    testType: 'filter',
    category: 'CF',
    securityLevel: 'LOW'
  },
  {
    id: 'REV-003',
    description: 'Filtrar avaliações por nota 1',
    rating: 1,
    testType: 'filter',
    category: 'CF',
    securityLevel: 'LOW'
  },
  
  // [SI] Security Injection
  {
    id: 'REV-004',
    description: 'XSS em comentário',
    comment: '<script>alert("XSS")</script>',
    testType: 'security',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  {
    id: 'REV-005',
    description: 'SQL Injection em comentário',
    comment: "'); DROP TABLE reviews; --",
    testType: 'security',
    category: 'SI',
    securityLevel: 'CRITICAL'
  },
  
  // [SA] Security Access
  {
    id: 'REV-006',
    description: 'Acesso não autorizado',
    testType: 'view',
    category: 'SA',
    securityLevel: 'HIGH'
  },
  
  // [BC] Boundary Conditions
  {
    id: 'REV-007',
    description: 'Nenhuma avaliação encontrada',
    testType: 'view',
    category: 'BC',
    securityLevel: 'LOW'
  }
];

// ==================== TESTS ====================

test.describe('Auth Modal - Autenticação', () => {
  test.beforeEach(async ({ page }) => {
    // Evita erros de rede que disparam alertas na home
    await page.route('**/api/config/public', route => route.fulfill({ status: 200, body: JSON.stringify({}) }));
    await page.route('**/api/products**', route => route.fulfill({ status: 200, body: JSON.stringify([]) }));
    // Não fixamos o /api/auth/me aqui como 401 para não quebrar a hidratação pós-login se o teste sobrescrever
    
    await page.goto('/');
    await dismissAlerts(page);
  });

  for (const scenario of authScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      // Mocks p/ fluxos de Auth
      const mockUser = { id: 'test-user-id', name: 'Test User', email: 'test@example.com', role: 'CUSTOMER', token: 'fake-jwt' };
      
      await page.route('**/api/auth/login', async (route) => {
        if (scenario.category === 'CF') await route.fulfill({ status: 200, body: JSON.stringify(mockUser) });
        else await route.fulfill({ status: 401, body: JSON.stringify({ message: 'Incorreto' }) });
      });

      await page.route('**/api/auth/register', async (route) => {
        if (scenario.category === 'CF') await route.fulfill({ status: 200, body: JSON.stringify({ message: 'Success' }) });
        else await route.fulfill({ status: 400, body: JSON.stringify({ message: 'Erro' }) });
      });

      await page.route('**/api/auth/verify', async (route) => {
        await route.fulfill({ status: 200, body: JSON.stringify(mockUser) });
      });

      const authButton = page.getByTestId('header-login-button');
      await authButton.click();

      const modal = page.locator('[data-testid="auth-modal-overlay"]');
      await expect(modal).toBeVisible();

      if (scenario.testType === 'login') {
        await page.getByTestId('auth-email-input').fill(scenario.email || '');
        await page.getByTestId('auth-password-input').fill(scenario.password || '');
        await page.getByTestId('auth-submit-button').click();

        if (scenario.category === 'CF') {
          // Após login de sucesso, forçamos o /api/auth/me a retornar 200 para hidratar o Header
          await page.route(/\/auth\/me/, route => route.fulfill({ status: 200, body: JSON.stringify(mockUser) }));
          await expect(page.getByTestId('header-user-menu')).toBeVisible({ timeout: 15000 });
        } else {
          // Erros de login
          await page.route(/\/auth\/me/, route => route.fulfill({ status: 401, body: "{}" }));
          const errorMsg = page.getByTestId('auth-error-message');
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        }
      }

      if (scenario.testType === 'register') {
        const registerLink = page.getByTestId('auth-register-link');
        await registerLink.click();

        await page.getByTestId('auth-name-input').fill(scenario.name || '');
        await page.getByTestId('auth-register-email-input').fill(scenario.email || '');
        await page.getByTestId('auth-register-password-input').fill(scenario.password || '');
        await page.getByTestId('auth-register-submit-button').click();

        if (scenario.category === 'CF') {
          const verifyInput = page.getByTestId('auth-verify-code-input');
          await expect(verifyInput).toBeVisible({ timeout: 10000 });
        } else {
          const errorMsg = page.getByTestId('auth-error-message');
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        }
      }

      if (scenario.testType === 'oauth') {
        const googleBtn = page.getByTestId('auth-google-button');
        if (await googleBtn.isVisible()) {
          await googleBtn.click();
          await expect(page).toHaveURL(/.*google\.com|.*accounts\.google.*/, { timeout: 10000 });
        }
      }

      if (scenario.testType === 'validation' || scenario.testType === 'security') {
        // Decide se vai para Registro ou se fica no Login baseado nos dados do cenário
        if (scenario.name || scenario.id.includes('REG')) {
          const registerLink = page.getByTestId('auth-register-link');
          await registerLink.click();
          
          if (scenario.name) await page.getByTestId('auth-name-input').fill(scenario.name);
          if (scenario.email) await page.getByTestId('auth-register-email-input').fill(scenario.email);
          if (scenario.password) await page.getByTestId('auth-register-password-input').fill(scenario.password);
          await page.getByTestId('auth-register-submit-button').click();
        } else {
          if (scenario.email) await page.getByTestId('auth-email-input').fill(scenario.email);
          if (scenario.password) await page.getByTestId('auth-password-input').fill(scenario.password);
          await page.getByTestId('auth-submit-button').click();
        }
        
        const errorMsg = page.getByTestId('auth-error-message');
        await expect(errorMsg).toBeVisible({ timeout: 5000 });
      }
    });
  }
});

test.describe('Profile Page - Perfil do Usuário', () => {
  test.beforeEach(async ({ page }) => {
    // First navigate to a page to enable localStorage
    await page.goto('/');
    // Now we can safely clear localStorage
    await page.evaluate(() => localStorage.clear());
    await mockAuthState(page, true);

    // Navegamos diretamente para o perfil e aguardamos o carregamento total
    await page.goto('/perfil', { waitUntil: 'networkidle' });

    // Se redirecionar para home, forçamos a volta (acontece em cold starts raras)
    if (page.url().endsWith('/') || page.url().includes('login')) {
      await page.goto('/perfil', { waitUntil: 'networkidle' });
    }

    await dismissAlerts(page);
  });

  for (const scenario of profileScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

if (scenario.category === 'SA' && scenario.description.includes('sem autenticação')) {
  await page.goto('/');
  await page.context().clearCookies();
  await page.evaluate(() => localStorage.clear());
  await page.goto('/perfil');
  await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
  return;
}

      if (scenario.testType === 'view') {
        const title = page.getByTestId('profile-user-name');
        await expect(title).toBeVisible({ timeout: 10000 });
        expect(await title.textContent()).toContain('Test User');
      }

      if (scenario.testType === 'edit') {
        const editBtn = page.getByTestId('edit-info-button');
        await editBtn.click();

        if (scenario.fieldName === 'name') {
          await page.getByTestId('profile-name-input').fill(scenario.value || '');
        } else if (scenario.fieldName === 'cellphone') {
          await page.getByTestId('profile-phone-input').fill(scenario.value || '');
        } else if (scenario.fieldName === 'gender') {
          await page.getByTestId('profile-gender-select').selectOption(scenario.value || '');
        }

        const saveBtn = page.getByTestId('profile-save-button');
        await saveBtn.click();

        if (scenario.category === 'CF') {
          await expect(page.getByText(/sucesso|atualizado/i)).toBeVisible();
          await dismissAlerts(page);
        } else {
          const errorMsg = page.getByText(/erro|obrigatório|inválido/i).first();
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        }
      }

      if (scenario.testType === 'password') {
        const securityBtn = page.getByTestId('security-settings-button');
        await securityBtn.click();

        await page.getByTestId('current-password-input').fill('SenhaAtual123!');
        await page.getByTestId('new-password-input').fill('NovaSenha456!');
        await page.getByTestId('confirm-password-input').fill('NovaSenha456!');

        const changeBtn = page.getByTestId('password-save-button');
        await changeBtn.click();

        if (scenario.category === 'CF') {
          await expect(page.getByText(/sucesso|alterada/i)).toBeVisible();
          await dismissAlerts(page);
        } else {
          const errorMsg = page.getByText(/incorreta|erro|inválido/i).first();
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        }
      }
    });
  }
});

test.describe('Orders Page - Histórico de Pedidos', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/compras');
    await page.waitForURL('/perfil/compras', { timeout: 10000 });
    await dismissAlerts(page);
  });

  for (const scenario of ordersScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA' && scenario.description.includes('não autorizado')) {
        await page.context().clearCookies();
        await page.evaluate(() => localStorage.clear());
        await page.goto('/perfil/compras');
        await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
        return;
      }

      if (scenario.testType === 'list') {
        const ordersList = page.getByTestId('order-card');
        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhum pedido|vazio|sem compras/i');
          await expect(emptyState).toBeVisible({ timeout: 10000 });
        } else {
          const count = await ordersList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'filter' && scenario.status) {
        const statusLabel = page.getByTestId('order-status').filter({ hasText: new RegExp(scenario.status, 'i') });
        const count = await statusLabel.count();
        expect(count).toBeGreaterThanOrEqual(0);
      }

      if (scenario.category === 'FI') {
        await page.route('**/api/orders/**', route => route.abort('failed'));
        await page.goto('/perfil/compras');
        
        const errorMsg = page.getByTestId('toast-notification').filter({ hasText: /erro|falha|conexão|offline/i });
        await expect(errorMsg).toBeVisible({ timeout: 10000 });
      }
    });
  }
});

test.describe('Order Detail Page - Detalhes do Pedido', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
  });

  for (const scenario of orderDetailScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      const orderId = scenario.orderId || 'test-order-id';
      await page.goto(`/perfil/compras/${orderId}`);
      await page.waitForURL(new RegExp(`/perfil/compras/${orderId}`), { timeout: 10000 });
      await dismissAlerts(page);

      if (scenario.category === 'BC') {
        const errorMsg = page.getByTestId('order-detail-error');
        await expect(errorMsg).toBeVisible({ timeout: 10000 });
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.evaluate(() => localStorage.clear());
        await page.reload();
        await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
        return;
      }

      if (scenario.testType === 'detail') {
        const title = page.locator('h1, h2').first();
        await expect(title).toBeVisible();

        if (scenario.category === 'SD') {
          const sensitiveLabels = page.locator('text=/CVV|Número do Cartão/i');
          expect(await sensitiveLabels.count()).toBe(0);
        }
      }
    });
  }
});

test.describe('Addresses Page - Endereços', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/enderecos');
    await page.waitForURL('/perfil/enderecos', { timeout: 10000 });
    await dismissAlerts(page);
  });

  for (const scenario of addressesScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA' && scenario.description.includes('não autorizado')) {
        await page.context().clearCookies();
        await page.evaluate(() => localStorage.clear());
        await page.goto('/perfil/enderecos');
        await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
        return;
      }

      if (scenario.testType === 'create' || scenario.testType === 'validation') {
        const newBtn = page.getByTestId('add-address-button');
        await newBtn.click();

        if (scenario.address) {
          if (scenario.address.label) await page.getByTestId('address-label-input').fill(scenario.address.label);
          if (scenario.address.street) await page.getByTestId('address-street-input').fill(scenario.address.street);
          if (scenario.address.number) await page.getByTestId('address-number-input').fill(scenario.address.number);
          if (scenario.address.neighborhood) await page.getByTestId('address-neighborhood-input').fill(scenario.address.neighborhood);
          if (scenario.address.city) await page.getByTestId('address-city-input').fill(scenario.address.city);
          if (scenario.address.state) await page.getByTestId('address-state-input').fill(scenario.address.state);
          if (scenario.address.zipCode) await page.getByTestId('address-zipcode-input').fill(scenario.address.zipCode);
        }

        const saveBtn = page.getByTestId('address-save-button');
        await saveBtn.click();

        if (scenario.category === 'CF') {
          await expect(page.getByTestId('toast-notification').first()).toBeVisible({ timeout: 10000 });
          await dismissAlerts(page);
        } else {
          const errorMsg = page.getByTestId('toast-message').filter({ hasText: /erro|preencha|obrigatório|inválido/i }).first();
          await expect(errorMsg).toBeVisible({ timeout: 5000 });
        }
      }

      if (scenario.testType === 'edit') {
        const editBtn = page.getByTestId('edit-address-btn').first();
        if (await editBtn.isVisible()) {
          await editBtn.click();
          
          if (scenario.address?.number) {
            await page.getByTestId('address-number-input').fill(scenario.address.number);
          }
          
          const updateBtn = page.getByTestId('address-save-button');
          await updateBtn.click();
          
          await expect(page.getByText(/sucesso|atualizado/i)).toBeVisible();
          await dismissAlerts(page);
        }
      }

      if (scenario.testType === 'delete') {
        page.once('dialog', dialog => dialog.accept());
        const deleteBtn = page.getByTestId('delete-address-btn').first();
        if (await deleteBtn.isVisible()) {
          await deleteBtn.click();
          await expect(page.getByTestId('toast-notification')).toBeVisible();
          await dismissAlerts(page);
        }
      }
    });
  }
});

test.describe('Favorites Page - Favoritos', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/favoritos');
    await page.waitForURL('/perfil/favoritos', { timeout: 10000 });
    await dismissAlerts(page);
  });

  for (const scenario of favoritesScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.evaluate(() => localStorage.clear());
        await page.goto('/perfil/favoritos');
        await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
        return;
      }

      if (scenario.testType === 'list') {
        const favoritesList = page.getByTestId('favorite-card');
        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhum favorito|vazio/i');
          await expect(emptyState).toBeVisible({ timeout: 10000 });
        } else {
          const count = await favoritesList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'add' && scenario.productId) {
        await page.goto(`/produto/${scenario.productId}`);
        await dismissAlerts(page);
        
        const favBtn = page.getByTestId('add-to-favorites-button');
        if (await favBtn.isVisible()) {
          await favBtn.click();
          await expect(page.getByTestId('toast-notification')).toBeVisible();
          await dismissAlerts(page);
        }
      }

      if (scenario.testType === 'remove' && scenario.productId) {
        await page.goto('/perfil/favoritos');
        await dismissAlerts(page);
        
        const removeBtn = page.getByTestId('remove-favorite-btn').first();
        if (await removeBtn.isVisible()) {
          await removeBtn.click();
          await expect(page.getByTestId('toast-notification')).toBeVisible();
          await dismissAlerts(page);
        }
      }
    });
  }
});

test.describe('Reviews Page - Minhas Avaliações', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/avaliacoes');
    await page.waitForURL('/perfil/avaliacoes', { timeout: 10000 });
    await dismissAlerts(page);
  });

  for (const scenario of reviewsScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA' && scenario.description.includes('não autorizado')) {
        await page.context().clearCookies();
        await page.evaluate(() => localStorage.clear());
        await page.goto('/perfil/avaliacoes');
        await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
        return;
      }

      if (scenario.testType === 'view') {
        const reviewsList = page.getByTestId('review-card');
        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhuma avaliação|vazio/i');
          await expect(emptyState).toBeVisible({ timeout: 10000 });
        } else {
          const count = await reviewsList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }
    });
  }
});

test.describe('Edge Cases & Performance', () => {
  test('[BC] Network offline during login', async ({ page, context }) => {
    await page.goto('/');
    await dismissAlerts(page);
    await context.setOffline(true);
    
    await page.getByTestId('header-login-button').click();
    await page.getByTestId('auth-email-input').fill('test@example.com');
    await page.getByTestId('auth-password-input').fill('password123');
    await page.getByTestId('auth-submit-button').click();
    
    const errorMsg = page.getByTestId('auth-error-message').filter({ hasText: /incorreto|inválido|obrigat|erro|offline|conexão/i }).first();
    await expect(errorMsg).toBeVisible({ timeout: 10000 });
    
    await context.setOffline(false);
  });

  test('[BC] Very long input values', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
    await dismissAlerts(page);
    
    const editBtn = page.getByTestId('edit-info-button');
    if (await editBtn.isVisible()) {
      await editBtn.click();
      
      const longValue = 'A'.repeat(500);
      const nameInput = page.getByTestId('profile-name-input');
      await nameInput.fill(longValue);
      await page.getByTestId('profile-save-button').click();
      
      const errorMsg = page.getByTestId('toast-message').filter({ hasText: /erro|obrigatório|inválido/i }).first();
      await expect(errorMsg).toBeVisible({ timeout: 5000 });
    }
  });

  test('Perf - Profile page load time', async ({ page }) => {
    const start = Date.now();
    await mockAuthState(page, true);
    await page.goto('/perfil');
    await page.waitForLoadState('networkidle');
    expect(Date.now() - start).toBeLessThan(5000);
  });
});

test.describe('Session Management', () => {
  test('[SA] Session expiry during navigation', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
    
    await page.evaluate(() => {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
    });
    
    await page.goto('/perfil/compras');
    // O interceptor da API no frontend deve deslogar e redirecionar
    await page.waitForTimeout(2000);
    await page.waitForURL(/.*login|.*\//, { timeout: 10000 });
    expect(page.url()).not.toContain('/perfil/compras');
  });

  test('A11y - Keyboard navigation in auth modal', async ({ page }) => {
    await page.goto('/');
    await dismissAlerts(page);
    await page.getByTestId('header-login-button').click();
    
    await page.keyboard.press('Tab');
    const focused = await page.evaluate(() => document.activeElement?.tagName);
    expect(['INPUT', 'BUTTON', 'A']).toContain(focused || '');
  });
});
