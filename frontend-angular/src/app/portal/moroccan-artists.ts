import type { GenreKey } from './music-genres';
import { normalizeMusic } from './music-genres';

export interface Artist {
  id: string; name: string; genre: GenreKey; label: string; aliases: string[];
  image?: string; position?: string; author?: string; source?: string;
  license?: string; licenseUrl?: string; photoProvided?: boolean;
}

const commons = (file: string) => 'https://commons.wikimedia.org/wiki/File:' + encodeURIComponent(file.replaceAll(' ', '_'));
const cc = (kind: string, version: string) => 'https://creativecommons.org/licenses/' + kind + '/' + version + '/';
const img = (file: string) => '/images/artists/' + file;

export const ARTISTS: Artist[] = [
  {id:'toto', name:'ElGrandeToto', genre:'rap', label:'Rap marocain', aliases:['elgrandetoto','el grande toto','toto'], image:img('toto.png'), position:'50% 20%', author:'toto (Wikimedia Commons)',source:commons('ElGrandeToto2-683x1024.jpg'),license:'CC BY-SA 4.0',licenseUrl:cc('by-sa','4.0')},
  {id:'manal', name:'Manal', genre:'pop', label:'Pop marocaine', aliases:['manal','manal benchlikha'], image:img('manal-live.webp'), position:'50% 54%', photoProvided:true},
  {id:'hajib', name:'Hajib', genre:'chaabi', label:'Chaâbi', aliases:['hajib','hajjb','حجيب'], image:img('hajib-live.webp'), position:'50% 25%',photoProvided:true},
  {id:'stormy',name:'Stormy',genre:'rap',label:'Rap marocain',aliases:['stormy'],image:img('stormy.webp'),position:'50% 18%',photoProvided:true},
  {id:'hamid',name:'Hamid El Kasri',genre:'gnaoua',label:'Gnaoua',aliases:['hamid el kasri','hamid elkasri','hamid kasri'],image:img('hamid.jpg'),position:'50% 40%',author:'Michael Coghlan',source:commons('Hamid el Kasri.jpg'),license:'CC BY-SA 2.0',licenseUrl:cc('by-sa','2.0')},
  {id:'asma',name:'Asma Lmnawar',genre:'pop',label:'Pop marocaine',aliases:['asma lmnawar','asma lamnawar','asmae lmanawar','asmae lamnouer'],image:img('asma.jpg'),position:'50% 25%',author:'Lolipo897',source:commons('Asmae lmanawar Studio Shot 2025.jp.png'),license:'CC0 1.0',licenseUrl:'https://creativecommons.org/publicdomain/zero/1.0/'},
  {id:'stati',name:'Abdelaziz Stati',genre:'chaabi',label:'Chaâbi',aliases:['abdelaziz stati','stati'],image:img('stati.jpg'),position:'50% 40%',author:'Nomadz',source:commons('Stati-Fest Dakhla 2009.JPG'),license:'CC BY-SA 3.0',licenseUrl:cc('by-sa','3.0')},
  {id:'asma-hamzaoui',name:'Asma Hamzaoui',genre:'gnaoua',label:'Gnaoua',aliases:['asma hamzaoui','asma el hamzaoui'],image:img('asma-hamzaoui.jpg'),position:'50% 45%',author:'Anass Sedrati',source:commons('Asma Hamzaoui - Stockholm.jpg'),license:'CC BY-SA 4.0',licenseUrl:cc('by-sa','4.0')},
  {id:'muslim',name:'Muslim',genre:'rap',label:'Rap marocain',aliases:['muslim'],image:img('muslim.png'),position:'50% 25%',author:'MRE24 Archive',source:commons('Muslim rap.jpg'),license:'CC BY-SA 4.0',licenseUrl:cc('by-sa','4.0')},
  {id:'nacim',name:'Nacim Haddad',genre:'chaabi',label:'Aïta / Chaâbi',aliases:['nacim haddad','nacim hadad','nassim haddad','nassim hadad','nasim haddad','نسيم حداد'],image:img('nacim-haddad.jpg'),position:'50% 35%',author:'Photographe non indiqué (Belpresse)',source:'https://www.belpresse.com/stars/569352.html',license:'Droits de réutilisation à vérifier'},
  {id:'el-besta',name:'El Besta',genre:'rai',label:'Raï maghrébin',aliases:['el besta','elbesta','l besta','lbesta','besta','البسطة'],image:img('el-besta.jpg'),position:'50% 42%',author:'© Chater Laid',source:'https://www.grandpalais.fr/fr/programme/acid-arab-el-besta-aita-mon-amour-soiree-mediterranee-after-nef',license:'Droits de réutilisation à vérifier'},
];

