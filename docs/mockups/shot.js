const { chromium } = require('playwright');
(async () => {
  const scale = Number(process.argv[2] || 1);
  const out = process.argv[3] || '.';
  const names = ['01-accueil','02-explorateur','03-explorateur-selection','04-double-panneau','05-categories','06-nettoyage','07-carte-du-stockage','08-vault-verrouille','09-vault-deverrouille'];
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 393, height: 852 }, deviceScaleFactor: scale });
  for (const n of names) {
    await page.goto('file://' + process.cwd() + '/' + n + '.html');
    await page.screenshot({ path: `${out}/${n}.png` });
  }
  await browser.close();
})();
