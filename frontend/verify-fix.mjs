import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });

  const errors = { page: [], console: [] };
  const hasCanvas = { value: false };

  page.on('pageerror', e => errors.page.push(e.message.substring(0, 200)));
  page.on('console', msg => {
    if (msg.type() === 'error') {
      const text = msg.text();
      // Skip CORS/network 403 errors - they're a separate issue
      if (!text.includes('403') && !text.includes('Failed to load resource') && !text.includes('AxiosError')) {
        errors.console.push(text.substring(0, 200));
      }
    }
  });

  async function waitStable(ms = 2000) {
    await page.waitForLoadState('networkidle').catch(() => {});
    await page.waitForTimeout(ms);
  }

  try {
    // Login
    await page.goto('http://localhost:3001/login', { waitUntil: 'networkidle', timeout: 20000 });
    const emailField = page.locator('input[type="email"]');
    if (await emailField.isVisible()) {
      await emailField.fill('test@example.com');
      await page.locator('input[type="password"]').fill('password123');
      await page.locator('button[type="submit"]').click();
      await waitStable(3000);
    }

    // Create a new graph
    await page.goto('http://localhost:3001/user/graphs/new', { waitUntil: 'networkidle', timeout: 20000 });
    await waitStable(2000);

    const graphName = `Verify_${Date.now()}`;
    await page.locator('input[name="name"]').fill(graphName);
    await page.locator('select[name="type"]').selectOption('DIRECTED');
    await page.locator('input[name="vertexCount"]').fill('5');
    await page.locator('input[name="vertexCount"]').dispatchEvent('input');
    await page.locator('input[name="vertexCount"]').dispatchEvent('change');
    await page.locator('input[name="edgeCount"]').fill('7');
    await page.locator('input[name="edgeCount"]').dispatchEvent('input');
    await page.locator('input[name="edgeCount"]').dispatchEvent('change');
    // Uncheck weighted if checked
    const weightedCheck = page.locator('input[name="weighted"]');
    if (await weightedCheck.isChecked()) {
      await weightedCheck.click();
    }

    // Click Generate
    const submitBtn = page.locator('button[type="submit"]');
    await Promise.all([
      page.waitForNavigation({ timeout: 15000 }).catch(() => {}),
      submitBtn.click()
    ]);
    await waitStable(4000);
    console.log('After generate URL:', page.url());

    // CRITICAL CHECK: Does the page have content?
    const bodyText = await page.locator('body').textContent().catch(() => '');
    console.log('Body length:', bodyText.length);
    console.log('Body length > 100:', bodyText.length > 100);

    // CRITICAL CHECK: Is there a Cytoscape canvas?
    const canvasCount = await page.locator('canvas').count();
    console.log('Canvas count:', canvasCount);

    // Get rendered HTML
    const rootHtml = await page.locator('#root').innerHTML().catch(() => '');
    console.log('Root HTML length:', rootHtml.length);
    console.log('Has canvas-card:', rootHtml.includes('canvas-card'));
    console.log('Has Graph Workspace:', bodyText.includes('Graph Workspace'));
    console.log('Has No algorithm result:', bodyText.includes('No algorithm result'));

    // Report errors
    console.log('\n--- Page errors ---');
    errors.page.forEach((e, i) => console.log(`  ${i+1}. ${e}`));
    console.log('--- Console errors (non-network) ---');
    errors.console.forEach((e, i) => console.log(`  ${i+1}. ${e}`));

    if (errors.page.length === 0 && canvasCount > 0) {
      console.log('\n✓ VERDICT: FIXED - Graph renders successfully');
    } else if (errors.page.length === 0 && canvasCount === 0) {
      console.log('\n⚠ VERDICT: No page errors but no canvas - might need more investigation');
    } else {
      console.log(`\n✗ VERDICT: ${errors.page.length} page error(s) found`);
    }

  } catch (err) {
    console.error('SCRIPT ERROR:', err.message);
  } finally {
    await browser.close();
  }
}

run().catch(console.error);