const artistWords = (value: unknown): string => normalizeMusic(value).replace(/[^\p{L}\p{N}]+/gu,' ').trim();

export function findArtist(name: unknown): Artist | undefined {
  const words = ' ' + artistWords(name) + ' ';
  return ARTISTS.find(a => a.aliases.some(alias => words.includes(' ' + artistWords(alias) + ' ')));
}

export function matchesArtistQuery(artist: Artist | undefined, query: string): boolean {
  const q = artistWords(query);
  return !!artist && !!q && [artist.name, ...artist.aliases].some(name => artistWords(name).includes(q));
}

export function genreArtist(genre: GenreKey): Artist | undefined {
  return ARTISTS.find(a => a.genre === genre && !!a.image);
}

export const DEMO_MARKER = 'Événement fictif de démonstration TicketFlow.';
export function isDemo(description: unknown): boolean {
  return String(description ?? '').includes(DEMO_MARKER);
}

export interface DemoConcert {
  name: string; description: string; location: string; eventDate: string;
  price: number; totalTickets: number;
}

// Stable names prevent duplicates on subsequent imports; dates are relative to the import date.
const programs: { id: string; title: string; city: string; price: number; tickets: number; pitch: string }[] = [
  {id:'toto',title:'Soirée rap',city:'Casablanca',price:250,tickets:700,pitch:'Un rendez-vous dédié au rap marocain.'},
  {id:'manal',title:'Pop en scène',city:'Rabat',price:200,tickets:450,pitch:'Une soirée pop contemporaine.'},
  {id:'hajib',title:'Nuit chaâbi',city:'Marrakech',price:150,tickets:400,pitch:'Une soirée dédiée aux rythmes populaires marocains.'},
  {id:'stormy',title:'Rap live',city:'Tanger',price:180,tickets:500,pitch:'Un rendez-vous hip-hop pour les amateurs de rap.'},
  {id:'hamid',title:'Soirée gnaoua',city:'Essaouira',price:160,tickets:350,pitch:'Une découverte des rythmes gnaoua.'},
  {id:'asma',title:'Voix du Maroc',city:'Casablanca',price:220,tickets:600,pitch:'Un programme de chanson et de pop marocaine.'},
  {id:'stati',title:'Rythmes chaâbi',city:'Agadir',price:130,tickets:400,pitch:'Une soirée autour du chaâbi marocain.'},
  {id:'asma-hamzaoui',title:'Guembri & gnaoua',city:'Fès',price:120,tickets:300,pitch:'Une rencontre musicale dédiée à la tradition gnaoua.'},
  {id:'muslim',title:'Rap du Nord',city:'Tétouan',price:170,tickets:450,pitch:'Une soirée autour du rap marocain.'},
  {id:'nacim',title:'Nuit de l’Aïta',city:'Casablanca',price:180,tickets:500,pitch:'Une soirée dédiée à l’art de l’aïta et aux musiques populaires marocaines.'},
  {id:'el-besta',title:'Raï en scène',city:'Oujda',price:200,tickets:600,pitch:'Une soirée imaginée autour du raï et des musiques du Maghreb.'},
];

export function demoConcerts(now = new Date()): DemoConcert[] {
  return programs.map((p, index) => {
    const artist = ARTISTS.find(a => a.id === p.id)!;
    const date = new Date(now.getTime());
    date.setUTCDate(date.getUTCDate() + 28 + index * 10);
    date.setUTCHours(19,0,0,0);
    return {
      name: artist.name + ' — ' + p.title + ' (Démo)',
      description: DEMO_MARKER + ' ' + artist.label + '. ' + p.pitch + ' Artiste, date, lieu et tarif présentés uniquement pour tester la billetterie. Aucune participation confirmée.',
      location: p.city, eventDate: date.toISOString(), price:p.price,totalTickets:p.tickets
    };
  });
}
