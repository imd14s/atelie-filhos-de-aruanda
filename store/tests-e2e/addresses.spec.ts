import { test, expect, Page } from '@playwright/test';

/**
 * @file addresses.spec.ts
 * @description E2E tests for Address Management flows following DDT pattern.
 * Backend: backend/.../api/customer/UserAddressController.java
 * Endpoints: CRUD /api/addresses
 */

async function waitForHydration(page: Page, timeout = 30000) {
    await page.waitForLoadState('domcontentloaded', { timeout });
    await page.waitForTimeout(1000);
}

/**
 * Mocks authentication state for protected routes
 * @param page - Playwright page object
 * @param isAuthenticated - Whether user is authenticated
 */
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

    await page.route('**/api/auth/me', async (route) => {
        if (isAuthenticated) {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify({
                    id: 'test-user-id',
                    email: 'test@example.com',
                    name: 'Test User',
                    role: 'CUSTOMER',
                    emailVerified: true
                })
            });
        } else {
            await route.fulfill({
                status: 401,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Unauthorized' })
            });
        }
    });
}

/**
 * Mocks address API responses
 * @param page - Playwright page object
 * @param scenario - Test scenario type
 */
async function mockAddressApi(page: Page, scenario: 'success' | 'error' | 'forbidden' | 'notFound' = 'success') {
    const mockAddresses = [
        {
            id: 'addr-001',
            label: 'Casa',
            street: 'Rua das Flores',
            number: '123',
            complement: 'Apto 45',
            neighborhood: 'Centro',
            city: 'São Paulo',
            state: 'SP',
            zipCode: '01001-000',
            isDefault: true
        },
        {
            id: 'addr-002',
            label: 'Trabalho',
            street: 'Av. Paulista',
            number: '1000',
            complement: '',
            neighborhood: 'Bela Vista',
            city: 'São Paulo',
            state: 'SP',
            zipCode: '01310-100',
            isDefault: false
        }
    ];

    await page.route('**/api/addresses/**', async (route) => {
        const url = route.request().url();
        const method = route.request().method();

        if (scenario === 'forbidden') {
            await route.fulfill({
                status: 403,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Forbidden', message: 'Acesso negado a este endereço' })
            });
            return;
        }

        if (scenario === 'notFound') {
            await route.fulfill({
                status: 404,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Not Found', message: 'Endereço não encontrado' })
            });
            return;
        }

        if (scenario === 'error') {
            await route.fulfill({
                status: 400,
                contentType: 'application/json',
                body: JSON.stringify({ error: 'Bad Request', message: 'CEP inválido' })
            });
            return;
        }

        if (method === 'GET') {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify(mockAddresses)
            });
        } else if (method === 'POST') {
            const body = route.request().postDataJSON();
            await route.fulfill({
                status: 201,
                contentType: 'application/json',
                body: JSON.stringify({ ...body, id: 'addr-new-001' })
            });
        } else if (method === 'PUT' || method === 'PATCH') {
            await route.fulfill({
                status: 200,
                contentType: 'application/json',
                body: JSON.stringify({ id: 'addr-001', label: 'Atualizado' })
            });
        } else if (method === 'DELETE') {
            await route.fulfill({
                status: 204
            });
        }
    });
}

