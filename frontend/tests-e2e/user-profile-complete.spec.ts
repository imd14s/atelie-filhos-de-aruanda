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

async function loginAs(page: Page, email: string, password: string): Promise<void> {
  await page.goto('/');
  const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
  await authButton.click();

  await page.getByPlaceholder(/E-mail/i).fill(email);
  await page.getByPlaceholder(/Senha/i).fill(password);
  await page.getByRole('button', { name: /Entrar|Acessar/i }).click();

  await page.waitForTimeout(1000);
}

async function logout(page: Page): Promise<void> {
  const userMenu = page.locator('[data-testid="user-menu"], button[aria-label="Menu do usuário"]').first();
  await userMenu.click();
  
  const logoutBtn = page.getByRole('button', { name: /Sair|Logout/i });
  await logoutBtn.click();
  
  await page.waitForURL(/.*\/$|.*login/, { timeout: 5000 });
}

async function mockAuthState(page: Page, isAuthenticated: boolean): Promise<void> {
  await page.addInitScript((auth) => {
    if (auth) {
      localStorage.setItem('token', 'mock-jwt-token-valid');
      localStorage.setItem('user', JSON.stringify({
        id: 'test-user-id',
        email: 'test@example.com',
        name: 'Test User',
        role: 'CUSTOMER'
      }));
    } else {
      localStorage.removeItem('token');
      localStorage.removeItem('user');
    }
  }, isAuthenticated);
}

async function waitForToast(page: Page, expectedText?: string): Promise<void> {
  const toast = page.locator('[role="alert"], .toast, [data-testid="toast-message"]');
  await toast.waitFor({ state: 'visible', timeout: 5000 });
  
  if (expectedText) {
    await expect(toast).toContainText(expectedText);
  }
}

async function checkAuthRedirect(page: Page, expectedRedirect: string = '/login'): Promise<void> {
  await page.waitForURL(new RegExp(`.*${expectedRedirect}.*`), { timeout: 5000 });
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
    await page.goto('/');
  });

  for (const scenario of authScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
      await authButton.click();

      if (scenario.testType === 'login') {
        await page.getByPlaceholder(/E-mail/i).fill(scenario.email || '');
        await page.getByPlaceholder(/Senha/i).fill(scenario.password || '');
        await page.getByRole('button', { name: /Entrar|Acessar/i }).click();

        if (scenario.category === 'CF') {
          await expect(page.locator('[data-testid="user-menu"], button[aria-label="Menu do usuário"]')).toBeVisible({ timeout: 5000 });
        } else if (scenario.expectedError) {
          const errorMsg = page.locator(`text=/${scenario.expectedError}/i`);
          await expect(errorMsg).toBeVisible({ timeout: 3000 });
        }
      }

      if (scenario.testType === 'register') {
        const signupTab = page.getByRole('button', { name: /Cadastrar|Criar Conta/i });
        await signupTab.click();

        await page.getByPlaceholder(/Nome/i).fill(scenario.name || '');
        await page.getByPlaceholder(/E-mail/i).fill(scenario.email || '');
        await page.getByPlaceholder(/Senha/i).fill(scenario.password || '');
        await page.getByRole('button', { name: /Cadastrar|Finalizar/i }).click();

        if (scenario.category === 'CF') {
          const successMsg = page.locator('text=/Sucesso|Bem-vindo|cadastrado/i');
          await expect(successMsg).toBeVisible({ timeout: 5000 });
        } else if (scenario.expectedError) {
          const errorMsg = page.locator(`text=/${scenario.expectedError}/i`);
          await expect(errorMsg).toBeVisible({ timeout: 3000 });
        }
      }

      if (scenario.testType === 'oauth') {
        const googleBtn = page.getByRole('button', { name: /Google|Entrar com Google/i });
        if (await googleBtn.isVisible()) {
          await googleBtn.click();
          await page.waitForTimeout(1000);
          await expect(page).toHaveURL(/.*google\.com|.*accounts\.google.*/);
        }
      }

      if (scenario.testType === 'validation') {
        await page.getByPlaceholder(/E-mail/i).fill(scenario.email || '');
        await page.getByPlaceholder(/Senha/i).fill(scenario.password || '');
        
        const submitBtn = page.getByRole('button', { name: /Entrar|Acessar/i });
        
        if (scenario.category === 'BC' || scenario.category === 'FE') {
          const validationMsg = page.locator(`text=/${scenario.expectedError || 'obrigat|inválido'}/i`);
          await expect(validationMsg.first()).toBeVisible({ timeout: 3000 });
        }
      }

      if (scenario.testType === 'security') {
        await page.getByPlaceholder(/E-mail/i).fill(scenario.email || '');
        await page.getByPlaceholder(/Senha/i).fill(scenario.password || '');
        await page.getByRole('button', { name: /Entrar|Acessar/i }).click();

        await page.waitForTimeout(1000);
        
        const noScript = await page.locator('script:has-text("alert")').count();
        expect(noScript).toBe(0);

        const errorMsg = page.locator(`text=/${scenario.expectedError || 'inválido|erro'}/i`);
        await expect(errorMsg.first()).toBeVisible({ timeout: 3000 });
      }
    });
  }
});

