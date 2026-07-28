import { chromium } from 'playwright';

async function run() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage();

  // Collect console logs and errors
  const logs = [];
  page.on('console', msg => logs.push(`[${msg.type()}] ${msg.text()}`));
  page.on('pageerror', err => logs.push(`[PAGE_ERROR] ${err.message}\n${err.stack}`));

  // Collect network requests (to see API responses)
  const networkErrors = [];
  page.on('response', response => {
    if (response.status() >= 400) {
      networkErrors.push(`${response.status()} ${response.url()}`);
    }
  });

  try {
    // Step 1: Navigate to app
    await page.goto('http://localhost:3001/login', { waitUntil: 'networkidle', timeout: 15000 });
    console.log('=== Login page loaded ===');

    // Step 2: Check if we need to register or login
    // Try logging in with test credentials
    const emailInput = await page.$('input[type="email"]');
    if (emailInput) {
      console.log('Found email input, filling login form...');
      await emailInput.fill('test@example.com');
      await page.$eval('input[type="password"]', el => el.value = 'password123');
      // Click login button
      const loginBtn = await page.$('button[type="submit"]');
      if (loginBtn) {
        await loginBtn.click();
        await page.waitForTimeout(2000);
      }
    }

    // Step 3: Navigate to create graph page
    await page.goto('http://localhost:3001/user/graphs/new', { waitUntil: 'networkidle', timeout: 15000 });
    console.log('=== Create graph page loaded ===');
    console.log('Current URL:', page.url());

    // Step 4: Fill the form
    // Check if there's a name input
    const nameInput = await page.$('input[name="name"]');
    if (nameInput) {
      await nameInput.fill('Test Graph ' + Date.now());
      console.log('Filled name');
    } else {
      console.log('No name input found');
    }

    // Check if there's a vertex count slider
    const vertexSlider = await page.$('input[name="vertexCount"]');
    if (vertexSlider) {
      await vertexSlider.fill('5');
      console.log('Set vertex count to 5');
    }

    const edgeSlider = await page.$('input[name="edgeCount"]');
    if (edgeSlider) {
      await edgeSlider.fill('7');
      console.log('Set edge count to 7');
    }

    // Step 5: Click generate
    const submitBtn = await page.$('button[type="submit"]');
    if (submitBtn) {
      console.log('Clicking Generate Graph...');
      await Promise.all([
        page.waitForNavigation({ timeout: 10000 }).catch(() => {}),
        submitBtn.click()
      ]);
      await page.waitForTimeout(2000);
      console.log('Current URL after submit:', page.url());
    }

    // Step 6: Report state
    const html = await page.content();
    const hasContent = html.includes('Graph Workspace') || html.includes('GraphCanvas') || html.includes('Not Found') || html.includes('loading');
    
    console.log('=== RESULTS ===');
    console.log('Has content:', hasContent);
    console.log('Page URL:', page.url());
    console.log('Page title:', await page.title());

    // Check for error toasts
    const toastText = await page.$eval('div[role="status"]', el => el.textContent).catch(() => 'no toast');
    console.log('Toast:', toastText);

    // Network errors
    console.log('\n=== NETWORK ERRORS ===');
    networkErrors.forEach(e => console.log(e));

    // Console logs
    console.log('\n=== CONSOLE LOGS ===');
    logs.forEach(l => console.log(l));

  } catch (err) {
    console.error('Script error:', err);
  } finally {
    await browser.close();
  }
}

run().catch(console.error);
