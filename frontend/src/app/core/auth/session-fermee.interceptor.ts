import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/** Appels dont un 401 fait partie du déroulement normal : la connexion elle-même et l'activation. */
const APPELS_SANS_SESSION = ['/api/auth/', '/api/activation'];

/**
 * US-07 : quand le serveur ferme une session ouverte (compte désactivé, rôle changé, session expirée),
 * le prochain appel reçoit 401. Plutôt qu'un message d'erreur sur la page en cours, l'utilisateur est
 * ramené à la connexion, où la raison lui est expliquée.
 */
export const sessionFermeeInterceptor: HttpInterceptorFn = (requete, suite) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return suite(requete).pipe(
    catchError((erreur: unknown) => {
      const sansSession = APPELS_SANS_SESSION.some((debut) => requete.url.startsWith(debut));
      if (
        erreur instanceof HttpErrorResponse &&
        erreur.status === 401 &&
        !sansSession &&
        auth.estConnecte()
      ) {
        auth.oublierSessionFermee();
        void router.navigateByUrl('/connexion');
      }
      return throwError(() => erreur);
    }),
  );
};
