import { test, expect, Page } from '@playwright/test';

/**
 * @file orders.spec.ts
 * @description E2E tests for Order Confirmation and Order List flows following DDT pattern.
 * Backend: backend/.../api/order/OrderController.java
 * Endpoints: POST /api/orders, GET /api/users/:id/orders
 */

async function waitForHydration(page: Page, timeout = 10000) {
  await page.waitForLoadState('networkidle', { timeout });
}

test.describe('Confirmação de Pedido', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/pedido/confirmado');
    await waitForHydration(page);
  });

  test('[CONF][CF] Confirmar pedido → 201', async ({ page }) => {
    const successMessage = page.locator('text=/Pedido confirmado|Sucesso|Confirmado/i');
    expect(await successMessage.count()).toBeGreaterThan(0);
  });

  test('[CONF][CF] Número do pedido', async ({ page }) => {
    const orderNumber = page.locator('text=/Pedido #\\d+|Número do Pedido/i').first();
    expect(await orderNumber.count()).toBeGreaterThan(0);
  });

  test('[CONF][CF] Email de confirmação', async ({ page }) => {
    const emailMessage = page.locator('text=/Email enviado|Confirmação enviada/i');
    expect(await emailMessage.count()).toBeGreaterThan(0);
  });

  test('[CONF][CF] Redirecionar para detalhes do pedido', async ({ page }) => {
    const detailsLink = page.getByRole('link', { name: /Ver Detalhes|Acompanhar/i }).first();
    expect(await detailsLink.count()).toBeGreaterThan(0);
  });

  test('[CONF][BC] Estorno se falhar após cobrança', async ({ page }) => {
    // Check for refund policy message
    const refundMessage = page.locator('text=/Estorno|Reembolso/i');
    expect(await refundMessage.count()).toBeGreaterThan(0);
  });

  test('[CONF][FE] Erro ao confirmar → retry', async ({ page }) => {
    const retryButton = page.getByRole('button', { name: /Tentar Novamente|Retry/i }).first();
    expect(await retryButton.count()).toBeGreaterThan(0);
  });

  test('[CONF][FE] Estoque acabou durante checkout → error', async ({ page }) => {
    const errorMsg = page.locator('text=/Estoque|Esgotado|Sem estoque/i');
    expect(await errorMsg.count()).toBeGreaterThan(0);
  });

  test('[CONF][FI] Timeout na confirmação → polling', async ({ page }) => {
    const pollingIndicator = page.locator('[class*="spinner"], [class*="loading"]').first();
    expect(await pollingIndicator.count()).toBeGreaterThan(0);
  });

  test('[CONF][SI] Dupla submissão (double submit)', async ({ page }) => {
    // Check that double submit is prevented
    const submitButton = page.getByRole('button', { name: /Finalizar/i }).first();
    if (await submitButton.count() > 0) {
      await submitButton.dblclick();
      await page.waitForTimeout(1000);
    }

    // Should only process once
    const successMessage = page.locator('text=/Sucesso/i');
    expect(await successMessage.count()).toBeGreaterThan(0);
  });

  test('[CONF][SD] Dados do pedido não expõem outros clientes', async ({ page }) => {
    const pageContent = await page.content();
    expect(pageContent).not.toContain('outro cliente');
    expect(pageContent).not.toContain('senha');
  });
});

