// The countries for the /paises/ page: /api/paises.json.
//
// GeoCountries writes paises.json into the live map's web folder every 5 minutes
// (https://mapa.geoanarchy.net/geocountries/paises.json). The page cannot read it there
// (another site), so the Worker fetches it and answers it from the website's own address.
//
// One key in KV, `paises`: { "checkedAt": <time>, "dados": <the last good file or null> }.
//   - Asked within 5 minutes of the last check: the stored copy, without asking the map.
//   - Later: the map is asked again. A good file replaces the stored one; when the map is
//     down or the file is bad, the last good copy stays (its "atualizado" shows its age).
//     Either way the check is written down, so a map that is down is asked again only
//     every 5 minutes, and KV gets at most one write per 5 minutes.
//   - Never a good file yet: an empty list, never an error page.
import { site } from '../src/config/site.ts';
import type { SnapshotStore } from './snapshots.ts';

export const PAISES_URL = `${site.map.url}geocountries/paises.json`;
export const PAISES_KEY = 'paises';
/** How long a check counts: GeoCountries writes the file every 5 minutes. */
export const PAISES_FRESH = 5 * 60_000;
/** A file bigger than this is not ours (a few hundred countries are well under 1 MB). */
const MAX_LENGTH = 2_000_000;

export interface PaisesFile {
  versao: number;
  atualizado: string | null;
  paises: unknown[];
}

/** What the page gets when there has never been a good file. */
export const EMPTY: PaisesFile = { versao: 1, atualizado: null, paises: [] };

interface Saved {
  checkedAt: number;
  dados: PaisesFile | null;
}

/** The file when it looks like paises.json (version 1, a list of countries with a slug and a name), else null. */
export function readPaises(text: string): PaisesFile | null {
  if (text.length > MAX_LENGTH) return null;
  let file: unknown;
  try {
    file = JSON.parse(text);
  } catch {
    return null;
  }
  const f = file as Partial<PaisesFile> | null;
  if (!f || f.versao !== 1 || typeof f.atualizado !== 'string' || !Array.isArray(f.paises)) return null;
  const good = f.paises.every((p) => {
    const pais = p as { slug?: unknown; nome?: unknown } | null;
    return typeof pais?.slug === 'string' && typeof pais.nome === 'string';
  });
  return good ? (f as PaisesFile) : null;
}

/** Asks the map for the file: the file when it is good, null when the map is down or the file is bad. */
async function fetchPaises(fetcher: typeof fetch): Promise<PaisesFile | null> {
  try {
    const answer = await fetcher(PAISES_URL, { signal: AbortSignal.timeout(5000), headers: { accept: 'application/json' } });
    return answer.ok ? readPaises(await answer.text()) : null;
  } catch {
    return null;
  }
}

/** Answers /api/paises.json, or returns null when the address is another one. */
export async function handlePaisesRequest(url: URL, store: SnapshotStore, fetcher: typeof fetch, now: number): Promise<Response | null> {
  if (url.pathname !== '/api/paises.json') return null;
  const saved = (await store.get(PAISES_KEY, 'json')) as Saved | null;
  let dados = saved?.dados ?? null;
  if (typeof saved?.checkedAt !== 'number' || now - saved.checkedAt >= PAISES_FRESH) {
    dados = (await fetchPaises(fetcher)) ?? dados;
    // A full KV (the free plan's writes for the day used up) must not break the page.
    await store.put(PAISES_KEY, JSON.stringify({ checkedAt: now, dados } satisfies Saved)).catch(() => {});
  }
  // A minute in the browser: the file itself changes at most every 5 minutes.
  return new Response(JSON.stringify(dados ?? EMPTY), {
    headers: { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'public, max-age=60' },
  });
}
