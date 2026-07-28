import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  
  const errors = [];
  page.on('pageerror', e => errors.push(e.message.substring(0, 120)));

  // Login
  await page.goto('http://localhost:3001/login', { waitUntil: 'networkidle', timeout: 20000 });
  const ef = page.locator('input[type="email"]');
  if (await ef.isVisible()) {
    await ef.fill('test@example.com');
    await page.locator('input[type="password"]').fill('password123');
    await page.locator('button[type="submit"]').click();
    await page.waitForTimeout(3000);
  }

  // Go to graphs list, find the last graph
  await page.goto('http://localhost:3001/user/graphs', { waitUntil: 'networkidle', timeout: 20000 });
  await page.waitForTimeout(2000);
  console.log('GRAPHS LIST URL:', page.url());

  // Collect graph links
  const links = await page.locator('a[href*="/user/graphs/"]').all();
  let graphId = null;
  for (const link of links) {
    const href = await link.getAttribute('href');
    if (href && !href.endsWith('/new')) {
      const match = href.match(/\/user\/graphs\/(\d+)/);
      if (match) graphId = match[1];
    }
  }
  console.log('LATEST GRAPH ID:', graphId || '(none found)');

  if (graphId) {
    await page.goto(`http://localhost:3001/user/graphs/${graphId}`, { waitUntil: 'networkidle', timeout: 20000 });
    await page.waitForTimeout(3000);
    console.log('GRAPH VIEW URL:', page.url());

    // Check canvas presence
    const canvasCount = await page.locator('canvas').count();
    console.log('CANVAS count:', canvasCount);

    // Check cytoscape container
    const cyDiv = page.locator('div[class*="cytoscape"], div[style*="100%"]').first();
    const cyVisible = await cyDiv.isVisible().catch(() => false);
    console.log('CY container visible:', cyVisible);
    const cyWidth = await cyDiv.getAttribute('style').catch(() => '(error)');
    console.log('CY container style:', cyWidth?.substring(0, 60));

    // Body text
    const bodyText = await page.locator('body').textContent().catch(() => '');
    console.log('BODY length:', bodyText.length);
    console.log('Has Graph Workspace:', bodyText.includes('Graph Workspace'));
    console.log('Has No algorithm result:', bodyText.includes('No algorithm result'));
    console.log('Has graph name:', bodyText.includes('TestGraph'));
    console.log('Has canvas-card:', bodyText.includes('canvas-card'));

    // Check page structure
    const svgCount = await page.locator('svg').count();
    console.log('SVG count:', svgCount);
  }

  console.log('\nERRORS:');
  errors.forEach((e, i) => console.log(`  ${i+1}. ${e}`));

  await browser.close();
}

run().catch(console.error);
