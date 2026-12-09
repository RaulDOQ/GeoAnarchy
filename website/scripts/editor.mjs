// Builds the update editor (src/editor/) into one HTML file that opens from disk with a double click and works
// with no internet: its script, styles and the site's fonts are all inside. `npm run editor` writes
// dist-editor/Editor de atualizações.html; `npm run editor -- <file>` writes it there instead.
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { build } from 'vite';

const raiz = fileURLToPath(new URL('..', import.meta.url));
const destino = resolve(process.argv[2] ?? `${raiz}dist-editor/Editor de atualizações.html`);

const [saida] = [await build({
  configFile: false,
  root: raiz,
  publicDir: false,
  logLevel: 'warn',
  build: {
    write: false,
    minify: true,
    // Fonts and every other file the styles use go inside, as data.
    assetsInlineLimit: () => true,
    lib: { entry: 'src/editor/editor.ts', formats: ['iife'], name: 'editor', fileName: () => 'editor.js' },
  },
})].flat();

const arquivos = saida.output;
const js = arquivos.filter((a) => a.type === 'chunk').map((a) => a.code).join('\n');
const css = arquivos.filter((a) => a.type === 'asset' && a.fileName.endsWith('.css')).map((a) => String(a.source)).join('\n');
if (!js || !css) throw new Error('editor: faltou o script ou o estilo na saída do Vite');

const html = readFileSync(`${raiz}src/editor/editor.html`, 'utf8')
  .replace('/*CSS*/', () => css)
  .replace('<!--JS-->', () => `<script>${js.replace(/<\/(script)/gi, '<\\/$1')}</script>`);
mkdirSync(dirname(destino), { recursive: true });
writeFileSync(destino, html);
console.log(`editor: ${destino} (${Math.round(html.length / 1024)} KB)`);
