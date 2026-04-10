import { test, expect } from '@playwright/test';

test('simple page load', async ({ page }) => {
  const errors: string[] = [];

  page.on('console', msg => {
    if (msg.type() === 'error') {
      errors.push(msg.text());
    }
  });

  page.on('pageerror', err => {
    errors.push(err.message);
  });

  await page.goto('http://localhost:3000/login', { waitUntil: 'networkidle' });
  await page.waitForTimeout(3000);

  if (errors.length > 0) {
    console.log('Errors found:', errors);
  }

  // Check if React rendered anything
  const bodyContent = await page.locator('body').innerHTML();
  console.log('Body content:', bodyContent.substring(0, 500));

  // Try to find the input
  const inputCount = await page.locator('input').count();
  console.log('Input count:', inputCount);
});