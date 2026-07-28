import { chromium } from 'playwright';
import { writeFileSync } from 'fs';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await context.newPage();

  const logs = { console: [], network: [], errors: [] };
  page.on('console', msg => logs.console.push(`[${msg.type()}] ${msg.text()}`));
  page.on('pageerror', err => logs.errors.push(`[PAGE_ERROR] ${err.message}\n${err.stack}`));
  page.on('response', resp => {
    if (resp.status() >= 400) {
      logs.network.push(`HTTP ${resp.status()} ${resp.url()}`);
    }
  });

  // Helper to wait for network idle
  async function waitStable(ms = 2000) {
    await page.waitForLoadState('networkidle').catch(() => {});
    await page.waitForTimeout(ms);
  }

  try {
    // 1. Go to login page
    await page.goto('http://localhost:3001/login', { waitUntil: 'networkidle', timeout: 20000 });
    console.log('1. Login page loaded');

    // 2. Fill login form
    const emailField = page.locator('input[type="email"]');
    const passwordField = page.locator('input[type="password"]');
    if (await emailField.isVisible()) {
      await emailField.fill('test@example.com');
      await passwordField.fill('password123');
      await page.locator('button[type="submit"]').click();
      await waitStable(3000);
      console.log('2. Logged in, URL:', page.url());
    } else {
      console.log('2. No login form found, URL:', page.url());
    }

    // 3. Navigate to create graph
    await page.goto('http://localhost:3001/user/graphs/new', { waitUntil: 'networkidle', timeout: 20000 });
    await waitStable();
    console.log('3. Graph create page, URL:', page.url());

    // Check if we got redirected to login (auth issue)
    if (page.url().includes('/login')) {
      console.log('3b. Redirected to login - auth issue');
      // Try logging in from this page
      const emailField2 = page.locator('input[type="email"]');
      if (await emailField2.isVisible()) {
        await emailField2.fill('test@example.com');
        await page.locator('input[type="password"]').fill('password123');
        await page.locator('button[type="submit"]').click();
        await waitStable(3000);
        console.log('3c. Logged in, URL:', page.url());
        // Navigate again
        await page.goto('http://localhost:3001/user/graphs/new', { waitUntil: 'networkidle', timeout: 20000 });
        await waitStable();
        console.log('3d. Graph create page, URL:', page.url());
      }
    }

    // 4. Fill the graph form
    const graphName = `TestGraph_${Date.now()}`;
    
    // Name field
    const nameField = page.locator('input[name="name"]');
    if (await nameField.isVisible()) {
      await nameField.fill(graphName);
      console.log('4a. Filled name:', graphName);
    } else {
      console.log('4a. Name field NOT FOUND');
    }

    // Type select
    const typeSelect = page.locator('select[name="type"]');
    if (await typeSelect.isVisible()) {
      await typeSelect.selectOption('DIRECTED');
      console.log('4b. Selected type');
    }

    // Vertex count slider
    const vertexSlider = page.locator('input[name="vertexCount"]');
    if (await vertexSlider.isVisible()) {
      await vertexSlider.fill('5');
      // Trigger change event
      await vertexSlider.dispatchEvent('input');
      await vertexSlider.dispatchEvent('change');
      console.log('4c. Set vertices to 5');
    }

    // Edge count slider
    const edgeSlider = page.locator('input[name="edgeCount"]');
    if (await edgeSlider.isVisible()) {
      await edgeSlider.fill('7');
      await edgeSlider.dispatchEvent('input');
      await edgeSlider.dispatchEvent('change');
      console.log('4d. Set edges to 7');
    }

    // Weighted checkbox - uncheck it first to simplify
    const weightedCheck = page.locator('input[name="weighted"]');
    if (await weightedCheck.isVisible()) {
      const isChecked = await weightedCheck.isChecked();
      if (isChecked) {
        await weightedCheck.click();
        console.log('4e. Unchecked weighted');
      }
    }

    await page.screenshot({ path: 'debug-bug-form.png', fullPage: true }).catch(() => {});

    // 5. CLICK GENERATE!
    console.log('5. Clicking Generate Graph...');
    const submitBtn = page.locator('button[type="submit"]');
    if (await submitBtn.isVisible()) {
      console.log('5a. Submit button text:', await submitBtn.textContent());
      
      await Promise.all([
        page.waitForNavigation({ timeout: 15000 }).catch(e => console.log('5b. Navigation timeout:', e.message?.substring(0, 50))),
        submitBtn.click()
      ]);
      
      await waitStable(3000);
      console.log('5c. After submit, URL:', page.url());
    } else {
      console.log('5a. Submit button NOT FOUND');
    }

    // 6. Take screenshot of result
    await page.screenshot({ path: 'debug-bug-result.png', fullPage: true }).catch(() => {});
    console.log('6. Screenshot saved');

    // 7. Report
    console.log('\n========== RESULTS ==========');
    console.log('Final URL:', page.url());
    console.log('Page title:', await page.title());

    // Check visible text
    const bodyText = await page.locator('body').textContent().catch(() => '(error)');
    const hasContent = bodyText.length > 100;
    console.log('Body length:', bodyText.length);
    console.log('Has substantial content:', hasContent);

    if (bodyText.includes('Graph Workspace')) console.log('✓ Has "Graph Workspace"');
    if (bodyText.includes('Not Found')) console.log('✗ Shows "Not Found"');
    if (bodyText.includes('No algorithm result')) console.log('✓ Has "No algorithm result"');
    if (bodyText.includes('My Graphs')) console.log('✓ Shows "My Graphs" (header visible)');
    
    // Check for any error toasts
    const toastEl = page.locator('[role="status"], .Toast, [class*="toast"]').first();
    if (await toastEl.isVisible().catch(() => false)) {
      console.log('Toast:', await toastEl.textContent());
    }

    // Network errors
    console.log('\n--- Network errors ---');
    logs.network.forEach(l => console.log(l));

    // Console errors
    console.log('\n--- Console errors ---');
    logs.errors.forEach(l => console.log(l));

    // All console logs with errors/warnings
    console.log('\n--- Console logs (errors/warnings) ---');
    logs.console.filter(l => l.startsWith('[error]') || l.startsWith('[warning]')).forEach(l => console.log(l));

  } catch (err) {
    console.error('SCRIPT ERROR:', err);
  } finally {
    writeFileSync('debug-logs.json', JSON.stringify(logs, null, 2));
    await browser.close();
  }
}

run().catch(console.error);