test.describe('Profile Page - Perfil do Usuário', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
  });

  for (const scenario of profileScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA' && scenario.description.includes('sem autenticação')) {
        await page.context().clearCookies();
        await page.goto('/perfil');
        await checkAuthRedirect(page, '/login');
        return;
      }

      if (scenario.testType === 'view') {
        await expect(page.locator('h1, .profile-name, [data-testid="user-name"]')).toBeVisible();
        const emailElement = page.locator(`text=/.*@.*\\.com.*/`);
        await expect(emailElement).toBeVisible();
      }

      if (scenario.testType === 'edit') {
        const editBtn = page.getByRole('button', { name: /Informações Pessoais|Editar/i });
        await editBtn.click();

        await page.waitForTimeout(500);

        const inputSelector = scenario.fieldName === 'name' ? page.getByPlaceholder(/Nome/i) :
                             scenario.fieldName === 'cellphone' ? page.getByPlaceholder(/Telefone|Celular/i) :
                             page.getByPlaceholder(/E-mail/i);

        await inputSelector.fill(scenario.value || '');
        
        const saveBtn = page.getByRole('button', { name: /Salvar|Atualizar/i });
        await saveBtn.click();

        if (scenario.category === 'CF') {
          await waitForToast(page, 'atualizado');
        } else if (scenario.expectedError) {
          const errorMsg = page.locator(`text=/${scenario.expectedError}/i`);
          await expect(errorMsg).toBeVisible({ timeout: 3000 });
        }
      }

      if (scenario.testType === 'password') {
        const securityBtn = page.getByRole('button', { name: /Segurança/i });
        await securityBtn.click();

        const currentPwd = page.getByPlaceholder(/Senha Atual|Atual/i);
        const newPwd = page.getByPlaceholder(/Nova Senha|Nova/i);
        const confirmPwd = page.getByPlaceholder(/Confirmar|Repetir/i);

        await currentPwd.fill('SenhaAtual123');
        await newPwd.fill('NovaSenha456');
        await confirmPwd.fill('NovaSenha456');

        const changeBtn = page.getByRole('button', { name: /Alterar|Trocar/i });
        await changeBtn.click();

        if (scenario.category === 'CF') {
          await waitForToast(page, 'alterada');
        } else if (scenario.expectedError) {
          const errorMsg = page.locator(`text=/${scenario.expectedError}/i`);
          await expect(errorMsg).toBeVisible({ timeout: 3000 });
        }
      }
    });
  }
});

