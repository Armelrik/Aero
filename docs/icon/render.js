// Rend les 3 variantes 1024×1024 de l'icône dans l'asset catalog.
const { chromium } = require('playwright');
const path = require('path');
(async () => {
  const out = path.resolve(__dirname, '../../AeroFiles/Resources/Assets.xcassets/AppIcon.appiconset');
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1024, height: 1024 }, deviceScaleFactor: 1 });
  for (const [v, file] of [['light', 'AppIcon.png'], ['dark', 'AppIcon-dark.png'], ['tinted', 'AppIcon-tinted.png']]) {
    await page.goto('file://' + path.resolve(__dirname, 'icon.html') + '?v=' + v);
    await page.locator('#icon').screenshot({ path: path.join(out, file), omitBackground: v !== 'light' });
  }
  await browser.close();
})();
