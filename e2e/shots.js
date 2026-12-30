// Снимает скриншоты основных экранов в headless Brave.
const puppeteer = require('puppeteer-core');
const BASE = process.env.BASE || 'http://localhost:8085';
const OUT = process.argv[2];
const PASS = process.env.DEMO_PASS;
const ADMIN_PASS = process.env.ADMIN_PASS;

async function newSession(browser) {
  const ctx = await browser.createBrowserContext();
  const page = await ctx.newPage();
  await page.setViewport({ width: 1366, height: 860, deviceScaleFactor: 1 });
  return { ctx, page };
}
async function login(page, email, pass) {
  await page.goto(BASE + '/login', { waitUntil: 'networkidle0' });
  await page.type('input[name=email]', email);
  await page.type('input[name=password]', pass);
  await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), page.click('button[type=submit]')]);
}
async function shot(page, name, full = true) {
  await page.screenshot({ path: `${OUT}/${name}.png`, fullPage: full });
  console.log('saved', name);
}
async function go(page, path) { await page.goto(BASE + path, { waitUntil: 'networkidle0' }); }
async function clickText(page, selector, text) {
  const handles = await page.$$(selector);
  for (const h of handles) {
    const t = await page.evaluate(el => el.textContent, h);
    if (t.includes(text)) {
      await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), h.click()]);
      return;
    }
  }
  throw new Error(`no ${selector} with text ${text}`);
}

(async () => {
  const browser = await puppeteer.launch({
    executablePath: process.env.BROWSER || '/snap/bin/brave',
    headless: true,
    userDataDir: process.env.BROWSER_PROFILE || undefined,
    args: ['--no-first-run', '--lang=ru-RU'],
  });
  try {
    // Гость
    let { ctx, page } = await newSession(browser);
    await go(page, '/login'); await shot(page, '01-login', false);
    await go(page, '/register'); await shot(page, '02-register', false);
    await ctx.close();

    // Менеджер
    ({ ctx, page } = await newSession(browser));
    await login(page, 'manager@company.local', PASS);
    await shot(page, '03-manager-home');
    await go(page, '/manage/courses'); await shot(page, '04-courses');
    await clickText(page, 'a.strong', 'Информационная безопасность'); await shot(page, '05-course-published');
    await go(page, '/manage/courses');
    await clickText(page, 'a.strong', 'Охрана труда'); await shot(page, '06-course-draft');
    await clickText(page, 'a.btn', '+ Вопрос'); await shot(page, '07-question-editor');
    await go(page, '/manage/assignments/new'); await shot(page, '08-assign-form');
    await go(page, '/manage/assignments'); await shot(page, '09-assignments');
    await go(page, '/manage/reports'); await shot(page, '10-reports-courses');
    await go(page, '/manage/reports?tab=employees'); await shot(page, '11-reports-employees');
    await go(page, '/manage/assignments');
    // карточка назначения Анны Петровой по ИБ (не пройдено, есть попытки)
    const rows = await page.$$('table.table tbody tr');
    for (const r of rows) {
      const t = await page.evaluate(el => el.textContent, r);
      if (t.includes('Анна Петрова') && t.includes('Информационная')) {
        const a = await r.$('a.btn');
        await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), a.click()]);
        break;
      }
    }
    await page.evaluate(() => { const d = document.querySelector('details'); if (d) d.open = true; });
    await shot(page, '12-assignment-manager');
    await ctx.close();

    // Сотрудник с активным обучением
    ({ ctx, page } = await newSession(browser));
    await login(page, 'sidorov@company.local', PASS);
    await shot(page, '13-employee-home');
    await go(page, '/my'); await shot(page, '14-my-trainings');
    await clickText(page, 'a.card-link', 'Информационная безопасность'); await shot(page, '15-my-course');
    const courseUrl = page.url();
    await clickText(page, 'a.lesson-title', 'Фишинг'); await shot(page, '16-lesson');
    await page.goto(courseUrl, { waitUntil: 'networkidle0' });
    await clickText(page, 'a.btn', 'Пройти тест'); await shot(page, '17-test');
    await page.goto(courseUrl, { waitUntil: 'networkidle0' });
    const attemptLink = await page.$('a[href*="/attempts/"]');
    await Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), attemptLink.click()]);
    await shot(page, '18-attempt-result');
    await ctx.close();

    // Сотрудник, завершивший курс (отзыв, комментарий менеджера)
    ({ ctx, page } = await newSession(browser));
    await login(page, 'kuznetsova@company.local', PASS);
    await go(page, '/my');
    await clickText(page, 'a.card-link', 'Информационная безопасность'); await shot(page, '19-my-course-completed');
    await ctx.close();

    // Сотрудник с просрочкой
    ({ ctx, page } = await newSession(browser));
    await login(page, 'petrova@company.local', PASS);
    await shot(page, '20-employee-overdue-home');
    await go(page, '/my'); await shot(page, '21-my-trainings-overdue');
    await ctx.close();

    // Администратор
    ({ ctx, page } = await newSession(browser));
    await login(page, 'admin@company.local', ADMIN_PASS);
    await go(page, '/admin/users'); await shot(page, '22-admin-users');
    await ctx.close();
  } finally {
    await browser.close();
  }
})().catch(e => { console.error(e); process.exit(1); });
