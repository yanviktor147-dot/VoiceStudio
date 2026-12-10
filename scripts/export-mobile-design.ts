/** Voice traits come from Electron, just like mobile theme and language data. */
import { CATEGORIES, CHINESE_DIALECT_IDS } from '../electron/src/shared/utils/constants.js';
const output = new URL('../mobile/contract/design.json', import.meta.url);

/**
 * Every category the desktop Design tab offers. The phone used to ship only the
 * first four, so a description like "british storyteller" had nowhere to land:
 * the mapper recognized the accent but no picker could show it.
 *
 * Chinese dialect tokens are model vocabulary (they stay untranslated in the
 * token) and the UI reads a `clone.dialect_<id>` label instead, exactly as the
 * desktop picker does.
 */
const CATEGORY_IDS = ['Gender', 'Age', 'Pitch', 'Style', 'EnglishAccent', 'ChineseDialect'];

const labelFor = (categoryId: string, token: string) =>
  token === 'Auto'
    ? 'clone.opt_Auto'
    : categoryId === 'ChineseDialect'
      ? `clone.dialect_${CHINESE_DIALECT_IDS[token]}`
      : `clone.opt_${token.replaceAll(' ', '_').replaceAll('-', '_')}`;

const data = {
  categories: CATEGORY_IDS.map((id) => ({
    id, label: `clone.cat_${id}`,
    options: CATEGORIES[id].map((token: string) => ({
      token: token === 'Auto' ? '' : token,
      label: labelFor(id, token),
    })),
  })),
};
const rendered = JSON.stringify(data, null, 2) + '\n';
if (process.argv.includes('--check')) {
  if (await Bun.file(output).text() !== rendered) throw new Error('Run bun scripts/export-mobile-design.ts');
} else { await Bun.write(output, rendered); }