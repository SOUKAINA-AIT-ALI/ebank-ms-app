import { Injectable, signal } from '@angular/core';
import Keycloak, { KeycloakInstance } from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak: KeycloakInstance = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'ebank',
    clientId: 'angular-front',
  });

  readonly ready = signal(false);
  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly error = signal('');
  private initialization?: Promise<void>;

  initialize(): Promise<void> {
    this.initialization ??= this.start();
    return this.initialization;
  }

  async login(): Promise<void> {
    await this.keycloak.login({ redirectUri: window.location.origin + window.location.pathname });
  }

  async logout(): Promise<void> {
    await this.keycloak.logout({ redirectUri: window.location.origin });
  }

  hasRole(role: string): boolean {
    const realmRoles = (this.keycloak.tokenParsed as { realm_access?: { roles?: string[] } } | undefined)
      ?.realm_access?.roles ?? [];
    return realmRoles.includes(role);
  }

  async accessToken(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) return undefined;
    try {
      await this.keycloak.updateToken(30);
      return this.keycloak.token;
    } catch {
      this.authenticated.set(false);
      return undefined;
    }
  }

  private async start(): Promise<void> {
    try {
      const signedIn = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
      this.authenticated.set(signedIn);
      this.username.set(this.keycloak.tokenParsed?.['preferred_username'] ?? '');
      this.keycloak.onAuthSuccess = () => {
        this.authenticated.set(true);
        this.username.set(this.keycloak.tokenParsed?.['preferred_username'] ?? '');
      };
      this.keycloak.onAuthLogout = () => {
        this.authenticated.set(false);
        this.username.set('');
      };
      this.keycloak.onTokenExpired = () => void this.accessToken();
    } catch (error) {
      this.error.set('Keycloak ne répond pas. Démarrez les services Docker puis rechargez la page.');
      console.error('Keycloak initialization failed', error);
    } finally {
      this.ready.set(true);
    }
  }
}
