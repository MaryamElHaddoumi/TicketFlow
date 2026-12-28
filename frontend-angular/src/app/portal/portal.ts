import { Component, OnInit, DestroyRef, inject, signal, computed } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { MUSIC_GENRES, type GenreKey, identifyGenre, normalizeMusic } from './music-genres';
import { ARTISTS, findArtist, matchesArtistQuery, genreArtist, demoConcerts, isDemo, type Artist } from './moroccan-artists';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

type Row = Record<string, any>;
type Column = { key: string; label: string };
const cols: Record<string, Column[]> = {
  'admin-events': [{key:'name',label:'Événement'},{key:'location',label:'Lieu'},{key:'eventDate',label:'Date'},{key:'price',label:'Prix (MAD)'},{key:'availableTickets',label:'Places libres'},{key:'status',label:'Statut'}],
  'bookings': [{key:'id',label:'Réservation'},{key:'eventId',label:'Événement'},{key:'quantity',label:'Places'},{key:'totalPrice',label:'Total (MAD)'},{key:'status',label:'Statut'}],
  'admin-bookings': [{key:'id',label:'Réservation'},{key:'customerId',label:'Client'},{key:'eventId',label:'Événement'},{key:'quantity',label:'Places'},{key:'totalPrice',label:'Total (MAD)'},{key:'status',label:'Statut'}],
  'payments': [{key:'id',label:'Paiement'},{key:'bookingId',label:'Réservation'},{key:'amount',label:'Montant'},{key:'currency',label:'Devise'},{key:'transactionReference',label:'Référence'},{key:'status',label:'Statut'}],
  'admin-payments': [{key:'id',label:'Paiement'},{key:'bookingId',label:'Réservation'},{key:'userId',label:'Client'},{key:'amount',label:'Montant'},{key:'currency',label:'Devise'},{key:'status',label:'Statut'}],
  'admin-tickets': [{key:'id',label:'Billet'},{key:'bookingId',label:'Réservation'},{key:'customerId',label:'Client'},{key:'ticketCode',label:'Code'},{key:'status',label:'Statut'}],
  'admin-notifications': [{key:'id',label:'ID'},{key:'subject',label:'Sujet'},{key:'eventType',label:'Événement'},{key:'channel',label:'Canal'},{key:'status',label:'Statut'}]
};
const titles: Record<string,string> = { events:'Explorer les concerts', bookings:'Mes réservations',tickets:'Mes billets',payments:'Mes paiements',notifications:'Notifications',profile:'Mon profil','admin-events':'Gestion des événements','admin-bookings':'Réservations','admin-payments':'Paiements','admin-tickets':'Billets','admin-notifications':'Notifications' };
const emptyEvent = () => ({ name:'', description:'', location:'', eventDate:'', price:0, totalTickets:1 });
@Component({
  selector:'app-portal', standalone:true, imports:[RouterLink,FormsModule,DatePipe,DecimalPipe],
  templateUrl:'./portal.html', styleUrl:'./portal.css',
  host: { '[class.music-public]': "view === 'home' || view === 'events' || view === 'detail'" }
})
export class Portal implements OnInit {
  private http = inject(HttpClient); private route = inject(ActivatedRoute); private router = inject(Router);
  private destroyRef = inject(DestroyRef);
  readonly auth = inject(AuthService);
  readonly view = this.route.snapshot.data['view'] as string;
  readonly title = titles[this.view] ?? 'TicketFlow';
  readonly isAdmin = this.view.startsWith('admin-') || this.view === 'dashboard';
  readonly columns = cols[this.view] ?? [];
  readonly rows = signal<Row[]>([]); readonly record = signal<Row|null>(null);
  readonly busy = signal(false); readonly saving = signal(false); readonly error = signal(''); readonly success = signal('');
  readonly search = signal(''); readonly city = signal(''); readonly sort = signal('date');
  readonly genres = MUSIC_GENRES;
  readonly genre = signal('');
  readonly artists = ARTISTS;
  readonly demoConcertCount = demoConcerts().length;
  readonly artistForGenre = genreArtist;
  artistForEvent(row: Row): Artist | undefined { return findArtist(row['name']); }
  demoEvent(row: Row): boolean { return isDemo(row['description']); }
  genreOf(row: Row): GenreKey {
    return this.artistForEvent(row)?.genre ?? identifyGenre(row['name'], row['description']);
  }
  genreLabel(row: Row): string {
    return this.genres.find(g => g.key === this.genreOf(row))?.label ?? 'Genre non précisé';
  }
  resetFilters(): void {
    this.search.set(''); this.city.set(''); this.genre.set(''); this.sort.set('date');
    if (this.view === 'events' && this.route.snapshot.queryParamMap.keys.length) {
      void this.router.navigate([], { relativeTo: this.route, queryParams: {}, replaceUrl: true });
    }
  }
  readonly cities = computed(() => [...new Set(this.rows().map(r=>String(r['location']??'')).filter(Boolean))].sort());
  readonly filtered = computed(() => {
    const q = normalizeMusic(this.search()), city = this.city(), sort = this.sort();
    const musical = this.view === 'events' || this.view === 'home';
    const genre = this.genre();
    const list = this.rows().filter(r =>
      (!q || normalizeMusic(Object.values(r).join(' ')).includes(q) || (musical && matchesArtistQuery(this.artistForEvent(r), q))) &&
      (!city || r['location'] === city) &&
      (!musical || !genre || this.genreOf(r) === genre));
    if (this.view === 'events' || this.view === 'home') {
      if (sort==='price') list.sort((a,b)=>Number(a['price'])-Number(b['price']));
      else list.sort((a,b)=>String(a['eventDate']).localeCompare(String(b['eventDate'])));
    }
    return list;
  });
  readonly bookingBreakdown = signal<{label:string;count:number;pct:number}[]>([]);
  readonly paymentBreakdown = signal<{label:string;count:number;pct:number}[]>([]);
  readonly stats = signal<{label:string; count:number|null; url:string; icon:string}[]>([]);
  quantity=1;
  readonly showEventForm = signal(false);
  eventId: number|null = null;
  eventForm=emptyEvent();
  private bookingKey: string | null = null;

