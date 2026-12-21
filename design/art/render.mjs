// Renders design/art/svg/*.svg into the Android and iOS projects with headless Chromium (Playwright).
//   python3 design/art/make_art.py && node design/art/render.mjs
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '../..');
const svgDir = path.join(here, 'svg');
const res = path.join(root, 'android/app/src/main/res');
const xc = path.join(root, 'ios/Golux/Resources/Assets.xcassets');

const browser = await chromium.launch();
const page = await browser.newPage();

async function render(name, size, out, { type = 'png', transparent = false } = {}) {
  const svg = fs.readFileSync(path.join(svgDir, `${name}.svg`), 'utf8');
  await page.setViewportSize({ width: size, height: size });
  await page.setContent(
    `<html><body style="margin:0;background:${transparent ? 'transparent' : '#fff'}">` +
    svg.replace('<svg ', `<svg style="display:block;width:${size}px;height:${size}px" `) + '</body></html>');
  fs.mkdirSync(path.dirname(out), { recursive: true });
  const opts = { path: out, type, omitBackground: transparent };
  if (type === 'jpeg') opts.quality = 86;
  await page.screenshot(opts);
}

function imageset(name, files) {
  const dir = path.join(xc, `${name}.imageset`);
  const images = files.map(([file, scale]) => ({ idiom: 'universal', filename: file, scale }));
  fs.writeFileSync(path.join(dir, 'Contents.json'),
    JSON.stringify({ images, info: { author: 'xcode', version: 1 } }, null, 2) + '\n');
}

// Attraction illustrations: one 900px JPEG per platform (cropped by the UI).
const attractions = ['petronas', 'batu', 'genting', 'georgetown', 'skybridge', 'melaka', 'cameron'];
for (const a of attractions) {
  const name = `att_${a}`;
  await render(name, 900, path.join(res, 'drawable-nodpi', `${name}.jpg`), { type: 'jpeg' });
  await render(name, 900, path.join(xc, `${name}.imageset`, `${name}.jpg`), { type: 'jpeg' });
  imageset(name, [[`${name}.jpg`, '1x']]);
}

// Brand mark used on the welcome page (transparent corners).
await render('brand_mark', 216, path.join(xc, 'BrandMark.imageset', 'brand_mark@3x.png'), { transparent: true });
await render('brand_mark', 144, path.join(xc, 'BrandMark.imageset', 'brand_mark@2x.png'), { transparent: true });
imageset('BrandMark', [['brand_mark@2x.png', '2x'], ['brand_mark@3x.png', '3x']]);

// iOS app icon: single opaque 1024 image (Xcode 14+ single-size format).
await render('brand_icon', 1024, path.join(xc, 'AppIcon.appiconset', 'AppIcon-1024.png'));
fs.writeFileSync(path.join(xc, 'AppIcon.appiconset', 'Contents.json'), JSON.stringify({
  images: [{ filename: 'AppIcon-1024.png', idiom: 'universal', platform: 'ios', size: '1024x1024' }],
  info: { author: 'xcode', version: 1 },
}, null, 2) + '\n');

// Preview sheet for the PR / docs.
await render('brand_icon', 512, path.join(here, 'preview', 'brand_icon.png'));
for (const a of attractions) await render(`att_${a}`, 300, path.join(here, 'preview', `att_${a}.png`));

await browser.close();
console.log('rendered', attractions.length, 'illustrations + brand assets');
