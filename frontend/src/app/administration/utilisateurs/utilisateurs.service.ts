import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { Compte, ResultatEnvoi } from './utilisateurs.models';

export type ResultatComptes = { comptes: Compte[] } | { erreur: string };
export type ResultatCompte = { compte: Compte } | { erreur: string };
export type ResultatLien = { envoi: ResultatEnvoi } | { erreur: string };

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : rien n’a été enregistré, réessayez.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas de gérer les utilisateurs.';

/** US-07 : appels à l'API des comptes, réservée à l'administrateur. */
@Injectable({ providedIn: 'root' })
export class UtilisateursService {
  private readonly http = inject(HttpClient);

  lister(): Observable<ResultatComptes> {
    return this.http.get<Compte[]>('/api/comptes').pipe(
      map((comptes): ResultatComptes => ({ comptes })),
      catchError((erreur: unknown) => of<ResultatComptes>({ erreur: messagePour(erreur) })),
    );
  }

  creer(identifiant: string, role: string, codeResidence: string | null): Observable<ResultatLien> {
    return this.lien(
      this.http.post<ResultatEnvoi>('/api/comptes', { identifiant, role, codeResidence }),
    );
  }

  modifier(id: string, role: string, codeResidence: string | null): Observable<ResultatCompte> {
    return this.compte(
      this.http.put<Compte>(`/api/comptes/${encodeURIComponent(id)}`, { role, codeResidence }),
    );
  }

  desactiver(id: string): Observable<ResultatCompte> {
    return this.compte(
      this.http.post<Compte>(`/api/comptes/${encodeURIComponent(id)}/desactivation`, {}),
    );
  }

  renvoyerLien(id: string): Observable<ResultatLien> {
    return this.lien(
      this.http.post<ResultatEnvoi>(`/api/comptes/${encodeURIComponent(id)}/lien-activation`, {}),
    );
  }

  private compte(reponse: Observable<Compte>): Observable<ResultatCompte> {
    return reponse.pipe(
      map((compte): ResultatCompte => ({ compte })),
      catchError((erreur: unknown) => of<ResultatCompte>({ erreur: messagePour(erreur) })),
    );
  }

  private lien(reponse: Observable<ResultatEnvoi>): Observable<ResultatLien> {
    return reponse.pipe(
      map((envoi): ResultatLien => ({ envoi })),
      catchError((erreur: unknown) => of<ResultatLien>({ erreur: messagePour(erreur) })),
    );
  }
}

/** Un refus métier (400, 404, 409) garde le message du serveur, rédigé pour l'administrateur. */
function messagePour(erreur: unknown): string {
  if (erreur instanceof HttpErrorResponse) {
    if ([400, 404, 409].includes(erreur.status)) {
      const detail: unknown = erreur.error?.detail;
      return typeof detail === 'string' && detail.length > 0
        ? detail
        : 'Vérifiez les informations saisies.';
    }
    if (erreur.status === 403) {
      return MESSAGE_INTERDIT;
    }
  }
  return MESSAGE_INDISPONIBLE;
}