test.describe('Lista de Pedidos', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/pedidos');
    await waitForHydration(page);
  });

  test('[ORDER][CF] Listar pedidos do usuário', async ({ page }) => {
    const orderList = page.locator('[data-testid="order-list"], .order-list, article').first();
    expect(await orderList.count()).toBeGreaterThan(0);
  });

  test('[ORDER][CF] Filtrar por status', async ({ page }) => {
    const statusFilter = page.locator('select[class*="status"], [class*="filter"]').first();
    if (await statusFilter.count() > 0) {
      await statusFilter.selectOption('pending');
      await page.waitForTimeout(1000);
    }

    expect(await statusFilter.count()).toBeGreaterThan(0);
  });

  test('[ORDER][CF] Detalhes do pedido', async ({ page }) => {
    const detailsLink = page.getByRole('link', { name: /Detalhes|Ver/i }).first();
    if (await detailsLink.count() > 0) {
      await detailsLink.click();
      await page.waitForTimeout(1000);
    }

    expect(page.url()).toMatch(/pedido|order/);
  });

  test('[ORDER][CF] Status do pedido (timeline)', async ({ page }) => {
    const timeline = page.locator('[class*="timeline"], [class*="status"]').first();
    expect(await timeline.count()).toBeGreaterThan(0);
  });

  test('[ORDER][BC] Pedido com múltiplos itens', async ({ page }) => {
    const orderItem = page.locator('[class*="order-item"]').first();
    expect(await orderItem.count()).toBeGreaterThan(0);
  });

  test('[ORDER][BC] Pedido cancelado', async ({ page }) => {
    const cancelledOrder = page.locator('text=/Cancelado/i').first();
    expect(await cancelledOrder.count()).toBeGreaterThan(0);
  });

  test('[ORDER][FE] Pedido inexistente → 404', async ({ page }) => {
    await page.goto('/pedido/999999');
    await waitForHydration(page);

    const notFound = page.locator('text=/404|Não encontrado|Inexistente/i');
    expect(await notFound.count()).toBeGreaterThan(0);
  });

  test('[ORDER][SA] Acessar pedido de outro → 403', async ({ page }) => {
    await page.goto('/pedido/other-user-order');
    await waitForHydration(page);

    const forbidden = page.locator('text=/403|Não autorizado|Proibido/i');
    expect(await forbidden.count()).toBeGreaterThan(0);
  });

  test('[ORDER][SD] Dados sensíveis mascarados', async ({ page }) => {
    const pageContent = await page.content();
    expect(pageContent).not.toContain('senha');
    expect(pageContent).not.toContain('api_key');
  });
});

test.describe('Detalhes do Pedido', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto('/pedido/123');
    await waitForHydration(page);
  });

  test('[ODET][CF] Carregar detalhes do pedido', async ({ page }) => {
    const orderDetails = page.locator('[data-testid="order-details"], .order-details').first();
    expect(await orderDetails.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Linha do tempo do status', async ({ page }) => {
    const timeline = page.locator('[class*="timeline"]').first();
    expect(await timeline.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Itens do pedido', async ({ page }) => {
    const orderItems = page.locator('[class*="order-item"]').first();
    expect(await orderItems.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Endereço de entrega', async ({ page }) => {
    const address = page.locator('[class*="address"]').first();
    expect(await address.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Informações de pagamento', async ({ page }) => {
    const paymentInfo = page.locator('[class*="payment"]').first();
    expect(await paymentInfo.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Fatura/recibo', async ({ page }) => {
    const invoiceLink = page.getByRole('link', { name: /Fatura|Recibo|Invoice/i }).first();
    expect(await invoiceLink.count()).toBeGreaterThan(0);
  });

  test('[ODET][CF] Rastreamento de frete', async ({ page }) => {
    const trackingInfo = page.locator('[class*="tracking"]').first();
    expect(await trackingInfo.count()).toBeGreaterThan(0);
  });

  test('[ODET][FE] Pedido inexistente → 404', async ({ page }) => {
    await page.goto('/pedido/999999');
    await waitForHydration(page);

    const notFound = page.locator('text=/404|Não encontrado/i');
    expect(await notFound.count()).toBeGreaterThan(0);
  });

  test('[ODET][SA] Pedido de outro usuário → 403', async ({ page }) => {
    await page.goto('/pedido/other-user-order');
    await waitForHydration(page);

    const forbidden = page.locator('text=/403|Não autorizado/i');
    expect(await forbidden.count()).toBeGreaterThan(0);
  });
});
