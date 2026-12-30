// Сквозной сценарий в headless Brave против запущенного приложения.
const puppeteer = require('puppeteer-core');
const BASE = process.env.BASE || 'http://localhost:8085';
const OUT = process.argv[2];
const PASS = process.env.DEMO_PASS;
const EMAIL = `new.employee.${Date.now()}@company.local`;
const NEW_PASS = 'Newbie2026';
const NAME = 'Новый Сотрудник ' + String(Date.now()).slice(-4);
const COURSE = 'Онбординг: знакомство с компанией';

const nav = (page, p) => Promise.all([page.waitForNavigation({ waitUntil: 'networkidle0' }), p]);
async function session(browser) {
  const ctx = await browser.createBrowserContext();
  const page = await ctx.newPage();
  await page.setViewport({ width: 1366, height: 860 });
  page.on('dialog', d => d.accept());
  return { ctx, page };
}
async function login(page, email, pass) {
  await page.goto(BASE + '/login', { waitUntil: 'networkidle0' });
  await page.type('input[name=email]', email);
  await page.type('input[name=password]', pass);
  await nav(page, page.click('button[type=submit]'));
  if (page.url().includes('/login')) throw new Error('login failed for ' + email);
}
async function flash(page) {
  return page.$eval('.alert-success, .alert-error', el => el.textContent.trim()).catch(() => '');
}
function check(cond, msg) { if (!cond) throw new Error('FAILED: ' + msg); console.log('ok -', msg); }

(async () => {
  const browser = await puppeteer.launch({ executablePath: process.env.BROWSER || '/snap/bin/brave', headless: true,
    userDataDir: process.env.BROWSER_PROFILE || undefined, args: ['--no-first-run'] });
  try {
    // 1. Регистрация
    let { ctx, page } = await session(browser);
    await page.goto(BASE + '/register', { waitUntil: 'networkidle0' });
    await page.type('#fullName', NAME);
    await page.type('#email', EMAIL);
    await page.type('#department', 'Маркетинг');
    await page.type('#position', 'Маркетолог');
    await page.type('#password', NEW_PASS);
    await page.type('#confirmPassword', NEW_PASS);
    await nav(page, page.click('button[type=submit]'));
    check(page.url().endsWith('/login') && (await flash(page)).includes('Регистрация прошла успешно'), 'регистрация сотрудника');
    await login(page, EMAIL, NEW_PASS);
    check((await page.content()).includes(NAME), 'вход новым сотрудником');
    const forbidden = await page.goto(BASE + '/manage/courses');
    check(forbidden.status() === 403, 'сотруднику запрещён раздел менеджера (403)');
    await ctx.close();

    // 2. Менеджер назначает курс новому сотруднику и запоминает правильные ответы
    ({ ctx, page } = await session(browser));
    await login(page, 'manager@company.local', PASS);
    await page.goto(BASE + '/manage/courses', { waitUntil: 'networkidle0' });
    const courseHref = await page.$$eval('a.strong', (as, t) => as.find(a => a.textContent.includes(t)).getAttribute('href'), COURSE);
    await page.goto(BASE + courseHref, { waitUntil: 'networkidle0' });
    const correct = await page.$$eval('.option.correct span:last-child', els => els.map(e => e.textContent.trim()));
    check(correct.length > 0, `правильные ответы видны менеджеру (${correct.length})`);
    await page.goto(BASE + '/manage/assignments/new', { waitUntil: 'networkidle0' });
    await page.select('#courseId', await page.$$eval('#courseId option', (os, t) => os.find(o => o.textContent.includes(t)).value, COURSE));
    await page.$$eval('#employee-table tbody tr', (rows, n) => {
      rows.find(r => r.textContent.includes(n)).querySelector('input[type=checkbox]').click();
    }, NAME);
    await nav(page, page.click('form button[type=submit].btn-primary'));
    check((await flash(page)).includes('Создано назначений: 1'), 'назначение курса');
    await ctx.close();

    // 3. Сотрудник проходит уроки и тест
    ({ ctx, page } = await session(browser));
    await login(page, EMAIL, NEW_PASS);
    await page.goto(BASE + '/my', { waitUntil: 'networkidle0' });
    await nav(page, page.click('a.card-link'));
    const courseUrl = page.url();
    check((await page.content()).includes('В процессе'), 'статус «В процессе» после открытия курса');
    check(!(await page.$('a[href$="/test"]')), 'тест закрыт до изучения уроков');
    await nav(page, page.click('a.lesson-title'));
    while (await page.$('form button.btn-success')) {
      await nav(page, page.click('form button.btn-success'));
    }
    await page.goto(courseUrl, { waitUntil: 'networkidle0' });
    await nav(page, page.click('a[href$="/test"]'));
    const html = await page.content();
    check(!html.includes('correct'), 'страница теста не содержит признаков правильных ответов');
    await page.$$eval('label.option', (labels, correct) => {
      labels.forEach(l => { if (correct.includes(l.textContent.trim())) l.querySelector('input').click(); });
    }, correct);
    await nav(page, page.click('form button[type=submit].btn-primary'));
    const resultText = await page.$eval('h1', h => h.textContent);
    check(resultText.includes('Тест пройден'), 'тест пройден, результат: ' + await page.$eval('.score-circle', e => e.textContent));
    await page.screenshot({ path: `${OUT}/23-e2e-passed.png`, fullPage: false });
    await page.goto(courseUrl, { waitUntil: 'networkidle0' });
    await page.click('input[name=rating][value="5"]');
    await page.type('textarea[name=comment]', 'Отличный вводный курс!');
    await nav(page, page.click('.rating-input ~ div button, form[action$="/feedback"] button'));
    check((await flash(page)).includes('Спасибо за отзыв'), 'отзыв о курсе');
    await page.screenshot({ path: `${OUT}/24-e2e-feedback.png`, fullPage: true });
    await ctx.close();

    // 4. Менеджер видит результат в отчёте
    ({ ctx, page } = await session(browser));
    await login(page, 'manager@company.local', PASS);
    await page.goto(BASE + '/manage/reports?tab=employees', { waitUntil: 'networkidle0' });
    const row = await page.$$eval('table tbody tr', (rows, n) => rows.map(r => r.textContent.replace(/\s+/g, ' ')).find(t => t.includes(n)), NAME);
    check(row && row.includes('100%'), 'сотрудник в отчёте со средним баллом 100%: ' + row.trim());
    await ctx.close();
    console.log('E2E OK');
  } finally {
    await browser.close();
  }
})().catch(e => { console.error(e.stack); process.exit(1); });
