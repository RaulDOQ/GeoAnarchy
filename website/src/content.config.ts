// The GeoWiki's articles are Markdown files: src/content/wiki/<wiki>/<section>/<article>.md.
// <wiki> is "jogador" (players) or "pais" (country founders). src/config/wiki.ts turns
// them into addresses and the side menu.
import { defineCollection } from 'astro:content';
import { glob } from 'astro/loaders';
import { z } from 'astro/zod';
import { preencher } from './scripts/fatos';
import { DATA, VERSAO } from './scripts/atualizacoes';

const wiki = defineCollection({
  loader: glob({ pattern: '**/*.md', base: './src/content/wiki' }),
  schema: z.object({
    /** The article's name, shown as its heading and in the side menu. A {{fact}} key is written as its number (src/data/fatos.json). */
    title: z.string().transform((text) => preencher(text, 'title')),
    /** One or two sentences under the heading; also the page's description. */
    summary: z.string().transform((text) => preencher(text, 'summary')),
    /** Position inside its section, lowest first. */
    order: z.number(),
  }),
});

// The updates (/atualizacoes/): src/content/atualizacoes/<versao>/index.md with its pictures beside it, as the
// update editor exports them (src/editor/). The text is laid out by src/scripts/atualizacoes.ts, not by Astro.
const atualizacoes = defineCollection({
  loader: glob({ pattern: '*/index.md', base: './src/content/atualizacoes', generateId: ({ entry }) => entry.split('/')[0] }),
  schema: z.object({
    /** "0.5.3", the folder's name. */
    versao: z.string().regex(VERSAO),
    /** "Barcos": the title is then "GeoAnarchy 0.5.3 - Barcos". */
    nome: z.string().trim().optional().transform((nome) => nome || undefined),
    /** YYYY-MM-DD (YAML reads an unquoted date as a date). */
    data: z.preprocess((data) => (data instanceof Date ? data.toISOString().slice(0, 10) : data), z.string().regex(DATA)),
  }),
});

export const collections = { wiki, atualizacoes };