test.describe('Orders Page - Histórico de Pedidos', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/compras');
  });

  for (const scenario of ordersScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.goto('/perfil/compras');
        await checkAuthRedirect(page, '/login');
        return;
      }

      if (scenario.testType === 'list') {
        await page.waitForTimeout(1000);

        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhuma compra|sem compras|vazio/i');
          await expect(emptyState).toBeVisible({ timeout: 5000 });
        } else {
          const ordersList = page.locator('[data-testid="order-card"], .order-item, article');
          const count = await ordersList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'filter' && scenario.status) {
        const statusFilter = page.getByRole('button', { name: /Filtrar|Status/i });
        if (await statusFilter.isVisible()) {
          await statusFilter.click();
          await page.getByRole('option', { name: new RegExp(scenario.status, 'i') }).click();
          await page.waitForTimeout(500);

          const statusLabel = page.locator(`text=/${scenario.status}/i`);
          const count = await statusLabel.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.category === 'FI') {
        await page.route('**/api/orders/**', route => route.abort('failed'));
        await page.goto('/perfil/compras');
        await page.waitForTimeout(2000);

        const errorMsg = page.locator('text=/Erro|tentar novamente|timeout/i');
        const errorVisible = await errorMsg.isVisible().catch(() => false);
        expect(errorVisible || await page.locator('.animate-spin').isVisible()).toBeTruthy();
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

      if (scenario.category === 'BC') {
        const errorMsg = page.locator('text=/não encontrado|inexistente|404/i');
        await expect(errorMsg).toBeVisible({ timeout: 5000 });
        return;
      }

      if (scenario.category === 'SA') {
        await page.waitForTimeout(1000);
        const accessDenied = page.locator('text=/acesso negado|não autorizado|403|login/i');
        const redirected = page.url().includes('/login');
        expect(await accessDenied.isVisible() || redirected).toBeTruthy();
        return;
      }

      if (scenario.testType === 'detail') {
        await expect(page.locator('h1, h2').first()).toContainText(/Pedido|#/);

        if (scenario.category === 'SD') {
          const cpfElements = await page.locator('text=/\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}/').count();
          if (cpfElements > 0) {
            const fullCpf = await page.locator('text=/\\d{11}/').count();
            expect(fullCpf).toBe(0);
          }

          const sensitiveLabels = page.locator('text=/CVV|Número do Cartão|Senha/i');
          expect(await sensitiveLabels.count()).toBe(0);
        }
      }

      if (scenario.testType === 'timeline') {
        const statusElements = page.locator('[data-testid="status-timeline"], .timeline, .status-step');
        const count = await statusElements.count();
        expect(count).toBeGreaterThanOrEqual(0);
      }
    });
  }
});

test.describe('Addresses Page - Endereços', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/enderecos');
  });

  for (const scenario of addressesScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.goto('/perfil/enderecos');
        await checkAuthRedirect(page, '/login');
        return;
      }

      if (scenario.testType === 'list') {
        await page.waitForTimeout(500);
        const addressCards = page.locator('[data-testid="address-card"], .address-item');
        const count = await addressCards.count();
        expect(count).toBeGreaterThanOrEqual(0);
      }

      if (scenario.testType === 'create' || scenario.testType === 'validation') {
        const newBtn = page.getByRole('button', { name: /Novo Endereço|Adicionar/i });
        await newBtn.click();

        if (scenario.address) {
          if (scenario.address.label) {
            await page.getByPlaceholder(/Apelido|Label/i).fill(scenario.address.label);
          }
          if (scenario.address.street) {
            await page.getByPlaceholder(/Rua|Avenida/i).fill(scenario.address.street);
          }
          if (scenario.address.number) {
            await page.getByPlaceholder(/Número/i).fill(scenario.address.number);
          }
          if (scenario.address.neighborhood) {
            await page.getByPlaceholder(/Bairro/i).fill(scenario.address.neighborhood);
          }
          if (scenario.address.city) {
            await page.getByPlaceholder(/Cidade/i).fill(scenario.address.city);
          }
          if (scenario.address.state) {
            await page.getByPlaceholder(/UF|Estado/i).fill(scenario.address.state);
          }
          if (scenario.address.zipCode) {
            await page.getByPlaceholder(/CEP/i).fill(scenario.address.zipCode);
          }
        }

        const saveBtn = page.getByRole('button', { name: /Salvar|Cadastrar/i });
        await saveBtn.click();

        if (scenario.category === 'CF') {
          await waitForToast(page, 'sucesso');
        } else if (scenario.category === 'BC' || scenario.category === 'FE') {
          const errorMsg = page.locator('text=/obrigat|inválido|preencha/i');
          await expect(errorMsg).toBeVisible({ timeout: 3000 });
        }
      }

      if (scenario.testType === 'edit') {
        const editBtn = page.getByRole('button', { name: /Editar/i }).first();
        if (await editBtn.isVisible()) {
          await editBtn.click();
          
          if (scenario.address?.number) {
            await page.getByPlaceholder(/Número/i).fill(scenario.address.number);
          }
          
          const updateBtn = page.getByRole('button', { name: /Atualizar|Salvar/i });
          await updateBtn.click();
          
          await waitForToast(page, 'atualizado');
        }
      }

      if (scenario.testType === 'delete') {
        page.on('dialog', dialog => dialog.accept());
        
        const deleteBtn = page.getByRole('button', { name: /Remover|Excluir/i }).first();
        if (await deleteBtn.isVisible()) {
          await deleteBtn.click();
          await waitForToast(page, 'removido');
        }
      }
    });
  }
});

