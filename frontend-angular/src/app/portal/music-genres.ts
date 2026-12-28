export const MUSIC_GENRES = [
  { key: 'rap', label: 'Rap marocain', description: 'Rap, hip-hop & trap' },
  { key: 'chaabi', label: 'Chaâbi', description: 'Rythmes populaires' },
  { key: 'gnaoua', label: 'Gnaoua', description: 'Tradition & fusion' },
  { key: 'pop', label: 'Pop marocaine', description: 'Les sons d’aujourd’hui' },
  { key: 'rai', label: 'Raï', description: 'Les rythmes du Maghreb' },
] as const;

export type GenreKey = typeof MUSIC_GENRES[number]['key'] | 'other';

export function normalizeMusic(value: unknown): string {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase().trim();
}

// Until the backend exposes a genre field, classify only explicit genre words.
export function identifyGenre(name: unknown, description: unknown): GenreKey {
  const text = normalizeMusic(name) + ' ' + normalizeMusic(description);
  if (/\b(rai)\b/.test(text)) return 'rai';
  if (/\b(gnawa|gnaoua|gnaouas|gnawas)\b/.test(text)) return 'gnaoua';
  if (/\b(chaabi|cha3bi|chabi|shaabi|aita|ayta)\b/.test(text)) return 'chaabi';
  if (/\b(rap|hip[\s-]?hop|trap)\b/.test(text)) return 'rap';
  if (/\b(pop|populaire moderne|electropop)\b/.test(text)) return 'pop';
  return 'other';
}
