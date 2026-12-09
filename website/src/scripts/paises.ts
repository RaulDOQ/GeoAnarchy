// The /paises/ page's formatting: money, dates, "há 5 minutos" and the colours of a
// country's name. The data is paises.json, as GeoCountries writes it (the spec lives in
// HQ: redesign/later-batch2-2026-12-09/paises-json.md); the Worker serves it at
// /api/paises.json (worker/paises.ts). Tested by paises.test.ts.

export interface Guerra {
  contra: string;
  contraSlug: string;
  lado: 'ataque' | 'defesa';
  desde: string;
}

export interface Pais {
  id: string;
  slug: string;
  nome: string;
  cores: string[];
  cor: string;
  nivel: number;
  nivelNome: string;
  governo: string;
  lider: { titulo: string; nome: string } | null;
  membros: number;
  online: number;
  chunks: number;
  fundado: string;
  lema: string | null;
  capital: { nome: string | null; x: number; z: number } | null;
  pibSemana: number;
  impostoVenda: number;
  alianca: string | null;
  guerras: Guerra[];
  leis: boolean;
}

export interface Paises {
  versao: number;
  /** null when the Worker never had a good file. */
  atualizado: string | null;
  paises: Pais[];
}

const numero = (value: number, casas = 0) => value.toLocaleString('pt-BR', { minimumFractionDigits: casas, maximumFractionDigits: casas });

/** Cents as Geos: 1234567 is "₲ 12.345,67", 200000 is "₲ 2.000". */
export function geos(centavos: number): string {
  return `₲ ${numero(centavos / 100, centavos % 100 === 0 ? 0 : 2)}`;
}

/** "1 membro", "14 membros". */
export function quantos(n: number, [um, varios]: readonly [string, string]): string {
  return `${numero(n)} ${n === 1 ? um : varios}`;
}

/** A São Paulo date as the file writes it, "2026-12-03", as "03/12/2026". */
export function data(dia: string): string {
  const partes = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dia);
  return partes ? `${partes[3]}/${partes[2]}/${partes[1]}` : dia;
}

/** How long ago the file was written: "agora há pouco", "há 1 minuto", "há 12 minutos", "há 2 horas", "há 3 dias". */
export function haQuanto(atualizado: string, agora: number): string {
  const minutos = Math.floor((agora - Date.parse(atualizado)) / 60_000);
  if (!(minutos >= 1)) return 'agora há pouco';
  if (minutos < 60) return minutos === 1 ? 'há 1 minuto' : `há ${minutos} minutos`;
  const horas = Math.floor(minutos / 60);
  if (horas < 24) return horas === 1 ? 'há 1 hora' : `há ${horas} horas`;
  const dias = Math.floor(horas / 24);
  return dias === 1 ? 'há 1 dia' : `há ${dias} dias`;
}

const HEX = /^#[0-9a-f]{6}$/i;
/** The lightest card on the page (--grad-surface's top): names must read on it. */
const FUNDO = '#2a2d33';

function luz(hex: string): number {
  const canal = (i: number) => {
    const c = parseInt(hex.slice(i, i + 2), 16) / 255;
    return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * canal(1) + 0.7152 * canal(3) + 0.0722 * canal(5);
}
const contraste = (a: string, b: string) => {
  const [claro, escuro] = [luz(a), luz(b)].sort((x, y) => y - x);
  return (claro + 0.05) / (escuro + 0.05);
};

/**
 * A colour that reads on the page's dark cards: the colour itself when it does, else the
 * same colour mixed with white, a tenth at a time, until it does (contrast 3:1, enough
 * for large bold text such as the names). A dark blue name stays blue, only lighter; a
 * plain red stays red. Anything that is not #RRGGBB is null.
 */
export function legivel(cor: string): string | null {
  if (!HEX.test(cor)) return null;
  const rgb = [1, 3, 5].map((i) => parseInt(cor.slice(i, i + 2), 16));
  for (let branco = 0; branco <= 10; branco++) {
    const mistura = `#${rgb.map((c) => Math.round(c + ((255 - c) * branco) / 10).toString(16).padStart(2, '0')).join('')}`;
    if (contraste(mistura, FUNDO) >= 3) return branco === 0 ? cor.toUpperCase() : mistura.toUpperCase();
  }
  return '#FFFFFF';
}

/**
 * The CSS for a country's name in its own colours, each made readable: one colour as
 * `--ink`, a gradient's stops as `--paint` (the page clips it to the text). Empty when no
 * colour is usable, so the name stays in the page's text colour.
 */
export function pintura(cores: readonly string[]): string {
  const boas = cores.map(legivel).filter((cor): cor is string => cor !== null);
  if (boas.length === 0) return '';
  return boas.length === 1 ? `--ink: ${boas[0]}` : `--paint: linear-gradient(90deg, ${boas.join(', ')}); --ink: ${boas[0]}`;
}