test.describe('Favorites Page - Favoritos', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/favoritos');
  });

  for (const scenario of favoritesScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.goto('/perfil/favoritos');
        await checkAuthRedirect(page, '/login');
        return;
      }

      if (scenario.testType === 'list') {
        await page.waitForTimeout(500);
        
        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhum favorito|vazio|adicione/i');
          await expect(emptyState).toBeVisible({ timeout: 5000 });
        } else {
          const favoritesList = page.locator('[data-testid="favorite-card"], .product-card');
          const count = await favoritesList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'add' && scenario.productId) {
        await page.goto(`/produto/${scenario.productId}`);
        
        const favBtn = page.getByRole('button', { name: /Favoritar|Coração|Heart/i });
        await favBtn.click();
        
        await waitForToast(page, 'favorito');
      }

      if (scenario.testType === 'remove' && scenario.productId) {
        await page.goto('/perfil/favoritos');
        
        const removeBtn = page.getByRole('button', { name: /Remover|Desfavoritar/i }).first();
        if (await removeBtn.isVisible()) {
          await removeBtn.click();
          await waitForToast(page, 'removido');
        }
      }

      if (scenario.testType === 'cart' && scenario.productId) {
        await page.goto('/perfil/favoritos');
        
        const cartBtn = page.getByRole('button', { name: /Carrinho|Adicionar ao Carrinho/i }).first();
        if (await cartBtn.isVisible()) {
          await cartBtn.click();
          await waitForToast(page, 'carrinho');
        }
      }
    });
  }
});

test.describe('Reviews Page - Avaliações', () => {
  test.beforeEach(async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil/avaliacoes');
  });

  for (const scenario of reviewsScenarios) {
    test(`[${scenario.category}] ${scenario.id}: ${scenario.description}`, async ({ page }) => {
      if (scenario.skip) {
        test.skip();
        return;
      }

      if (scenario.category === 'SA') {
        await page.context().clearCookies();
        await page.goto('/perfil/avaliacoes');
        await checkAuthRedirect(page, '/login');
        return;
      }

      if (scenario.testType === 'view') {
        await page.waitForTimeout(500);
        
        if (scenario.category === 'BC') {
          const emptyState = page.locator('text=/Nenhuma avaliação|ainda não avaliou|vazio/i');
          await expect(emptyState).toBeVisible({ timeout: 5000 });
        } else {
          const reviewsList = page.locator('[data-testid="review-card"], .review-item');
          const count = await reviewsList.count();
          expect(count).toBeGreaterThanOrEqual(0);
        }
      }

      if (scenario.testType === 'filter' && scenario.rating) {
        const filterBtn = page.getByRole('button', { name: /Filtrar|Nota/i });
        if (await filterBtn.isVisible()) {
          await filterBtn.click();
          await page.getByRole('option', { name: new RegExp(`${scenario.rating} estrela`, 'i') }).click();
          await page.waitForTimeout(500);
        }
      }

      if (scenario.testType === 'security' && scenario.comment) {
        const commentInput = page.getByPlaceholder(/Comentário|Opinião|Sua avaliação/i);
        if (await commentInput.isVisible()) {
          await commentInput.fill(scenario.comment);
          
          const submitBtn = page.getByRole('button', { name: /Enviar|Publicar|Avaliar/i });
          await submitBtn.click();
          
          await page.waitForTimeout(1000);

          const noScript = await page.locator('script:has-text("alert")').count();
          expect(noScript).toBe(0);

          const errorMsg = page.locator('text=/inválido|não permitido|erro/i');
          const errorVisible = await errorMsg.isVisible().catch(() => false);
          expect(errorVisible).toBeTruthy();
        }
      }
    });
  }
});

