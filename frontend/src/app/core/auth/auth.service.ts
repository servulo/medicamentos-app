import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';

const EMAIL_KEY = 'medicamentos.test.email';
const ACCESS_LOGOUT_URL = '/cdn-cgi/access/logout';

/**
 * Produção: o Cloudflare Access autentica antes de o app carregar e o backend
 * confere o token dele; o app não tem login próprio.
 * Desenvolvimento (useTestAuth): e-mail digitado na tela de login, enviado no
 * cabeçalho X-Test-User-Email.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly router = inject(Router);

  get email(): string | null {
    return environment.useTestAuth ? localStorage.getItem(EMAIL_KEY) : null;
  }

  get isAuthenticated(): boolean {
    return environment.useTestAuth ? !!this.email : true;
  }

  login(email: string): void {
    if (environment.useTestAuth) {
      localStorage.setItem(EMAIL_KEY, email.trim().toLowerCase());
    }
  }

  clearTestLogin(): void {
    localStorage.removeItem(EMAIL_KEY);
  }

  logout(): void {
    if (environment.useTestAuth) {
      this.clearTestLogin();
      void this.router.navigateByUrl('/login');
      return;
    }
    window.location.href = ACCESS_LOGOUT_URL;
  }
}
