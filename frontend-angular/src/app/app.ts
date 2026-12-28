import { Component, inject, signal, computed } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root', standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html', styleUrl: './app.css'
})
export class App {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly path = signal(this.router.url);
  readonly adminLayout = computed(() => this.path().startsWith('/admin') || this.path().startsWith('/customers'));
  readonly menuOpen = signal(false);
  readonly adminLinks = [
    { url: '/admin', label: 'Vue d’ensemble', icon: '▦' }, { url: '/admin/events', label: 'Événements', icon: '◷' },
    { url: '/customers', label: 'Clients', icon: '♙' }, { url: '/admin/bookings', label: 'Réservations', icon: '▣' },
    { url: '/admin/payments', label: 'Paiements', icon: '◇' }, { url: '/admin/tickets', label: 'Billets', icon: '▤' },
    { url: '/admin/notifications', label: 'Notifications', icon: '♧' }
  ];
  constructor() {
    this.router.events.pipe(filter(event => event instanceof NavigationEnd)).subscribe(event => {
      this.path.set(event.urlAfterRedirects); this.menuOpen.set(false);
    });
  }
}