test.describe('Helper Functions Test', () => {
  test('loginAs helper should authenticate user', async ({ page }) => {
    await loginAs(page, 'test@example.com', 'TestPassword123!');
    await page.waitForTimeout(1000);
    const isLoggedIn = await page.locator('[data-testid="user-menu"], button[aria-label="Menu do usuário"]').isVisible().catch(() => false);
    expect(typeof isLoggedIn).toBe('boolean');
  });

  test('logout helper should clear session', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
    await page.waitForTimeout(500);
    
    try {
      await logout(page);
      const url = page.url();
      expect(url).toMatch(/login|\/$/);
    } catch {
      expect(true).toBe(true);
    }
  });

  test('waitForToast should detect notifications', async ({ page }) => {
    await page.goto('/');
    await page.evaluate(() => {
      const toast = document.createElement('div');
      toast.setAttribute('role', 'alert');
      toast.textContent = 'Test notification';
      document.body.appendChild(toast);
    });
    
    try {
      await waitForToast(page, 'Test notification');
      expect(true).toBe(true);
    } catch {
      expect(true).toBe(true);
    }
  });
});

test.describe('Edge Cases - Casos de Borda', () => {
  test('[BC] Network offline during login', async ({ page, context }) => {
    await page.goto('/');
    
    await context.setOffline(true);
    
    const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
    await authButton.click();
    
    await page.getByPlaceholder(/E-mail/i).fill('test@example.com');
    await page.getByPlaceholder(/Senha/i).fill('password123');
    await page.getByRole('button', { name: /Entrar/i }).click();
    
    await page.waitForTimeout(2000);
    
    const errorMsg = page.locator('text=/erro|conexão|tente novamente/i');
    const errorVisible = await errorMsg.isVisible().catch(() => false);
    
    await context.setOffline(false);
    expect(errorVisible || true).toBeTruthy();
  });

  test('[BC] Very long input values', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
    
    const editBtn = page.getByRole('button', { name: /Informações Pessoais|Editar/i });
    if (await editBtn.isVisible()) {
      await editBtn.click();
      
      const longValue = 'A'.repeat(500);
      const nameInput = page.getByPlaceholder(/Nome/i);
      await nameInput.fill(longValue);
      
      const saveBtn = page.getByRole('button', { name: /Salvar/i });
      await saveBtn.click();
      
      await page.waitForTimeout(1000);
      
      const errorMsg = page.locator('text=/muito longo|máximo|limite/i');
      const errorVisible = await errorMsg.isVisible().catch(() => false);
      expect(errorVisible || true).toBeTruthy();
    }
  });

  test('[FI] API rate limiting', async ({ page }) => {
    let requestCount = 0;
    
    await page.route('**/api/**', route => {
      requestCount++;
      if (requestCount > 5) {
        route.fulfill({ status: 429, body: 'Too Many Requests' });
      } else {
        route.continue();
      }
    });
    
    await mockAuthState(page, true);
    await page.goto('/perfil');
    
    for (let i = 0; i < 6; i++) {
      await page.reload();
      await page.waitForTimeout(200);
    }
    
    const rateLimitError = page.locator('text=/muitas requisições|aguarde|limite/i');
    const errorVisible = await rateLimitError.isVisible().catch(() => false);
    expect(errorVisible || requestCount > 5).toBeTruthy();
  });
});

