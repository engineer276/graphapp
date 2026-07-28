import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });

  const pageErrors = [];
  const pageErrorStacks = [];
  page.on('pageerror', e => {
    pageErrors.push(e.message.substring(0, 200));
    pageErrorStacks.push({ message: e.message, stack: (e.stack || '').substring(0, 500) });
  });

  async function waitStable(ms = 2000) {
    await page.waitForLoadState('networkidle').catch(() => {});
    await page.waitForTimeout(ms);
  }

  try {
    // Login on production build
    await page.goto('http://localhost:4173/login', { waitUntil: 'networkidle', timeout: 20000 });
    console.log('1. Login page loaded, URL:', page.url());
    
    const emailField = page.locator('input[type="email"]');
    if (await emailField.isVisible()) {
      await emailField.fill('test@example.com');
      await page.locator('input[type="password"]').fill('password123');
      await page.locator('button[type="submit"]').click();
      await waitStable(3000);
      console.log('2. Logged in, URL:', page.url());
    }

    // Navigate to create graph
    await page.goto('http://localhost:4173/user/graphs/new', { waitUntil: 'networkidle', timeout: 20000 });
    await waitStable(2000);
    console.log('3. Create page, URL:', page.url());

    // Fill form
    const graphName = `ProdTest_${Date.now()}`;
    await page.locator('input[name="name"]').fill(graphName);
    await page.locator('select[name="type"]').selectOption('DIRECTED');
    await page.locator('input[name="vertexCount"]').fill('5');
    await page.locator('input[name="vertexCount"]').dispatchEvent('input');
    await page.locator('input[name="vertexCount"]').dispatchEvent('change');
    await page.locator('input[name="edgeCount"]').fill('7');
    await page.locator('input[name="edgeCount"]').dispatchEvent('input');
    await page.locator('input[name="edgeCount"]').dispatchEvent('change');
    const weightedCheck = page.locator('input[name="weighted"]');
    if (await weightedCheck.isChecked()) await weightedCheck.click();

    // Click Generate
    const submitBtn = page.locator('button[type="submit"]');
    await Promise.all([
      page.waitForNavigation({ timeout: 15000 }).catch(() => {}),
      submitBtn.click()
    ]);
    await waitStable(4000);
    console.log('4. After generate, URL:', page.url());

    // Check page state
    const bodyText = await page.locator('body').textContent().catch(() => '');
    const canvasCount = await page.locator('canvas').count();
    const bodyHtml = await page.locator('#root').innerHTML().catch(() => '');

    console.log('\n=== PRODUCTION TEST RESULTS ===');
    console.log('Body length:', bodyText.length);
    console.log('Body > 100:', bodyText.length > 100);
    console.log('Canvas count:', canvasCount);
    console.log('Has Graph Workspace:', bodyText.includes('Graph Workspace'));
    console.log('Has No algorithm result:', bodyText.includes('No algorithm result'));

    if (canvasCount > 0) {
      const box = await page.locator('canvas').first().boundingBox();
      console.log('Canvas size:', box ? `${box.width}x${box.height}` : 'unknown');
    }

    console.log('\nPage errors:', pageErrors.length);
    pageErrors.forEach((e, i) => console.log(`  ${i+1}. ${e}`));
    console.log('\nError stack traces:');
    pageErrorStacks.forEach((s, i) => console.log(`  ${i+1}. ${s.message}\n     ${s.stack}`));

    if (pageErrors.length === 0 && canvasCount > 0) {
      console.log('\n✓ VERDICT: Graph renders perfectly in production');
    } else if (pageErrors.length === 0) {
      console.log('\n⚠ No errors but no canvas');
    } else {
      console.log(`\n✗ ${pageErrors.length} error(s) found`);
    }

  } catch (err) {
    console.error('ERROR:', err.message);
  } finally {
    await browser.close();
  }
}

run().catch(console.error);
