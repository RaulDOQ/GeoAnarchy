// The server's numbers that the site repeats (prices, limits, times, VIP counts): each one lives once, in
// src/data/fatos.json, with where it comes from. A wiki article writes the key, {{pais.fundar}}, and the build
// writes the number, "₲ 2.000" (the Markdown plugin in astro.config.mjs, and the titles and summaries in
// src/content.config.ts). pt.ts and the components call fato() directly. See WIKI.md.
import dados from '../data/fatos.json' with { type: 'json' };

export type Formato = 'geos' | 'pct' | 'numero' | 'texto';

export interface Fato {
  valor: number | string;
  /** How it is written: geos "₲ 2.000" (0 is "grátis"), pct "20%", numero "2.000" (the default), texto as is. */
  formato?: Formato;
  /** Where the value comes from: a plugin's file and key (WIKI.md, "Writing facts"). */
  fonte: { plugin: string; arquivo?: string; chave?: string; vezes?: number; contar?: string; soma?: boolean; nota?: string };
  /** A difference on purpose: the server has this value, the wiki says `valor`, and the checks show it as expected. */
  esperado?: { servidor?: number | string; repo?: number | string; motivo: string };
  nota?: string;
}

export const fatos: Record<string, Fato> = dados as Record<string, Fato>;

const numero = (value: number) => value.toLocaleString('pt-BR', { maximumFractionDigits: 3 });

/** A fact as the site writes it: fato('pais.fundar') is "₲ 2.000"; fato('pais.manutencao', 30) is "₲ 600". */
export function fato(chave: string, vezes = 1, formato?: Formato): string {
  const f = fatos[chave];
  if (!f) throw new Error(`Fato desconhecido: ${chave} (as chaves estão em src/data/fatos.json)`);
  const como = formato ?? f.formato ?? 'numero';
  if (typeof f.valor === 'string') {
    if (vezes !== 1) throw new Error(`O fato ${chave} é um texto e não pode ser multiplicado`);
    return f.valor;
  }
  const valor = Math.round(f.valor * vezes * 1e6) / 1e6;
  if (como === 'geos') return valor === 0 ? 'grátis' : `₲ ${numero(valor)}`;
  if (como === 'pct') return `${numero(valor)}%`;
  return numero(valor);
}

// {{chave}}, {{chave * 30}}, {{chave * 300 * 0.7}}, and a format of its own: {{chave:numero}}.
const marca = /\{\{\s*([A-Za-z0-9.]+)\s*(?::\s*(geos|pct|numero|texto)\s*)?((?:\*\s*[0-9]+(?:\.[0-9]+)?\s*)*)\}\}/g;

/** Writes every {{key}} of a text as its number. An unknown key, or a {{ left over, stops the build. */
export function preencher(texto: string, onde = ''): string {
  if (!texto.includes('{{')) return texto;
  const pronto = texto.replace(marca, (_, chave: string, formato: Formato | undefined, conta: string) => {
    const vezes = (conta.match(/[0-9.]+/g) ?? []).reduce((total, n) => total * Number(n), 1);
    try {
      return fato(chave, vezes, formato);
    } catch (erro) {
      throw new Error(`${(erro as Error).message}${onde ? ` em ${onde}` : ''}`);
    }
  });
  const sobra = pronto.match(/\{\{[^}]*\}?\}?/);
  if (sobra) throw new Error(`Marca de fato mal escrita: ${sobra[0]}${onde ? ` em ${onde}` : ''} (o certo é {{chave}} ou {{chave * número}})`);
  return pronto;
}