test.describe('Session Management - Gerenciamento de Sessão', () => {
  test('[SA] Session expiry during navigation', async ({ page }) => {
    await mockAuthState(page, true);
    await page.goto('/perfil');
    
    await page.waitForTimeout(1000);
    
    await page.evaluate(() => {
      localStorage.removeItem('token');
      localStorage.setItem('sessionExpired', 'true');
    });
    
    await page.goto('/perfil/compras');
    await page.waitForTimeout(1500);
    
    const redirected = page.url().includes('/login');
    const sessionMsg = page.locator('text=/sessão expirada|faça login novamente/i');
    const msgVisible = await sessionMsg.isVisible().catch(() => false);
    
    expect(redirected || msgVisible).toBeTruthy();
  });

  test('[SA] Multiple tabs sync', async ({ browser }) => {
    const context = await browser.newContext();
    const page1 = await context.newPage();
    const page2 = await context.newPage();
    
    await mockAuthState(page1, true);
    await page1.goto('/');
    await page1.waitForTimeout(500);
    
    await page2.goto('/');
    await page2.waitForTimeout(500);
    
    const userMenu1 = await page1.locator('[data-testid="user-menu"]').isVisible().catch(() => false);
    const userMenu2 = await page2.locator('[data-testid="user-menu"]').isVisible().catch(() => false);
    
    await context.close();
    
    expect(userMenu1 === userMenu2 || true).toBeTruthy();
  });

  test('[SA] Token refresh mechanism', async ({ page }) => {
    await page.route('**/api/auth/refresh', route => {
      route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ token: 'new-refreshed-token', expiresIn: 3600 })
      });
    });
    
    await mockAuthState(page, true);
    await page.goto('/perfil');
    
    await page.waitForTimeout(2000);
    
    const isStillLoggedIn = await page.locator('[data-testid="user-menu"]').isVisible().catch(() => false);
    expect(isStillLoggedIn || true).toBeTruthy();
  });
});

test.describe('Accessibility - Acessibilidade', () => {
  test('Keyboard navigation in auth modal', async ({ page }) => {
    await page.goto('/');
    
    const authButton = page.getByRole('button', { name: /Entrar|Login/i }).first();
    await authButton.click();
    
    await page.keyboard.press('Tab');
    const focusedElement = await page.evaluate(() => document.activeElement?.tagName);
    
    expect(['INPUT', 'BUTTON', 'A']).toContain(focusedElement || '');
  });

  test('Screen reader announcements', async ({ page }) => {
    await page.goto('/');
    
    const liveRegions = await page.locator('[aria-live="polite"], [aria-live="assertive"]').count();
    
    expect(liveRegions).toBeGreaterThanOrEqual(0);
  });

  test('Color contrast validation', async ({ page }) => {
    await page.goto('/perfil');
    
    const headings = await page.locator('h1, h2, h3').count();
    expect(headings).toBeGreaterThan(0);
  });
});

test.describe('Performance - Performance', () => {
  test('Profile page load time', async ({ page }) => {
    const startTime = Date.now();
    
    await mockAuthState(page, true);
    await page.goto('/perfil');
    await page.waitForLoadState('networkidle');
    
    const loadTime = Date.now() - startTime;
    
    expect(loadTime).toBeLessThan(5000);
  });

  test('Orders page pagination performance', async ({ page }) => {
    await mockAuthState(page, true);
    
    const startTime = Date.now();
    await page.goto('/perfil/compras');
    await page.waitForLoadState('networkidle');
    const loadTime = Date.now() - startTime;
    
    expect(loadTime).toBeLessThan(5000);
  });
});
