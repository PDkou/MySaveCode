// Captures this app's actual Play Store screenshots (real screens, not
// mockups) by driving index.html headlessly through preview mode's
// built-in demo() dataset, once per locale in LOCALES below. Re-run after
// data/copy changes to regenerate screenshots-<locale>/*.png.
const { chromium } = require('playwright');
const path = require('path');
const fs = require('fs');

const LOCALES = ['ko', 'ja'];

async function captureLocale(browser, locale) {
  const OUT = path.resolve(__dirname, locale === 'ko' ? 'screenshots' : `screenshots-${locale}`);
  fs.mkdirSync(OUT, { recursive: true });

  // 393x699 CSS viewport at ~2.75x device scale renders like a real phone (1080x1920 output),
  // matching the exact resolution the sibling app's store screenshots already used.
  const page = await browser.newPage({ viewport: { width: 393, height: 699 }, deviceScaleFactor: 2.748 });

  const url = 'file://' + path.resolve(__dirname, '../app/src/main/assets/index.html') + '?onboarding=0&preview=1';
  await page.goto(url);
  await page.waitForTimeout(300);

  // Force the UI language -- index.html defaults to navigator.language,
  // which this headless browser always reports as 'en-US' regardless of
  // the OS locale, so it has to be set explicitly via the same in-app
  // mechanism cycleLang() uses (state.settings.language) rather than via
  // browser locale emulation.
  await page.evaluate((lang) => { state.settings.language = lang; render(); }, locale);
  await page.waitForTimeout(100);

  // Director feedback: don't feature HIDDEN-rarity cases in store
  // screenshots (they're meant to stay a surprise for real players, not
  // be spoiled in marketing material). demo()'s cards[0] is a HIDDEN case
  // by default, which cases()/archive() would otherwise show as the home
  // tab's featured card and as a "discovered" archive entry -- drop it
  // from both state.data (home/detail) and state.history.discoveries
  // (archive's own found-tracking, populated separately by
  // persistSnapshotForPreview() at load time).
  await page.evaluate(() => {
    state.data.report.cards = state.data.report.cards.filter(c => c.rarity !== 'HIDDEN');
    state.data.report.hiddenCount = 0;
    state.data.report.totalIncidents = state.data.report.cards.length;
    if (state.data.archive) {
      state.data.archive.items = state.data.archive.items.map(it => it.hidden ? { ...it, found: false } : it);
      state.data.archive.discoveredCount = state.data.archive.items.filter(it => it.found).length;
    }
    for (const type of Object.keys(state.history.discoveries)) {
      if (type.startsWith('HIDDEN')) delete state.history.discoveries[type];
    }
    render();
  });

  // 1. Hero shot: force the LEGENDARY card into the daily reveal screen
  // (demo()'s cards[0] is HIDDEN by default -- LEGENDARY is the more
  // striking first impression for the store listing).
  await page.evaluate(() => {
    const legendary = state.data.report.cards.find(c => c.rarity === 'LEGENDARY');
    state.revealItem = { ...legendary, startTime: Date.now() - 1000, endTime: Date.now() };
    render();
  });
  await page.waitForTimeout(1400); // let the entrance animation settle
  await page.screenshot({ path: path.join(OUT, '01_reveal_legendary.png') });

  // 2. Home ("cases") tab: today's incident cards list.
  await page.evaluate(() => { dismissReveal(); setTab('cases'); });
  await page.waitForTimeout(200);
  await page.screenshot({ path: path.join(OUT, '02_home_cases.png') });

  // 3. Records tab: today's usage summary/stats.
  await page.evaluate(() => setTab('records'));
  await page.waitForTimeout(200);
  await page.screenshot({ path: path.join(OUT, '03_records.png') });

  // 4. Archive tab: discovery collection progress.
  await page.evaluate(() => setTab('archive'));
  await page.waitForTimeout(200);
  await page.screenshot({ path: path.join(OUT, '04_archive.png') });

  // 5. Incident detail page: open the LEGENDARY card's detail.
  await page.evaluate(() => {
    setTab('cases');
    const card = state.data.report.cards.find(c => c.rarity === 'LEGENDARY');
    if (card) { state.detailItem = card; render(); }
  });
  await page.waitForTimeout(400);
  await page.screenshot({ path: path.join(OUT, '05_detail_legendary.png') });

  // 6. Christmas SPECIAL card detail -- unlike HIDDEN above, director
  // wants this one shown in store marketing (it's a time-limited
  // Dec 24-25 seasonal card, not a permanent surprise-collectible like
  // HIDDEN, so spoiling it works as a marketing hook instead of ruining
  // a real discovery). demo() never produces this card itself (it's
  // calendar-gated, not in the fixed sample data), so it's injected
  // directly the same way the in-app debug-only debugPreviewChristmas()
  // does.
  await page.evaluate(() => {
    setTab('cases');
    state.detailItem = { type: 'CHRISTMAS_SPECIAL', rarity: 'SPECIAL', metrics: {} };
    render();
  });
  await page.waitForTimeout(400);
  await page.screenshot({ path: path.join(OUT, '06_detail_special.png') });

  await page.close();
}

(async () => {
  const browser = await chromium.launch({ executablePath: '/opt/pw-browsers/chromium', args: ['--use-gl=swiftshader'] });
  for (const locale of LOCALES) await captureLocale(browser, locale);
  await browser.close();
  console.log('done');
})();
