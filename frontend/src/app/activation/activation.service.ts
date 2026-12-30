import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';

/** Ce que la page d'activation affiche : à qui est le compte, et la clé à ajouter dans l'application. */
export interface Invitation {
  identifiant: string;
  roleLibelle: string;
  cleSecondFacteur: string;
  adresseEnrolement: string;
}

/** « perime » : lien inconnu, déjà utilisé, remplacé ou expiré ; « refuse » : saisie à corriger. */
export type ResultatInvitation =
  { invitation: Invitation } | { perime: string } | { erreur: string };
export type ResultatActivation =
  { active: true } | { perime: string } | { refuse: string } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : votre compte n’a pas changé, réessayez dans quelques instants.';
const MESSAGE_PERIME =
  'Ce lien d’activation n’est plus valable : demandez-en un nouveau à votre administrateur.';

/**
 * US-07 : appels de la page d'activation, sans session. Le jeton du lien voyage dans le corps
 * des requêtes, jamais dans une adresse.
 */
@Injectable({ providedIn: 'root' })
export class ActivationService {
  private readonly http = inject(HttpClient);

  invitation(jeton: string): Observable<ResultatInvitation> {
    return this.http.post<Invitation>('/api/activation/invitation', { jeton }).pipe(
      map((invitation): ResultatInvitation => ({ invitation })),
      catchError((erreur: unknown) =>
        of<ResultatInvitation>(
          estPerime(erreur) ? { perime: MESSAGE_PERIME } : { erreur: MESSAGE_INDISPONIBLE },
        ),
      ),
    );
  }

  activer(jeton: string, motDePasse: string, code: string): Observable<ResultatActivation> {
    return this.http.post<void>('/api/activation', { jeton, motDePasse, code }).pipe(
      map((): ResultatActivation => ({ active: true })),
      catchError((erreur: unknown) => {
        if (estPerime(erreur)) {
          return of<ResultatActivation>({ perime: MESSAGE_PERIME });
        }
        if (erreur instanceof HttpErrorResponse && erreur.status === 400) {
          const detail: unknown = erreur.error?.detail;
          return of<ResultatActivation>({
            refuse: typeof detail === 'string' && detail ? detail : 'Vérifiez votre saisie.',
          });
        }
        return of<ResultatActivation>({ erreur: MESSAGE_INDISPONIBLE });
      }),
    );
  }
}

function estPerime(erreur: unknown): boolean {
  return erreur instanceof HttpErrorResponse && erreur.status === 410;
}
