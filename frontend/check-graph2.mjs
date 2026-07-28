import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });
  
  page.on('console', msg => {
    if (msg.type() === 'error') console.log('CONSOLE_ERROR:', msg.text().substring(0, 120));
  });
  page.on('pageerror', e => console.log('PAGE_ERROR:', e.message.substring(0, 120)));

  // Login
  await page.goto('http://localhost:3001/login', { waitUntil: 'networkidle', timeout: 20000 });
  const ef = page.locator('input[type="email"]');
  if (await ef.isVisible()) {
    await ef.fill('test@example.com');
    await page.locator('input[type="password"]').fill('password123');
    await page.locator('button[type="submit"]').click();
    await page.waitForTimeout(3000);
  }
  console.log('After login URL:', page.url());

  // Go directly to graph 19 (created in last test)
  await page.goto('http://localhost:3001/user/graphs/19', { waitUntil: 'networkidle', timeout: 20000 });
  await page.waitForTimeout(3000);
  console.log('Graph 19 URL:', page.url());

  // Full body HTML to understand what's rendered
  const html = await page.locator('#root').innerHTML().catch(() => '(no root)');
  console.log('ROOT HTML length:', html.length);
  console.log('ROOT HTML sample:', html.substring(0, 500));

  // Check key elements
  console.log('Has canvas-card:', html.includes('canvas-card'));
  console.log('Has cy-container:', html.includes('cy-container'));
  console.log('Has CytoscapeComponent divs:', (html.match(/<div/g) || []).length + ' divs');
  
  // Check what text is visible
  const bodyText = await page.locator('body').textContent().catch(() => '');
  const lines = bodyText.split('\n').filter(l => l.trim()).slice(0, 20);
  console.log('\n--- BODY TEXT (first 20 lines) ---');
  lines.forEach(l => console.log('  ' + l.trim()));

  await browser.close();
}

run().catch(console.error);
