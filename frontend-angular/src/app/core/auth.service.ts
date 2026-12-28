import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly client = new Keycloak({ url: 'http://localhost:8190', realm: 'ticketflow', clientId: 'ticketflow-app' });
  readonly authenticated = signal(false);
  readonly admin = signal(false);
  readonly username = signal('');
  readonly customerId = signal<number | null>(null);
  readonly error = signal('');
  private starting?: Promise<void>;

  init(): Promise<void> {
    return this.starting ??= this.client.init({ onLoad: 'check-sso', checkLoginIframe: false, pkceMethod: 'S256' })
      .then(() => { this.sync(); })
      .catch(() => { this.error.set('Connexion à Keycloak indisponible. Vérifiez le port 8190 et les URL autorisées.'); });
  }

  private sync(): void {
    this.authenticated.set(!!this.client.authenticated);
    this.admin.set(this.client.hasRealmRole('ADMIN'));
    this.username.set(this.client.tokenParsed?.['preferred_username'] ?? '');
    const raw = this.client.tokenParsed?.['customerId'];
    const id = Number(raw);
    this.customerId.set(Number.isSafeInteger(id) && id > 0 ? id : null);
  }

  async login(): Promise<void> { await this.client.login({ redirectUri: window.location.href }); }
  async logout(): Promise<void> { await this.client.logout({ redirectUri: window.location.origin + '/' }); }
  async token(): Promise<string | undefined> {
    if (!this.authenticated()) return undefined;
    try { await this.client.updateToken(30); this.sync(); return this.client.token; }
    catch { this.client.clearToken(); this.sync(); return undefined; }
  }
}
