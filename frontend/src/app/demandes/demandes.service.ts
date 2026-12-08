import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { DemandeVue, SaisieDemande } from './demandes.models';

/** Résultat d'une saisie : la demande créée, ou un message à montrer à l'agent. */
export type ResultatSaisie = { demande: DemandeVue } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible. La demande n’a pas été enregistrée : réessayez.';
const MESSAGE_INTERDIT =
  'Votre compte ne permet pas de saisir une demande pour le compte d’un locataire.';
const MESSAGE_INVALIDE = 'La demande a été refusée : vérifiez les informations saisies.';

@Injectable({ providedIn: 'root' })
export class DemandesService {
  private readonly http = inject(HttpClient);

  /** US-11 : saisie pour le compte d'un locataire, par un gestionnaire. */
  saisirPourLeCompte(saisie: SaisieDemande): Observable<ResultatSaisie> {
    return this.http.post<DemandeVue>('/api/demandes', saisie).pipe(
      map((demande): ResultatSaisie => ({ demande })),
      catchError((erreur: unknown) => of<ResultatSaisie>({ erreur: this.messagePour(erreur) })),
    );
  }

  /**
   * Un refus métier (400) garde le message du domaine, rédigé pour être compris ;
   * une panne ne doit jamais passer pour une erreur de saisie.
   */
  private messagePour(erreur: unknown): string {
    if (erreur instanceof HttpErrorResponse) {
      if (erreur.status === 400) {
        const detail: unknown = erreur.error?.detail;
        return typeof detail === 'string' && detail.length > 0 ? detail : MESSAGE_INVALIDE;
      }
      if (erreur.status === 403) {
        return MESSAGE_INTERDIT;
      }
    }
    return MESSAGE_INDISPONIBLE;
  }
}
