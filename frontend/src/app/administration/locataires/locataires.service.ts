import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { Effacement, FicheLocataire, Situation } from './locataires.models';

export type Resultat<T> = { ok: T } | { erreur: string };

/** Un fichier reçu de l'API : son contenu et le nom proposé par le serveur. */
export interface Fichier {
  contenu: Blob;
  nom: string;
}

const MESSAGE_INDISPONIBLE =
  'Le service est momentanément indisponible : rien n’a été modifié, réessayez.';
const MESSAGE_INTERDIT = 'Votre compte ne permet pas d’exercer les droits des locataires.';

/** US-05 : appels à l'API des droits des locataires, réservée à l'administrateur. */
@Injectable({ providedIn: 'root' })
export class LocatairesService {
  private readonly http = inject(HttpClient);

  rechercher(texte: string): Observable<Resultat<FicheLocataire[]>> {
    return this.resultat(
      this.http.get<FicheLocataire[]>('/api/locataires', { params: { recherche: texte } }),
    );
  }

  consulter(id: string): Observable<Resultat<Situation>> {
    return this.resultat(this.http.get<Situation>(`/api/locataires/${encodeURIComponent(id)}`));
  }

  exporter(id: string): Observable<Resultat<Fichier>> {
    return this.resultat(
      this.http
        .get(`/api/locataires/${encodeURIComponent(id)}/export`, {
          observe: 'response',
          responseType: 'blob',
        })
        .pipe(
          map((reponse) => ({
            contenu: reponse.body ?? new Blob(),
            nom:
              /filename="?([^";]+)"?/.exec(reponse.headers.get('Content-Disposition') ?? '')?.[1] ??
              'donnees-locataire.json',
          })),
        ),
    );
  }

  effacer(id: string, confirmation: string): Observable<Resultat<Effacement>> {
    return this.resultat(
      this.http.post<Effacement>(`/api/locataires/${encodeURIComponent(id)}/effacement`, {
        confirmation,
      }),
    );
  }

  private resultat<T>(reponse: Observable<T>): Observable<Resultat<T>> {
    return reponse.pipe(
      map((ok): Resultat<T> => ({ ok })),
      catchError((erreur: unknown) => of<Resultat<T>>({ erreur: messagePour(erreur) })),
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
