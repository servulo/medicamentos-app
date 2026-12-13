import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { environment } from '../../../environments/environment';
import { MeService } from '../api/api';
import { AuthService } from './auth.service';

const NOT_AUTHORIZED = /not authorized|whitelist|não autoriz/i;

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const me = inject(MeService);
  const router = inject(Router);
  if (!auth.isAuthenticated) return router.createUrlTree(['/login']);
  if (me.profile()) return true;
  return me.load().pipe(
    map(() => true),
    catchError((error: Error) => of(NOT_AUTHORIZED.test(error?.message ?? '') ? router.createUrlTree(['/bloqueado']) : true))
  );
};

/** A tela de login só existe no modo de teste; em produção quem pede login é o Cloudflare Access. */
export const testLoginGuard: CanActivateFn = () =>
  environment.useTestAuth ? true : inject(Router).createUrlTree(['/medicamentos']);

export const adminGuard: CanActivateFn = () => {
  const me = inject(MeService);
  const router = inject(Router);
  if (me.profile()) return me.profile()!.admin ? true : router.createUrlTree(['/bloqueado']);
  return me.load().pipe(
    map(profile => profile.admin ? true : router.createUrlTree(['/bloqueado'])),
    catchError(() => of(router.createUrlTree(['/bloqueado'])))
  );
};