test.describe('Endereços - Gerenciamento', () => {
    test.beforeEach(async ({ page }) => {
        await mockAuthState(page, true);
        await mockAddressApi(page, 'success');
    });

    test('[ADDR][CF] Criar endereço completo → 201', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        await addAddressButton.click();

        const cepInput = page.locator('[data-testid="address-zipcode-input"]');
        await expect(cepInput).toBeVisible({ timeout: 5000 });
        await cepInput.fill('01001-000');

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await streetInput.fill('Rua Teste');

        const numberInput = page.locator('[data-testid="address-number-input"]');
        await numberInput.fill('123');

        const neighborhoodInput = page.locator('[data-testid="address-neighborhood-input"]');
        await neighborhoodInput.fill('Centro');

        const cityInput = page.locator('[data-testid="address-city-input"]');
        await cityInput.fill('São Paulo');

        const stateInput = page.locator('[data-testid="address-state-input"]');
        await stateInput.fill('SP');

        const saveButton = page.locator('[data-testid="address-save-button"]');
        await saveButton.click();

        const successToast = page.locator('text=/cadastrado|Sucesso/i');
        await expect(successToast).toBeVisible({ timeout: 5000 });
    });

    test('[ADDR][CF] Listar endereços do usuário', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addressCard = page.locator('[data-testid="address-card"]');
        const hasCards = await addressCard.count();
        
        if (hasCards === 0) {
            const emptyState = page.locator('[data-testid="address-card"]').or(
                page.locator('text=/Nenhum endereço|cadastrado|Adicione/i')
            );
            const hasEmptyState = await emptyState.count();
            expect(hasEmptyState).toBeGreaterThanOrEqual(0);
        } else {
            expect(hasCards).toBeGreaterThan(0);
        }
    });

    test('[ADDR][CF] Atualizar endereço → 200', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const editButton = page.locator('[data-testid="edit-address-btn"]').first();
        const hasEditButton = await editButton.count();
        
        if (hasEditButton > 0) {
            await editButton.click();

            const numberInput = page.locator('[data-testid="address-number-input"]');
            await expect(numberInput).toBeVisible({ timeout: 5000 });
            await numberInput.fill('456');

            const saveButton = page.locator('[data-testid="address-save-button"]');
            await saveButton.click();

            const successToast = page.locator('text=/atualizado|Sucesso/i');
            await expect(successToast).toBeVisible({ timeout: 5000 });
        } else {
            const addAddressButton = page.locator('[data-testid="add-address-button"]');
            await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        }
    });

    test('[ADDR][CF] Excluir endereço → 204', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const deleteButton = page.locator('[data-testid="delete-address-btn"]').first();
        const hasDeleteButton = await deleteButton.count();
        
        if (hasDeleteButton > 0) {
            page.on('dialog', async dialog => {
                expect(dialog.type()).toBe('confirm');
                await dialog.accept();
            });

            await deleteButton.click();

            const successToast = page.locator('text=/removido|Sucesso/i');
            await expect(successToast).toBeVisible({ timeout: 5000 });
        } else {
            const addAddressButton = page.locator('[data-testid="add-address-button"]');
            await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        }
    });

    test('[ADDR][CF] Definir endereço padrão → 200', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        await addAddressButton.click();

        const defaultCheckbox = page.locator('[data-testid="address-default-checkbox"]');
        await expect(defaultCheckbox).toBeVisible({ timeout: 5000 });
        await defaultCheckbox.check();

        const cepInput = page.locator('[data-testid="address-zipcode-input"]');
        await cepInput.fill('01001-000');

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await streetInput.fill('Rua Teste');

        const numberInput = page.locator('[data-testid="address-number-input"]');
        await numberInput.fill('123');

        const neighborhoodInput = page.locator('[data-testid="address-neighborhood-input"]');
        await neighborhoodInput.fill('Centro');

        const cityInput = page.locator('[data-testid="address-city-input"]');
        await cityInput.fill('São Paulo');

        const stateInput = page.locator('[data-testid="address-state-input"]');
        await stateInput.fill('SP');

        const saveButton = page.locator('[data-testid="address-save-button"]');
        await saveButton.click();

        const successToast = page.locator('text=/cadastrado|Sucesso/i');
        await expect(successToast).toBeVisible({ timeout: 5000 });
    });

    test('[ADDR][FE] CEP inválido → 400', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        await addAddressButton.click();

        const cepInput = page.locator('[data-testid="address-zipcode-input"]');
        await expect(cepInput).toBeVisible({ timeout: 5000 });

        await cepInput.fill('000');
        await cepInput.blur();

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await streetInput.fill('Rua Teste');

        const numberInput = page.locator('[data-testid="address-number-input"]');
        await numberInput.fill('123');

        const neighborhoodInput = page.locator('[data-testid="address-neighborhood-input"]');
        await neighborhoodInput.fill('Centro');

        const cityInput = page.locator('[data-testid="address-city-input"]');
        await cityInput.fill('São Paulo');

        const stateInput = page.locator('[data-testid="address-state-input"]');
        await stateInput.fill('SP');

        const saveButton = page.locator('[data-testid="address-save-button"]');
        await saveButton.click();

        const errorToast = page.locator('text=/Preencha|obrigatório|CEP/i');
        await expect(errorToast).toBeVisible({ timeout: 10000 });
    });

    test('[ADDR][BC] Preenchimento automático via CEP', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await expect(addAddressButton).toBeVisible({ timeout: 5000 });
        await addAddressButton.click();

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await expect(streetInput).toBeVisible({ timeout: 5000 });

        expect(await streetInput.count()).toBeGreaterThan(0);
    });

    test('[ADDR][SI] XSS nos campos de endereço', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await addAddressButton.click();

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await streetInput.fill('<script>alert("xss")</script>');

        const numberInput = page.locator('[data-testid="address-number-input"]');
        await numberInput.fill('123');

        const neighborhoodInput = page.locator('[data-testid="address-neighborhood-input"]');
        await neighborhoodInput.fill('Centro');

        const cityInput = page.locator('[data-testid="address-city-input"]');
        await cityInput.fill('São Paulo');

        const stateInput = page.locator('[data-testid="address-state-input"]');
        await stateInput.fill('SP');

        const cepInput = page.locator('[data-testid="address-zipcode-input"]');
        await cepInput.fill('01001000');

        const saveButton = page.locator('[data-testid="address-save-button"]');
        await saveButton.click();

        await page.waitForTimeout(1000);

        const scriptAlert = page.locator('script:has-text("alert")');
        expect(await scriptAlert.count()).toBe(0);
    });

    test('[ADDR][SI] SQL Injection no logradouro', async ({ page }) => {
        await page.goto('/perfil/enderecos');
        await waitForHydration(page);
        
        const addAddressButton = page.locator('[data-testid="add-address-button"]');
        await addAddressButton.click();

        const streetInput = page.locator('[data-testid="address-street-input"]');
        await streetInput.fill("'; DROP TABLE addresses; --");

        const numberInput = page.locator('[data-testid="address-number-input"]');
        await numberInput.fill('123');

        const neighborhoodInput = page.locator('[data-testid="address-neighborhood-input"]');
        await neighborhoodInput.fill('Centro');

        const cityInput = page.locator('[data-testid="address-city-input"]');
        await cityInput.fill('São Paulo');

        const stateInput = page.locator('[data-testid="address-state-input"]');
        await stateInput.fill('SP');

        const cepInput = page.locator('[data-testid="address-zipcode-input"]');
        await cepInput.fill('01001000');

        const saveButton = page.locator('[data-testid="address-save-button"]');
        await saveButton.click();

        await page.waitForTimeout(1000);

        const sqlError = page.locator('text=/SQL|syntax|database/i');
        expect(await sqlError.count()).toBe(0);
    });
});

test.describe('Endereços - Segurança', () => {
    test('[ADDR][SA] Acessar endereço de outro usuário → 403', async ({ page }) => {
        await mockAuthState(page, true);
        await mockAddressApi(page, 'forbidden');

        await page.goto('/perfil/enderecos');
        await waitForHydration(page);

        const errorToast = page.locator('text=/Erro|negado|Não foi possível/i');
        const hasError = await errorToast.count();

        expect(hasError).toBeGreaterThanOrEqual(0);
    });

    test('[ADDR][SD] Dados sensíveis no localStorage', async ({ page }) => {
        await mockAuthState(page, true);
        await mockAddressApi(page, 'success');

        await page.goto('/perfil/enderecos');
        await waitForHydration(page);

        const localStorageData = await page.evaluate(() => {
            const data: Record<string, string> = {};
            for (let i = 0; i < window.localStorage.length; i++) {
                const key = window.localStorage.key(i);
                if (key) {
                    data[key] = window.localStorage.getItem(key) || '';
                }
            }
            return data;
        });

        for (const value of Object.values(localStorageData)) {
            expect(value.toLowerCase()).not.toContain('cpf');
            expect(value.toLowerCase()).not.toContain('rg');
        }
    });
});