  ngOnInit(): void {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(params => {
      this.search.set(params.get('q') ?? '');
      this.city.set(params.get('ville') ?? '');
      const genre = params.get('genre') ?? '';
      this.genre.set(genre === 'other' || this.genres.some(g => g.key === genre) ? genre : '');
    });
    void this.load();
  }
  private async get<T>(path: string): Promise<T> { return firstValueFrom(this.http.get<T>(path)); }
  private array(result: any): Row[] { return Array.isArray(result) ? result : Array.isArray(result?.content) ? result.content : []; }
  private breakdown(items: Row[]): {label:string;count:number;pct:number}[] {
    const groups = new Map<string,number>();
    for(const item of items) { const label=String(item['status']??'INCONNU'); groups.set(label,(groups.get(label)??0)+1); }
    return [...groups].map(([label,count])=>({label,count,pct:items.length?100*count/items.length:0})).sort((a,b)=>b.count-a.count);
  }
  private explain(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status===401) return 'Session non authentifiée ou expirée. Reconnectez-vous.';
      if (err.status===403) return 'Votre compte n’a pas les droits nécessaires pour cette opération.';
      if (err.status===0 || err.status===502 || err.status===503) return 'Le service est indisponible. Vérifiez Docker et l’API Gateway.';
      return err.error?.detail || err.error?.message || 'La requête a échoué (HTTP '+err.status+').';
    }
    return err instanceof Error ? err.message : 'Une erreur est survenue.';
  }
  private async currentCustomer(): Promise<number> {
    const id = this.auth.customerId();
    if (id) return id;
    const me = await this.get<Row>('/api/customers/me');
    const actual = Number(me['id']);
    if (!Number.isSafeInteger(actual) || actual<=0) throw new Error('Le profil client n’est pas associé au compte.');
    return actual;
  }
  async load(): Promise<void> {
    if (this.view==='login') return;
    this.busy.set(true); this.error.set('');
    try {
      let url = '';
      switch(this.view) {
        case 'home': case 'events': url='/api/events'; break;
        case 'detail': this.record.set(await this.get<Row>('/api/events/'+this.route.snapshot.paramMap.get('id'))); return;
        case 'profile': this.record.set(await this.get<Row>('/api/customers/me')); return;
        case 'bookings': url='/api/bookings/customer/'+await this.currentCustomer(); break;
        case 'payments': url='/api/payments/me'; break;
        case 'tickets': url='/api/tickets/me'; break;
        case 'notifications': url='/api/notifications?userId='+await this.currentCustomer(); break;
        case 'admin-events': url='/api/events/admin'; break;
        case 'admin-bookings': url='/api/bookings'; break;
        case 'admin-payments': url='/api/payments'; break;
        case 'admin-tickets': url='/api/tickets'; break;
        case 'admin-notifications': url='/api/notifications'; break;
        case 'dashboard': {
          const defs=[{label:'Événements',path:'/api/events/admin',url:'/admin/events',icon:'◷'},{label:'Clients',path:'/api/customers',url:'/customers',icon:'♙'},{label:'Réservations',path:'/api/bookings',url:'/admin/bookings',icon:'▣'},{label:'Paiements',path:'/api/payments',url:'/admin/payments',icon:'◇'},{label:'Billets',path:'/api/tickets',url:'/admin/tickets',icon:'▤'},{label:'Notifications',path:'/api/notifications',url:'/admin/notifications',icon:'♧'}];
          const results=await Promise.allSettled(defs.map(d=>this.get<unknown>(d.path)));
          this.stats.set(defs.map((d,i)=>({label:d.label,count:results[i].status==='fulfilled'?this.array((results[i] as PromiseFulfilledResult<unknown>).value).length:null,url:d.url,icon:d.icon})));
          const bookings=results[2], payments=results[3];
          this.bookingBreakdown.set(bookings.status==='fulfilled'?this.breakdown(this.array(bookings.value)):[]);
          this.paymentBreakdown.set(payments.status==='fulfilled'?this.breakdown(this.array(payments.value)):[]);
          if(results.some(r=>r.status==='rejected')) this.error.set('Certaines statistiques ne sont pas disponibles. Les données manquantes ne sont pas estimées.');
          return;
        }
      }
      if (url) this.rows.set(this.array(await this.get<unknown>(url)));
    } catch(err) { this.error.set(this.explain(err)); }
    finally { this.busy.set(false); }
  }
  async reserve(): Promise<void> {
    if (!this.auth.authenticated()) { await this.auth.login(); return; }
    const event=this.record(); if(!event || this.saving()) return;
    if(!Number.isInteger(this.quantity)||this.quantity<1||this.quantity>Number(event['availableTickets'])) { this.error.set('Choisissez un nombre de places disponible.'); return; }
    this.saving.set(true); this.error.set(''); this.bookingKey ??= crypto.randomUUID();
    try {
      await firstValueFrom(this.http.post('/api/bookings',{customerId:await this.currentCustomer(),eventId:event['id'],quantity:this.quantity,idempotencyKey:this.bookingKey}));
      this.bookingKey=null; await this.router.navigate(['/my-bookings']);
    } catch(err) { this.error.set(this.explain(err)); }
    finally { this.saving.set(false); }
  }
  setQuantity(q:number):void { if(this.quantity!==q) this.bookingKey=null; this.quantity=q; }
  async action(method:'POST'|'PATCH',url:string,body:unknown,question?:string):Promise<void> {
    if(this.saving() || (question && !confirm(question))) return;
    this.saving.set(true); this.error.set(''); this.success.set('');
    try {
      const result=await firstValueFrom(this.http.request<Row>(method,url,{body}));
      this.success.set(result?.['status'] ? 'Opération enregistrée : '+result['status'] : 'Opération enregistrée.');
      await this.load();
    } catch(err) { this.error.set(this.explain(err)); }
    finally { this.saving.set(false); }
  }
  startEvent(row?:Row):void {
    this.eventId=row?Number(row['id']):null;
    this.eventForm=row?{name:row['name']??'',description:row['description']??'',location:row['location']??'',eventDate:this.localDate(row['eventDate']),price:Number(row['price']),totalTickets:Number(row['totalTickets'])}:emptyEvent();
    this.showEventForm.set(true);
  }
  private localDate(raw:unknown):string { const d=new Date(String(raw)); if(!Number.isFinite(d.getTime()))return ''; return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,16); }
  async saveEvent():Promise<void> {
    if(this.saving()) return; this.saving.set(true); this.error.set(''); this.success.set('');
    try {
      const input={...this.eventForm,eventDate:new Date(this.eventForm.eventDate).toISOString()};
      await firstValueFrom(this.http.request(this.eventId?'PUT':'POST',this.eventId?'/api/events/'+this.eventId:'/api/events',{body:input}));
      this.showEventForm.set(false); this.success.set('Événement enregistré.'); await this.load();
    } catch(err) { this.error.set(this.explain(err)); }
    finally { this.saving.set(false); }
  }
  async importDemoConcerts(): Promise<void> {
    if (this.view !== 'admin-events' || !this.auth.admin() || this.saving() || this.busy()) return;
    const inputs = demoConcerts();
    if (!confirm('Importer jusqu’à '+inputs.length+' concerts fictifs pour tester TicketFlow ? Aucune participation des artistes n’est confirmée. Les événements existants seront conservés.')) return;
    this.saving.set(true); this.error.set(''); this.success.set('');
    const failures: string[] = [];
    let created = 0, published = 0, skipped = 0;
    try {
      const existing = await this.get<unknown>('/api/events/admin');
      if (!Array.isArray(existing)) throw new Error('Format inattendu du catalogue administrateur. Import annulé.');
      const rows: Row[] = existing;
      for (const input of inputs) {
        try {
          let row = rows.find(r => r['name'] === input.name);
          if (!row) {
            row = await firstValueFrom(this.http.post<Row>('/api/events', input));
            if (!row || !Number.isSafeInteger(Number(row['id'])) || Number(row['id']) < 1) {
              throw new Error('Identifiant absent : relancez l’import après actualisation.');
            }
            rows.push(row); created++;
          }
          // Never publish a matching event not created as a demo; never reopen a closed event.
          if (!isDemo(row['description']) || row['status'] !== 'DRAFT') { skipped++; continue; }
          if (Date.parse(String(row['eventDate'])) <= Date.now()) {
            throw new Error('Date dépassée : modifiez la date dans l’administration.');
          }
          await firstValueFrom(this.http.patch('/api/events/'+row['id']+'/publish', null));
          published++;
        } catch (err) {
          failures.push(input.name + ' : ' + this.explain(err));
          if (err instanceof HttpErrorResponse && [0,401,403,502,503].includes(err.status)) break;
        }
      }
      await this.load();
      this.success.set(created+' créé(s), '+published+' publié(s), '+skipped+' déjà existant(s) ou conservé(s).');
      if (failures.length) this.error.set('Import partiel : '+failures.join(' | '));
    } catch (err) { this.error.set(this.explain(err)); }
    finally { this.saving.set(false); }
  }
  statusClass(value:unknown):string { const v=String(value); return ['SUCCESS','CONFIRMED','PUBLISHED','ACTIVE','ISSUED','SENT','VALID'].includes(v)?'good':['FAILED','CANCELLED','CLOSED','EXPIRED','PAYMENT_FAILED'].includes(v)?'bad':v.includes('PENDING')?'wait':''; }
}
