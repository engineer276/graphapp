import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });

  const pageErrors = [];
  page.on('pageerror', e => pageErrors.push(e.message.substring(0, 150)));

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

    // Navigate to graph 19 (already created) 
    await page.goto('http://localhost:3001/user/graphs/20', { waitUntil: 'networkidle', timeout: 20000 });
    await waitStable(4000);
    console.log('URL:', page.url());

    // Check canvases
    const canvases = page.locator('canvas');
    const count = await canvases.count();
    console.log('Canvas count:', count);

    for (let i = 0; i < count; i++) {
      const c = canvases.nth(i);
      const box = await c.boundingBox();
      const visible = await c.isVisible();
      console.log(`  Canvas ${i}: visible=${visible}, box=${JSON.stringify(box)}`);
    }

    // Check if the cy container div is present and sized
    const cyDiv = page.locator('div').filter({ has: page.locator('canvas') }).first();
    const cyVisible = await cyDiv.isVisible().catch(() => false);
    console.log('CY div visible:', cyVisible);

    // Check page content  
    const bodyText = await page.locator('body').textContent().catch(() => '');
    console.log('Body length:', bodyText.length);
    console.log('Has Graph Workspace:', bodyText.includes('Graph Workspace'));
    console.log('Has graph name:', bodyText.includes('TestGraph') || bodyText.includes('Verify'));
    console.log('Has canvas card:', bodyText.includes('canvas-card'));

    // Check if graph data is rendered (check for node labels)
    const pageHtml = await page.locator('#root').innerHTML().catch(() => '');
    console.log('Root HTML length:', pageHtml.length);

    // Check for cytoscape canvas rendering by checking if canvas has non-zero size
    const firstCanvas = canvases.first();
    const box = await firstCanvas.boundingBox();
    if (box && box.width > 0 && box.height > 0) {
      console.log('\n✓ CANVAS IS RENDERED at', box.width, 'x', box.height);
    }

    console.log('\n--- Page errors (' + pageErrors.length + ') ---');
    pageErrors.forEach((e, i) => console.log(`  ${i+1}. ${e}`));

    // Check if graph elements are visible in the canvas
    // Cytoscape should render the graph - verify by checking pixel data
    if (count > 0) {
      const canvas = canvases.first();
      const snapshot = await canvas.screenshot();
      console.log('Canvas screenshot size:', snapshot.length, 'bytes');
    }

    if (pageErrors.length === 0) {
      console.log('\n✓ VERDICT: No page errors');
    } else {
      console.log(`\n⚠ VERDICT: ${pageErrors.length} error(s)`);
    }

  } catch (err) {
    console.error('SCRIPT ERROR:', err.message);
  } finally {
    await browser.close();
  }
}

run().catch(console.error);
