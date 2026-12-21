// Makes the photo files the shop serves, from one master per product in photo-masters/.
// Each master is 1200 x 1500 pixels. The shop shows two views of it: all of it, and a close-up.
/* oxlint-disable eslint/no-await-in-loop -- one photo at a time: a master needs about 7 MB when open. */
import { mkdir, readdir, stat, writeFile } from 'node:fs/promises';
import path from 'node:path';

import sharp from 'sharp';

const MASTERS = 'photo-masters';
const OUT = 'public/photos';
const WIDTHS = [320, 640, 800, 960];
/** Below the budget of 120 KB in plan section 8, with room for the test to measure the answer. */
const MAX_BYTES = 110 * 1024;
/** Lower quality first. A light blur, which removes fine noise such as snow in trees, comes last. */
const TRIES = [
  // 64 looks the same as 72 on our photos, zoomed in, and is about 10% smaller.
  { quality: 64, blur: 0 },
  { quality: 52, blur: 0 },
  { quality: 42, blur: 0 },
  { quality: 52, blur: 0.8 },
  { quality: 42, blur: 0.8 },
];
/** How much of the master each view shows, around its middle. */
const VIEWS = { main: 1, detail: 0.7 };

async function changedAt(file) {
  return (await stat(file).catch(() => undefined))?.mtimeMs ?? 0;
}

/** Writes the first try that fits the budget. False when none does. */
async function writeWithin(image, file) {
  for (const { quality, blur } of TRIES) {
    const step = blur > 0 ? image.clone().blur(blur) : image.clone();
    const bytes = await step.webp({ quality }).toBuffer();
    if (bytes.length <= MAX_BYTES) {
      await writeFile(file, bytes);
      return true;
    }
  }
  return false;
}

await mkdir(OUT, { recursive: true });
const masters = (await readdir(MASTERS)).filter((name) => name.endsWith('.webp'));
const tooBig = [];
let made = 0;

for (const name of masters) {
  const master = path.join(MASTERS, name);
  const masterChanged = await changedAt(master);
  const { width, height } = await sharp(master).metadata();

  for (const [view, share] of Object.entries(VIEWS)) {
    const crop = { width: Math.round(width * share), height: Math.round(height * share) };
    const left = Math.round((width - crop.width) / 2);
    const top = Math.round((height - crop.height) / 2);

    for (const size of WIDTHS) {
      const file = path.join(
        OUT,
        `${name.replace('.webp', '').toLowerCase()}-${view}-${size}.webp`,
      );
      if ((await changedAt(file)) > masterChanged) continue;
      const image = sharp(master)
        .extract({ ...crop, left, top })
        .resize(size, Math.round(size * 1.25));
      if (await writeWithin(image, file)) made += 1;
      else tooBig.push(file);
    }
  }
}

process.stdout.write(`photos: ${masters.length} masters, ${made} files made\n`);
if (tooBig.length > 0) {
  // A photo that cannot fit stops the build. Choose a calmer one instead of a blurrier one.
  throw new Error(`Over ${MAX_BYTES / 1024} KB even at the lowest quality:\n${tooBig.join('\n')}`);
}
