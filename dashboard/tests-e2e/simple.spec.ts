import { test, expect } from '@playwright/test';
import { realLogin } from './auth-helpers';

test('login and navigate to setup', async ({ page }) => {
  const errors: string[] = [];

  page.on('console', msg => {
    if (msg.type() === 'error') {
      errors.push(msg.text());
    }
  });

  page.on('pageerror', err => {
    errors.push(err.message);
  });

  await realLogin(page);
  console.log('Logged in, current URL:', page.url());

  await page.goto('/setup');
  console.log('After goto setup, URL:', page.url());
  
  await page.waitForTimeout(2000);
  console.log('After wait, URL:', page.url());

  // Check if page rendered
  const bodyContent = await page.locator('body').innerHTML();
  console.log('Body length:', bodyContent.length);
  
  if (errors.length > 0) {
    console.log('Errors found:', errors);
  }
});